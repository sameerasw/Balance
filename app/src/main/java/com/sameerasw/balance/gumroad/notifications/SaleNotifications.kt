package com.sameerasw.balance.gumroad.notifications

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import com.sameerasw.balance.MainActivity
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.data.api.SaleDto
import com.sameerasw.balance.gumroad.ui.GumroadFormat
import com.sameerasw.balance.notifications.AppChannel
import com.sameerasw.balance.notifications.markAsTest
import java.time.OffsetDateTime

object SaleNotifications {
    const val EXTRA_OPEN_SALES = "open_sales"

    private const val SALE_ID = 2001
    private const val SUMMARY_ID = 2002
    private const val PING_TEST_ID = 2003
    private const val REQUEST_CODE = 2001
    private const val GUMROAD_PINK = 0xFFFF90E8.toInt()
    private const val LARGE_ICON_DP = 48

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    fun post(
        context: Context,
        sales: List<SaleDto>,
        isTest: Boolean = false,
    ) {
        if (sales.isEmpty() || !hasPermission(context)) return
        val (recurring, purchases) = sales.partition { it.isRecurring }
        postGroup(context, AppChannel.GUMROAD_SALES, purchases, isTest)
        postGroup(context, AppChannel.GUMROAD_RECURRING, recurring, isTest)
    }

    fun postPingTest(context: Context) {
        if (!hasPermission(context)) return
        val notification =
            base(context, AppChannel.CONNECTION_TEST)
                .setContentTitle(context.getString(R.string.gumroad_ping_test_title))
                .setContentText(context.getString(R.string.gumroad_ping_test_text))
                .setLargeIcon(logo(context))
                .build()
        context.getSystemService(NotificationManager::class.java).notify(PING_TEST_ID, notification)
    }

    fun postTest(context: Context) {
        val now = OffsetDateTime.now().toString()
        val sale =
            SaleDto(
                id = "test",
                email = "customer@example.com",
                createdAt = now,
                productName = context.getString(R.string.gumroad_test_product),
                formattedTotalPrice = "$25",
                price = 2_500,
                gumroadFee = 300,
                orderId = null,
                refunded = false,
                recurringCharge = false,
                isGiftReceiverPurchase = false,
                isBundleProductPurchase = false,
            )
        val renewal =
            sale.copy(id = "test_recurring", formattedTotalPrice = "$2.49 a month", price = 249, gumroadFee = 75, recurringCharge = true)
        post(context, listOf(sale, renewal), isTest = true)
    }

    private fun postGroup(
        context: Context,
        channel: AppChannel,
        sales: List<SaleDto>,
        isTest: Boolean,
    ) {
        if (sales.isEmpty()) return
        val manager = context.getSystemService(NotificationManager::class.java)
        val showing =
            manager.activeNotifications
                // Only tests have a timeout
                .filter { it.id == SALE_ID && it.notification.group == channel.id && it.notification.timeoutAfter == 0L }
                .associate { it.tag to it.notification.summaryLine() }
        val posted =
            sales.mapIndexed { index, sale ->
                // One sound for the whole batch
                val isSilent = channel == AppChannel.GUMROAD_RECURRING || index < sales.lastIndex
                val notification = build(context, channel, sale, isSilent, isTest)
                manager.notify(sale.id, SALE_ID, notification)
                sale.id to notification.summaryLine()
            }
        val lines = (showing + posted).values.toList()
        if (!isTest && lines.size > 1) manager.notify(channel.id, SUMMARY_ID, summary(context, channel, lines))
    }

    private fun build(
        context: Context,
        channel: AppChannel,
        sale: SaleDto,
        isSilent: Boolean,
        isTest: Boolean,
    ): Notification {
        val title =
            context.getString(
                if (sale.isRecurring) R.string.gumroad_notification_recurring else R.string.gumroad_notification_sale,
                sale.formattedTotalPrice.orEmpty(),
            )
        val product = sale.productName.orEmpty()
        val price = sale.price
        val fee = sale.gumroadFee ?: 0L
        val earned =
            if (price != null && fee in 1 until price) {
                context.getString(R.string.gumroad_notification_after_fees, GumroadFormat.money(price - fee, "USD"))
            } else {
                null
            }
        return base(context, channel)
            .setContentTitle(title)
            .setContentText(product)
            .setStyle(NotificationCompat.BigTextStyle().bigText(listOfNotNull(product, sale.email, earned).joinToString("\n")))
            .setLargeIcon(logo(context))
            .setWhen(sale.createdMillis ?: System.currentTimeMillis())
            .setShowWhen(true)
            .setSilent(isSilent)
            .markAsTest(context, isTest)
            // Hides the amount and the buyer's email on a locked screen
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(
                base(context, channel)
                    .setContentTitle(context.getString(if (sale.isRecurring) R.string.gumroad_recurring_channel else R.string.gumroad_sales_channel))
                    .build(),
            ).build()
    }

    private fun summary(
        context: Context,
        channel: AppChannel,
        lines: List<CharSequence>,
    ): Notification {
        val pluralRes =
            if (channel == AppChannel.GUMROAD_RECURRING) R.plurals.gumroad_notification_recurring_count else R.plurals.gumroad_notification_sale_count
        val title = context.resources.getQuantityString(pluralRes, lines.size, lines.size)
        return base(context, channel)
            .setContentTitle(title)
            .setStyle(
                NotificationCompat
                    .InboxStyle()
                    .setBigContentTitle(title)
                    .also { style -> lines.forEach(style::addLine) },
            ).setNumber(lines.size)
            .setGroupSummary(true)
            .setSilent(true)
            .build()
    }

    private fun base(
        context: Context,
        channel: AppChannel,
    ): NotificationCompat.Builder =
        NotificationCompat
            .Builder(context, channel.id)
            .setSmallIcon(R.drawable.ic_gumroad_glyph)
            .setColor(GUMROAD_PINK)
            .setGroup(channel.id)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setContentIntent(openSales(context))
            .setAutoCancel(true)

    private fun Notification.summaryLine(): String =
        listOf(NotificationCompat.EXTRA_TITLE, NotificationCompat.EXTRA_TEXT)
            .mapNotNull { extras.getCharSequence(it)?.toString()?.takeIf(String::isNotBlank) }
            .joinToString("  ")

    private fun logo(context: Context) =
        ContextCompat.getDrawable(context, R.drawable.ic_gumroad)?.let { drawable ->
            val size = (LARGE_ICON_DP * context.resources.displayMetrics.density).toInt()
            drawable.toBitmap(size, size)
        }

    private fun openSales(context: Context): PendingIntent =
        PendingIntent.getActivity(
            context,
            REQUEST_CODE,
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                .putExtra(EXTRA_OPEN_SALES, true),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}
