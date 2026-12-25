package com.sameerasw.balance.coffee.notifications

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.google.firebase.messaging.FirebaseMessaging
import com.sameerasw.balance.coffee.data.CoffeeException
import com.sameerasw.balance.coffee.data.CoffeeRepository
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.gumroad.notifications.SalePush
import com.sameerasw.balance.widget.SummaryWidget
import java.util.concurrent.TimeUnit

object CoffeeChecks {
    // Matches FCM_TOPIC in the sameerasw.com Worker's coffee.js
    private const val TOPIC = "coffee_events"
    private const val WORK_NAME = "coffee_checks"
    private const val PUSH_WORK_NAME = "coffee_push"
    internal const val IS_PUSH = "is_push"

    private val networkConstraint = Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build()

    fun schedule(context: Context) {
        if (!isEnabled(context)) {
            cancel(context)
            return
        }
        subscribe(context)
        val request = PeriodicWorkRequestBuilder<CoffeeCheckWorker>(1, TimeUnit.HOURS).setConstraints(networkConstraint).build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
    }

    fun cancel(context: Context) {
        val settings = SettingsRepository(context)
        if (SalePush.isAvailable(context) && settings.isCoffeePushSubscribed()) {
            settings.setCoffeePushSubscribed(false)
            FirebaseMessaging.getInstance().unsubscribeFromTopic(TOPIC)
        }
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
        WorkManager.getInstance(context).cancelUniqueWork(PUSH_WORK_NAME)
    }

    fun onPush(context: Context) {
        val request =
            OneTimeWorkRequestBuilder<CoffeeCheckWorker>()
                .setInitialDelay(10, TimeUnit.SECONDS)
                .setBackoffCriteria(BackoffPolicy.LINEAR, 30, TimeUnit.SECONDS)
                .setConstraints(networkConstraint)
                .setInputData(workDataOf(IS_PUSH to true))
                .build()
        WorkManager.getInstance(context).enqueueUniqueWork(PUSH_WORK_NAME, ExistingWorkPolicy.REPLACE, request)
    }

    // Returns whether there was anything new.
    suspend fun refresh(context: Context): Boolean {
        val support = CoffeeRepository.getInstance(context).refresh()
        if (isEnabled(context)) CoffeeNotifications.post(context, support)
        SummaryWidget().updateAll(context)
        return support.isNotEmpty()
    }

    internal fun isEnabled(context: Context): Boolean =
        SettingsRepository(context).isCoffeeNotificationsEnabled() && CoffeeRepository.getInstance(context).isConnected

    private fun subscribe(context: Context) {
        val settings = SettingsRepository(context)
        if (!SalePush.isAvailable(context) || settings.isCoffeePushSubscribed()) return
        FirebaseMessaging.getInstance().subscribeToTopic(TOPIC).addOnSuccessListener { settings.setCoffeePushSubscribed(true) }
    }
}

class CoffeeCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        if (!CoffeeChecks.isEnabled(applicationContext)) return Result.success()
        val foundSome =
            try {
                CoffeeChecks.refresh(applicationContext)
            } catch (_: CoffeeException) {
                false
            }
        // A new event can take up to a minute to show up in the Worker's list
        val shouldRetry = !foundSome && inputData.getBoolean(CoffeeChecks.IS_PUSH, false) && runAttemptCount < MAX_RETRIES
        return if (shouldRetry) Result.retry() else Result.success()
    }

    private companion object {
        const val MAX_RETRIES = 3
    }
}
