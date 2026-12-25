package com.sameerasw.balance.reminders

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.sameerasw.balance.MainActivity
import com.sameerasw.balance.R
import com.sameerasw.balance.data.local.BalanceDatabase
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.widget.Widgets
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

// A once-a-day nudge to log transactions. It says nothing on days something was already logged, and
// gets more insistent the longer nothing has been.
object DailyReminder {
    private const val CHANNEL_ID = "daily_reminder"
    private const val NOTIFICATION_ID = 1001
    private const val REQUEST_CODE = 1001

    // Sets the next alarm, or clears it when reminders are off. Called on changes, after each alarm and on boot.
    fun schedule(context: Context) {
        val settings = SettingsRepository(context)
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = alarmIntent(context)
        alarmManager.cancel(intent)
        if (!settings.isReminderEnabled()) return

        val zone = ZoneId.systemDefault()
        val minutes = settings.reminderMinutes()
        val now = ZonedDateTime.now(zone)
        var next = now.with(LocalTime.of(minutes / 60, minutes % 60))
        if (!next.isAfter(now)) next = next.plusDays(1)
        // Inexact is fine for a reminder and needs no exact-alarm permission.
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.toInstant().toEpochMilli(), intent)
    }

    // Shows the reminder now. With [force] it shows even if something was logged today (for testing).
    suspend fun notify(
        context: Context,
        force: Boolean = false,
    ) {
        val latest = BalanceDatabase.getInstance(context).transactionDao().latestTimestamp()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val daysMissing = latest?.let { ChronoUnit.DAYS.between(Instant.ofEpochMilli(it).atZone(zone).toLocalDate(), today) }
        if (daysMissing == 0L && !force) return

        val (title, text) =
            when {
                daysMissing == null ->
                    context.getString(R.string.reminder_first_title) to context.getString(R.string.reminder_first_text)
                daysMissing <= 1L ->
                    context.getString(R.string.reminder_today_title) to context.getString(R.string.reminder_today_text)
                else ->
                    context.resources.getQuantityString(R.plurals.reminder_missed_title, daysMissing.toInt(), daysMissing.toInt()) to
                        context.getString(R.string.reminder_missed_text)
            }
        // Several days without logging is worth more than a quiet nudge.
        val isUrgent = daysMissing != null && daysMissing > 1L
        post(context, title, text, isUrgent)
    }

    private fun post(
        context: Context,
        title: String,
        text: String,
        isUrgent: Boolean,
    ) {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val openApp =
            PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_stat_name)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setPriority(if (isUrgent) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(NotificationCompat.CATEGORY_REMINDER)
                .setContentIntent(openApp)
                .setAutoCancel(true)
                .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }

    private fun alarmIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, DailyReminderReceiver::class.java).setAction(DailyReminderReceiver.ACTION_REMIND),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}

class DailyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        when (intent.action) {
            ACTION_REMIND -> {
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        DailyReminder.notify(context)
                        DailyReminder.schedule(context)
                    } finally {
                        pending.finish()
                    }
                }
            }
            // Alarms don't survive a reboot or an app update.
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED -> DailyReminder.schedule(context)
            // The alarm is set for a fixed instant, and the widgets show dates.
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_LOCALE_CHANGED -> {
                DailyReminder.schedule(context)
                val pending = goAsync()
                CoroutineScope(Dispatchers.IO).launch {
                    try {
                        Widgets.updateAll(context)
                    } finally {
                        pending.finish()
                    }
                }
            }
        }
    }

    companion object {
        const val ACTION_REMIND = "com.sameerasw.balance.action.DAILY_REMINDER"
    }
}
