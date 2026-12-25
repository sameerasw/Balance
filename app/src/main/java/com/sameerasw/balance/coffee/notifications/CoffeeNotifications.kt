package com.sameerasw.balance.coffee.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.sameerasw.balance.MainActivity
import com.sameerasw.balance.R
import com.sameerasw.balance.coffee.data.api.CoffeeEventDto
import com.sameerasw.balance.coffee.data.atMillis
import com.sameerasw.balance.coffee.data.isSubscription
import com.sameerasw.balance.coffee.ui.amountLabel
import com.sameerasw.balance.coffee.ui.supportLabel
import com.sameerasw.balance.coffee.ui.supporterName
import com.sameerasw.balance.gumroad.notifications.SaleNotifications

object CoffeeNotifications {
    const val EXTRA_OPEN_COFFEE = "open_coffee"

    private const val CHANNEL = "coffee_support"
    private const val SUPPORT_ID = 4001
    private const val SUMMARY_ID = 4002
    private const val WEBHOOK_TEST_ID = 4003
    private const val REQUEST_CODE = 4001
    private const val COFFEE_YELLOW = 0xFFFFDD00.toInt()

    fun post(
        context: Context,
        support: List<CoffeeEventDto>,
    ) {
        if (support.isEmpty() || !SaleNotifications.hasPermission(context)) return
        val manager = manager(context)
        support.forEachIndexed { index, event ->
            val titleRes = if (event.isSubscription) R.string.coffee_notification_member else R.string.coffee_notification_support
            val text = "${context.supporterName(event)} · ${context.supportLabel(event)}"
            val notification =
                base(context)
                    .setContentTitle(context.getString(titleRes, context.amountLabel(event)))
                    .setContentText(text)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(listOfNotNull(text, event.note).joinToString("\n")))
                    .setWhen(event.atMillis)
                    .setShowWhen(true)
                    // One sound for the whole batch
                    .setSilent(index < support.lastIndex)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPublicVersion(base(context).setContentTitle(context.getString(R.string.coffee_channel)).build())
                    .build()
            manager.notify(event.id, SUPPORT_ID, notification)
        }
        if (support.size > 1) manager.notify(SUMMARY_ID, base(context).setGroupSummary(true).setSilent(true).build())
    }

    fun postWebhookTest(context: Context) {
        if (!SaleNotifications.hasPermission(context)) return
        val notification =
            base(context)
                .setContentTitle(context.getString(R.string.coffee_webhook_test_title))
                .setContentText(context.getString(R.string.coffee_webhook_test_text))
                .build()
        manager(context).notify(WEBHOOK_TEST_ID, notification)
    }

    fun postTest(context: Context) =
        post(
            context,
            listOf(
                CoffeeEventDto(
                    id = "test",
                    kind = "donation",
                    status = "succeeded",
                    amountCents = 1_500,
                    currency = "USD",
                    at = System.currentTimeMillis() / 1000,
                    interval = null,
                    coffees = 3,
                    name = "Alex",
                    title = null,
                    note = "Keep up the great work!",
                    txn = null,
                ),
            ),
        )

    private fun manager(context: Context): NotificationManager =
        context.getSystemService(NotificationManager::class.java).also {
            it.createNotificationChannel(
                NotificationChannel(CHANNEL, context.getString(R.string.coffee_channel), NotificationManager.IMPORTANCE_DEFAULT),
            )
        }

    private fun base(context: Context): NotificationCompat.Builder =
        NotificationCompat
            .Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.rounded_local_cafe_24)
            .setColor(COFFEE_YELLOW)
            .setGroup(CHANNEL)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    REQUEST_CODE,
                    Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        .putExtra(EXTRA_OPEN_COFFEE, true),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            ).setAutoCancel(true)
}
