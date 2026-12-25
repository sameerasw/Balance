package com.sameerasw.balance.gumroad.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.gumroad.data.GumroadException
import com.sameerasw.balance.gumroad.data.GumroadRepository
import com.sameerasw.balance.gumroad.data.api.SaleDto
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.delay

// Each check schedules the next, since periodic work can't run more often than every 15 minutes.
object SaleChecks {
    private const val WORK_NAME = "gumroad_sale_checks"
    private const val PING_WORK_NAME = "gumroad_sale_ping"
    private const val PUSH_FALLBACK_MINUTES = 6 * 60
    val INTERVALS_MINUTES = listOf(5, 15, 30, 60)

    private val networkConstraint = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun schedule(
        context: Context,
        restart: Boolean = false,
    ) {
        if (!isEnabled(context)) {
            cancel(context)
            return
        }
        SalePush.subscribe(context)
        enqueue(context, if (restart) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, delayMinutes = 0)
    }

    fun cancel(context: Context) {
        SalePush.unsubscribe(context)
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        WorkManager.getInstance(context).cancelUniqueWork(PING_WORK_NAME)
    }

    // Replacing a waiting check lets one call cover a burst of pings.
    fun checkSoon(context: Context) {
        val request =
            OneTimeWorkRequestBuilder<SalePingWorker>()
                .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
                .setConstraints(networkConstraint)
                .build()
        WorkManager.getInstance(context).enqueueUniqueWork(PING_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    internal fun isEnabled(context: Context): Boolean =
        SettingsRepository(context).isSaleNotificationsEnabled() && GumroadRepository.getInstance(context).isConnected

    internal fun scheduleNext(context: Context) {
        val minutes = if (SalePush.isActive(context)) PUSH_FALLBACK_MINUTES else SettingsRepository(context).saleCheckMinutes()
        enqueue(context, ExistingWorkPolicy.APPEND_OR_REPLACE, minutes)
    }

    internal suspend fun checkNow(context: Context): List<SaleDto> {
        val settings = SettingsRepository(context)
        val sales = GumroadRepository.getInstance(context).newSales()
        SaleNotifications.post(
            context,
            sales.filter { SaleFilter.shouldNotify(it, settings.saleMinimumCents(), settings.isRecurringSaleNotificationsEnabled()) },
        )
        return sales
    }

    private fun enqueue(
        context: Context,
        policy: ExistingWorkPolicy,
        delayMinutes: Int,
    ) {
        val request =
            OneTimeWorkRequestBuilder<SaleCheckWorker>()
                .setInitialDelay(delayMinutes.toLong(), TimeUnit.MINUTES)
                .setConstraints(networkConstraint)
                .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }
}

class SaleCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!SaleChecks.isEnabled(applicationContext)) return Result.success()
        try {
            val sales = SaleChecks.checkNow(applicationContext)
            // A sale no ping announced means pings stopped working, so go back to checking often
            if (SaleFilter.hasMissedPing(sales, System.currentTimeMillis())) SettingsRepository(applicationContext).setLastSalePing(0L)
        } catch (_: GumroadException) {
            // The next check covers whatever this one missed
        }
        SaleChecks.scheduleNext(applicationContext)
        return Result.success()
    }
}

class SalePingWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!SaleChecks.isEnabled(applicationContext)) return Result.success()
        // Expedited work can't have an initial delay
        delay(SETTLE_MS)
        return try {
            SaleChecks.checkNow(applicationContext)
            GumroadRepository.getInstance(applicationContext).sync(force = true)
            Result.success()
        } catch (_: GumroadException) {
            if (runAttemptCount < MAX_RETRIES) Result.retry() else Result.success()
        }
    }

    private companion object {
        const val SETTLE_MS = 15_000L
        const val MAX_RETRIES = 3
    }
}
