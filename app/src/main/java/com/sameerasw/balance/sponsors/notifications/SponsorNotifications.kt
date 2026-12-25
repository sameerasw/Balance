package com.sameerasw.balance.sponsors.notifications

import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.core.app.NotificationCompat
import com.sameerasw.balance.MainActivity
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.notifications.SaleNotifications
import com.sameerasw.balance.notifications.AppChannel
import com.sameerasw.balance.notifications.markAsTest
import com.sameerasw.balance.sponsors.data.api.SponsorActivityDto
import com.sameerasw.balance.sponsors.data.api.SponsorDto
import com.sameerasw.balance.sponsors.data.api.SponsorTierDto
import com.sameerasw.balance.sponsors.data.createdMillis
import com.sameerasw.balance.sponsors.data.sponsorName
import com.sameerasw.balance.sponsors.ui.tierLabel
import java.net.URL
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object SponsorNotifications {
    const val EXTRA_OPEN_SPONSORS = "open_sponsors"

    private const val SPONSOR_ID = 3001
    private const val SUMMARY_ID = 3002
    private const val REQUEST_CODE = 3001
    private const val SPONSORS_PINK = 0xFFDB61A2.toInt()
    private const val AVATAR_TIMEOUT_MS = 5_000

    suspend fun post(
        context: Context,
        sponsors: List<SponsorActivityDto>,
        isTest: Boolean = false,
    ) {
        if (sponsors.isEmpty() || !SaleNotifications.hasPermission(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        sponsors.forEachIndexed { index, sponsor ->
            val notification =
                base(context)
                    .setContentTitle(context.getString(R.string.sponsors_notification_title, context.tierLabel(sponsor.sponsorsTier)))
                    .setContentText(sponsor.sponsorName ?: context.getString(R.string.sponsors_private))
                    .setLargeIcon(avatar(sponsor))
                    .setWhen(sponsor.createdMillis ?: System.currentTimeMillis())
                    .setShowWhen(true)
                    // One sound for the whole batch
                    .setSilent(index < sponsors.lastIndex)
                    .markAsTest(context, isTest)
                    .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                    .setPublicVersion(base(context).setContentTitle(context.getString(R.string.sponsors_channel)).build())
                    .build()
            manager.notify(sponsor.id, SPONSOR_ID, notification)
        }
        if (sponsors.size > 1) {
            manager.notify(SUMMARY_ID, base(context).setGroupSummary(true).setSilent(true).build())
        }
    }

    suspend fun postTest(context: Context) =
        post(
            context,
            listOf(
                SponsorActivityDto(
                    id = "test",
                    timestamp = null,
                    sponsor = SponsorDto(login = "octocat", name = null, avatarUrl = null),
                    sponsorsTier = SponsorTierDto(isOneTime = false, monthlyPriceInCents = 500),
                ),
            ),
            isTest = true,
        )

    private fun base(context: Context): NotificationCompat.Builder =
        NotificationCompat
            .Builder(context, AppChannel.GITHUB_SPONSORS.id)
            .setSmallIcon(R.drawable.brand_github)
            .setColor(SPONSORS_PINK)
            .setGroup(AppChannel.GITHUB_SPONSORS.id)
            .setCategory(NotificationCompat.CATEGORY_SOCIAL)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setContentIntent(
                PendingIntent.getActivity(
                    context,
                    REQUEST_CODE,
                    Intent(context, MainActivity::class.java)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        .putExtra(EXTRA_OPEN_SPONSORS, true),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            ).setAutoCancel(true)

    private suspend fun avatar(sponsor: SponsorActivityDto): Bitmap? {
        val url = sponsor.sponsor?.avatarUrl ?: return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val connection = URL(url).openConnection()
                connection.connectTimeout = AVATAR_TIMEOUT_MS
                connection.readTimeout = AVATAR_TIMEOUT_MS
                connection.getInputStream().use { BitmapFactory.decodeStream(it) }
            }.getOrNull()
        }
    }
}
