package com.sameerasw.balance.gumroad.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.gumroad.data.GumroadException
import com.sameerasw.balance.gumroad.data.GumroadRepository
import java.util.concurrent.TimeUnit

// Each check schedules the next, since periodic work can't run more often than every 15 minutes.
object SaleChecks {
    private const val WORK_NAME = "gumroad_sale_checks"
    val INTERVALS_MINUTES = listOf(5, 15, 30, 60)

    fun schedule(
        context: Context,
        restart: Boolean = false,
    ) {
        if (!SettingsRepository(context).isSaleNotificationsEnabled() || !GumroadRepository.getInstance(context).isConnected) {
            cancel(context)
            return
        }
        enqueue(context, if (restart) ExistingWorkPolicy.REPLACE else ExistingWorkPolicy.KEEP, delayMinutes = 0)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    internal fun scheduleNext(context: Context) =
        enqueue(context, ExistingWorkPolicy.APPEND_OR_REPLACE, SettingsRepository(context).saleCheckMinutes())

    private fun enqueue(
        context: Context,
        policy: ExistingWorkPolicy,
        delayMinutes: Int,
    ) {
        val request =
            OneTimeWorkRequestBuilder<SaleCheckWorker>()
                .setInitialDelay(delayMinutes.toLong(), TimeUnit.MINUTES)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
        WorkManager.getInstance(context).enqueueUniqueWork(WORK_NAME, policy, request)
    }
}

class SaleCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val settings = SettingsRepository(applicationContext)
        val repository = GumroadRepository.getInstance(applicationContext)
        if (!settings.isSaleNotificationsEnabled() || !repository.isConnected) return Result.success()
        try {
            val sales =
                repository.newSales().filter {
                    SaleFilter.shouldNotify(it, settings.saleMinimumCents(), settings.isRecurringSaleNotificationsEnabled())
                }
            SaleNotifications.post(applicationContext, sales)
        } catch (_: GumroadException) {
            // The next check covers whatever this one missed
        }
        SaleChecks.scheduleNext(applicationContext)
        return Result.success()
    }
}
