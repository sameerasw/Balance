package com.sameerasw.balance.data.repository

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.sameerasw.balance.widget.WidgetPages
import java.time.LocalDate
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

class SettingsRepository(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isPitchBlackThemeEnabled(): Boolean = prefs.getBoolean(KEY_PITCH_BLACK_THEME, false)

    fun setPitchBlackThemeEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_PITCH_BLACK_THEME, enabled) }
    }

    fun isBlurEnabled(): Boolean = prefs.getBoolean(KEY_BLUR_ENABLED, true)

    fun setBlurEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_BLUR_ENABLED, enabled) }
    }

    fun isHapticsEnabled(): Boolean = prefs.getBoolean(KEY_HAPTICS_ENABLED, true)

    fun setHapticsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_HAPTICS_ENABLED, enabled) }
    }

    fun isShowTimeEnabled(): Boolean = prefs.getBoolean(KEY_SHOW_TIME, true)

    fun setShowTimeEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SHOW_TIME, enabled) }
    }

    fun isReminderEnabled(): Boolean = prefs.getBoolean(KEY_REMINDER_ENABLED, false)

    fun setReminderEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_REMINDER_ENABLED, enabled) }
    }

    // Minutes after midnight; 8 PM by default, when the day's spending is usually done.
    fun reminderMinutes(): Int = prefs.getInt(KEY_REMINDER_MINUTES, 20 * 60)

    fun setReminderMinutes(minutes: Int) {
        prefs.edit { putInt(KEY_REMINDER_MINUTES, minutes) }
    }

    fun isAppLockEnabled(): Boolean = prefs.getBoolean(KEY_APP_LOCK, false)

    fun setAppLockEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_APP_LOCK, enabled) }
    }

    fun isDeveloperModeEnabled(): Boolean = prefs.getBoolean(KEY_DEVELOPER_MODE_ENABLED, false)

    fun setDeveloperModeEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_DEVELOPER_MODE_ENABLED, enabled) }
    }

    fun isSmsMonitorEnabled(): Boolean = prefs.getBoolean(KEY_SMS_MONITOR_ENABLED, false)

    fun setSmsMonitorEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SMS_MONITOR_ENABLED, enabled) }
    }

    fun enabledSmsBanks(): Set<String> = prefs.getStringSet(KEY_SMS_BANKS, null) ?: DEFAULT_SMS_BANKS

    fun setSmsBankEnabled(bankId: String, enabled: Boolean) {
        val banks = enabledSmsBanks().toMutableSet().apply { if (enabled) add(bankId) else remove(bankId) }
        prefs.edit { putStringSet(KEY_SMS_BANKS, banks) }
    }

    fun isIslandCompactEnabled(): Boolean = prefs.getBoolean(KEY_ISLAND_COMPACT, false)

    fun setIslandCompactEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_ISLAND_COMPACT, enabled) }
    }

    fun isGumroadGroupedByMonth(): Boolean = prefs.getBoolean(KEY_GUMROAD_GROUP_BY_MONTH, false)

    fun setGumroadGroupedByMonth(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_GUMROAD_GROUP_BY_MONTH, enabled) }
    }

    fun gumroadStartDate(): LocalDate? =
        prefs.getLong(KEY_GUMROAD_START_DATE, Long.MIN_VALUE).takeIf { it != Long.MIN_VALUE }?.let(LocalDate::ofEpochDay)

    fun setGumroadStartDate(date: LocalDate?) {
        prefs.edit { if (date == null) remove(KEY_GUMROAD_START_DATE) else putLong(KEY_GUMROAD_START_DATE, date.toEpochDay()) }
    }

    fun isSaleNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_SALE_NOTIFICATIONS, false)

    fun setSaleNotificationsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SALE_NOTIFICATIONS, enabled) }
    }

    fun isRecurringSaleNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_RECURRING_SALE_NOTIFICATIONS, false)

    fun setRecurringSaleNotificationsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_RECURRING_SALE_NOTIFICATIONS, enabled) }
    }

    fun saleCheckMinutes(): Int = prefs.getInt(KEY_SALE_CHECK_MINUTES, 5)

    fun setSaleCheckMinutes(minutes: Int) {
        prefs.edit { putInt(KEY_SALE_CHECK_MINUTES, minutes) }
    }

    fun isSalePushSubscribed(): Boolean = prefs.getBoolean(KEY_SALE_PUSH_SUBSCRIBED, false)

    fun setSalePushSubscribed(subscribed: Boolean) {
        prefs.edit { putBoolean(KEY_SALE_PUSH_SUBSCRIBED, subscribed) }
    }

    // 0 while pings aren't known to arrive.
    fun lastSalePing(): Long = prefs.getLong(KEY_LAST_SALE_PING, 0L)

    fun setLastSalePing(timestamp: Long) {
        prefs.edit { putLong(KEY_LAST_SALE_PING, timestamp) }
    }

    fun isSponsorNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_SPONSOR_NOTIFICATIONS, false)

    fun setSponsorNotificationsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_SPONSOR_NOTIFICATIONS, enabled) }
    }

    fun isCoffeeNotificationsEnabled(): Boolean = prefs.getBoolean(KEY_COFFEE_NOTIFICATIONS, false)

    fun setCoffeeNotificationsEnabled(enabled: Boolean) {
        prefs.edit { putBoolean(KEY_COFFEE_NOTIFICATIONS, enabled) }
    }

    fun isCoffeePushSubscribed(): Boolean = prefs.getBoolean(KEY_COFFEE_PUSH_SUBSCRIBED, false)

    fun setCoffeePushSubscribed(subscribed: Boolean) {
        prefs.edit { putBoolean(KEY_COFFEE_PUSH_SUBSCRIBED, subscribed) }
    }

    // Each Summary widget has its own.
    fun widgetPages(appWidgetId: Int): WidgetPages = WidgetPages.parse(prefs.getString(widgetPagesKey(appWidgetId), null))

    fun setWidgetPages(
        appWidgetId: Int,
        pages: WidgetPages,
    ) {
        prefs.edit { putString(widgetPagesKey(appWidgetId), pages.serialize()) }
    }

    fun clearWidgetPages(appWidgetIds: IntArray) {
        prefs.edit { appWidgetIds.forEach { remove(widgetPagesKey(it)) } }
    }

    fun observeWidgetPages(appWidgetId: Int): Flow<WidgetPages> =
        callbackFlow {
            val listener =
                SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                    if (key == widgetPagesKey(appWidgetId)) trySend(widgetPages(appWidgetId))
                }
            prefs.registerOnSharedPreferenceChangeListener(listener)
            trySend(widgetPages(appWidgetId))
            awaitClose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
        }.conflate()

    private fun widgetPagesKey(appWidgetId: Int) = KEY_WIDGET_PAGES_PREFIX + appWidgetId

    // USD cents; 0 notifies for every sale.
    fun saleMinimumCents(): Long = prefs.getLong(KEY_SALE_MINIMUM, 0L)

    fun setSaleMinimumCents(cents: Long) {
        prefs.edit { putLong(KEY_SALE_MINIMUM, cents) }
    }

    companion object {
        private val DEFAULT_SMS_BANKS = setOf("boc")
        const val KEY_SMS_MONITOR_ENABLED = "sms_monitor_enabled"
        const val KEY_SMS_BANKS = "sms_banks"
        private const val PREFS_NAME = "balance_preferences"
        const val KEY_PITCH_BLACK_THEME = "pitch_black_theme"
        const val KEY_BLUR_ENABLED = "blur_enabled"
        const val KEY_HAPTICS_ENABLED = "haptics_enabled"
        const val KEY_DEVELOPER_MODE_ENABLED = "developer_mode_enabled"
        const val KEY_SHOW_TIME = "show_time"
        const val KEY_REMINDER_ENABLED = "reminder_enabled"
        const val KEY_APP_LOCK = "app_lock"
        const val KEY_REMINDER_MINUTES = "reminder_minutes"
        const val KEY_ISLAND_COMPACT = "island_compact"
        const val KEY_GUMROAD_GROUP_BY_MONTH = "gumroad_group_by_month"
        const val KEY_GUMROAD_START_DATE = "gumroad_start_date"
        const val KEY_SALE_NOTIFICATIONS = "gumroad_sale_notifications"
        const val KEY_RECURRING_SALE_NOTIFICATIONS = "gumroad_recurring_sale_notifications"
        const val KEY_SALE_CHECK_MINUTES = "gumroad_sale_check_minutes"
        const val KEY_SALE_PUSH_SUBSCRIBED = "gumroad_sale_push_subscribed"
        const val KEY_LAST_SALE_PING = "gumroad_last_sale_ping"
        const val KEY_SPONSOR_NOTIFICATIONS = "github_sponsor_notifications"
        const val KEY_COFFEE_NOTIFICATIONS = "coffee_notifications"
        const val KEY_COFFEE_PUSH_SUBSCRIBED = "coffee_push_subscribed"
        const val KEY_WIDGET_PAGES_PREFIX = "summary_widget_pages_"
        const val KEY_SALE_MINIMUM = "gumroad_sale_minimum_cents"
    }
}
