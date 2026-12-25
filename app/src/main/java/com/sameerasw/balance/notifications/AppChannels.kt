package com.sameerasw.balance.notifications

import android.app.NotificationChannel
import android.app.NotificationChannelGroup
import android.app.NotificationManager
import android.content.Context
import androidx.annotation.StringRes
import com.sameerasw.balance.R

private enum class ChannelGroup(
    val id: String,
    @param:StringRes val nameRes: Int,
) {
    GENERAL("general", R.string.app_name),
    GUMROAD("gumroad", R.string.gumroad),
    GITHUB("github", R.string.sponsors_title),
    COFFEE("coffee", R.string.coffee_title),
}

// Android fixes a channel's importance once it's created: raising one later needs a new id.
enum class AppChannel(
    val id: String,
    @param:StringRes private val nameRes: Int,
    private val group: ChannelGroup,
    private val importance: Int,
    private val showsBadge: Boolean = true,
) {
    REMINDER("daily_reminder", R.string.reminder_channel, ChannelGroup.GENERAL, NotificationManager.IMPORTANCE_DEFAULT),
    REMINDER_MISSED("missed_days_reminder", R.string.reminder_missed_channel, ChannelGroup.GENERAL, NotificationManager.IMPORTANCE_HIGH),
    CONNECTION_TEST(
        "connection_tests",
        R.string.connection_test_channel,
        ChannelGroup.GENERAL,
        NotificationManager.IMPORTANCE_DEFAULT,
        showsBadge = false,
    ),
    GUMROAD_SALES("gumroad_sales", R.string.gumroad_sales_channel, ChannelGroup.GUMROAD, NotificationManager.IMPORTANCE_DEFAULT),

    // Low makes no sound but still shows its icon in the status bar, unlike minimum
    GUMROAD_RECURRING(
        "gumroad_recurring_sales",
        R.string.gumroad_recurring_channel,
        ChannelGroup.GUMROAD,
        NotificationManager.IMPORTANCE_LOW,
        showsBadge = false,
    ),
    GITHUB_SPONSORS("github_sponsors", R.string.sponsors_channel, ChannelGroup.GITHUB, NotificationManager.IMPORTANCE_DEFAULT),
    COFFEE_SUPPORT("coffee_support", R.string.coffee_channel, ChannelGroup.COFFEE, NotificationManager.IMPORTANCE_DEFAULT),
    COFFEE_MEMBERS("coffee_members", R.string.coffee_members_channel, ChannelGroup.COFFEE, NotificationManager.IMPORTANCE_DEFAULT),
    ;

    companion object {
        // Safe to repeat: it only refreshes names and adds what's missing, and keeps the user's own choices.
        fun createAll(context: Context) {
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannelGroups(ChannelGroup.entries.map { NotificationChannelGroup(it.id, context.getString(it.nameRes)) })
            manager.createNotificationChannels(
                entries.map { channel ->
                    NotificationChannel(channel.id, context.getString(channel.nameRes), channel.importance).apply {
                        group = channel.group.id
                        setShowBadge(channel.showsBadge)
                    }
                },
            )
        }
    }
}
