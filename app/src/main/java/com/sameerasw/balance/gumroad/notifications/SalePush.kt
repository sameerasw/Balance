package com.sameerasw.balance.gumroad.notifications

import android.content.Context
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.sameerasw.balance.data.repository.SettingsRepository

object SalePush {
    // Matches FCM_TOPIC in the sameerasw.com Worker
    private const val TOPIC = "gumroad_sales"

    // False in builds without a google-services.json
    fun isAvailable(context: Context): Boolean = FirebaseApp.getApps(context).isNotEmpty()

    // Only once a ping has got through, so a half-finished setup keeps the regular checks
    fun isActive(context: Context): Boolean = isAvailable(context) && SettingsRepository(context).lastSalePing() > 0

    fun subscribe(context: Context) {
        val settings = SettingsRepository(context)
        if (!isAvailable(context) || settings.isSalePushSubscribed()) return
        FirebaseMessaging.getInstance().subscribeToTopic(TOPIC).addOnSuccessListener { settings.setSalePushSubscribed(true) }
    }

    fun unsubscribe(context: Context) {
        val settings = SettingsRepository(context)
        if (!isAvailable(context) || !settings.isSalePushSubscribed()) return
        settings.setSalePushSubscribed(false)
        FirebaseMessaging.getInstance().unsubscribeFromTopic(TOPIC)
    }
}

class SalePushService : FirebaseMessagingService() {
    override fun onMessageReceived(message: RemoteMessage) {
        val settings = SettingsRepository(this)
        if (message.data["type"] != "gumroad_sale" || !settings.isSaleNotificationsEnabled()) return
        settings.setLastSalePing(System.currentTimeMillis())
        if (message.data["test"] == "true") SaleNotifications.postPingTest(this) else SaleChecks.checkSoon(this)
    }

    // Topics belong to the token
    override fun onNewToken(token: String) {
        val settings = SettingsRepository(this)
        settings.setSalePushSubscribed(false)
        if (settings.isSaleNotificationsEnabled()) SaleChecks.schedule(this)
    }
}
