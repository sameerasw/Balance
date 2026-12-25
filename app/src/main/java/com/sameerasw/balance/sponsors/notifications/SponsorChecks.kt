package com.sameerasw.balance.sponsors.notifications

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.sponsors.data.SponsorsException
import com.sameerasw.balance.sponsors.data.SponsorsRepository
import com.sameerasw.balance.widget.SummaryWidget
import java.util.concurrent.TimeUnit

object SponsorChecks {
    private const val WORK_NAME = "github_sponsor_checks"

    fun schedule(context: Context) {
        if (!isEnabled(context)) {
            cancel(context)
            return
        }
        val request =
            PeriodicWorkRequestBuilder<SponsorCheckWorker>(1, TimeUnit.HOURS)
                .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
    }

    suspend fun refresh(context: Context) {
        val newSponsors = SponsorsRepository.getInstance(context).refresh()
        if (isEnabled(context)) SponsorNotifications.post(context, newSponsors)
        SummaryWidget().updateAll(context)
    }

    internal fun isEnabled(context: Context): Boolean =
        SettingsRepository(context).isSponsorNotificationsEnabled() && SponsorsRepository.getInstance(context).isConnected
}

class SponsorCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!SponsorChecks.isEnabled(applicationContext)) return Result.success()
        try {
            SponsorChecks.refresh(applicationContext)
        } catch (_: SponsorsException) {
            // The next check covers whatever this one missed
        }
        return Result.success()
    }
}
