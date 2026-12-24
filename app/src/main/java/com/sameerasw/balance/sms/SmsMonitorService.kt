package com.sameerasw.balance.sms

import android.app.Notification
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Parcelable
import android.provider.Settings
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationManagerCompat
import androidx.glance.appwidget.updateAll
import com.sameerasw.balance.data.local.BalanceDatabase
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.data.repository.TransactionRepository
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.data.GumroadRepository
import com.sameerasw.balance.widget.BalanceWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class SmsMonitorService : NotificationListenerService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        if (sbn.packageName !in SOURCE_PACKAGES) return
        val notification = sbn.notification
        if (notification.flags and Notification.FLAG_GROUP_SUMMARY != 0) return

        val settings = SettingsRepository(this)
        if (!settings.isSmsMonitorEnabled()) return
        val enabledBanks = settings.enabledSmsBanks()

        val messages = extractMessages(notification)
        if (messages.isEmpty()) return

        scope.launch {
            messages.forEach { (sender, body) ->
                val bank = SmsBank.entries.firstOrNull { it.id in enabledBanks && it.matchesSender(sender) } ?: return@forEach
                val parsed = bank.parse(body) ?: return@forEach
                log(parsed, sbn.postTime)
            }
        }
    }

    // Banks sometimes send the same SMS several times, and the listener also re-fires when the
    // messaging app updates its notification. A repeat carries the exact same amount and resulting
    // balance, while a genuine second purchase of the same amount moves the balance, so that pair is the key.
    private suspend fun log(sms: ParsedSms, postedAt: Long) =
        insertLock.withLock {
            val dao = BalanceDatabase.getInstance(this).transactionDao()
            if (dao.countSmsMatches(Transaction.SOURCE_SMS, sms.type.name, sms.amountCents, sms.balanceCents) > 0) {
                return@withLock
            }
            val transactions = TransactionRepository(this)
            val isPayoutDeposit =
                sms.type == TransactionType.DEPOSIT &&
                    transactions.mergeSmsIntoPayoutDeposit(sms.amountCents, sms.balanceCents, postedAt)
            if (!isPayoutDeposit) {
                transactions.addSmsTransaction(
                    type = sms.type,
                    amountCents = sms.amountCents,
                    note = "",
                    balanceCents = sms.balanceCents,
                    timestamp = postedAt,
                )
                GumroadRepository.getInstance(this).linkMatches()
            }
            BalanceWidget().updateAll(this)
        }

    private fun extractMessages(notification: Notification): List<Pair<String, String>> {
        val extras = notification.extras
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()

        @Suppress("DEPRECATION")
        val styled =
            extras.getParcelableArray(Notification.EXTRA_MESSAGES)
                ?.let { Notification.MessagingStyle.Message.getMessagesFromBundleArray(it as Array<Parcelable>) }
                .orEmpty()
                .mapNotNull { message ->
                    val text = message.text?.toString() ?: return@mapNotNull null
                    val sender = message.senderPerson?.name?.toString() ?: title
                    sender to text
                }
        if (styled.isNotEmpty()) return styled

        val text =
            (extras.getCharSequence(Notification.EXTRA_BIG_TEXT) ?: extras.getCharSequence(Notification.EXTRA_TEXT))
                ?.toString()
                ?: return emptyList()
        return listOf(title to text)
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private val insertLock = Mutex()

        // com.android.shell lets `adb shell cmd notification post` stand in for a real SMS while testing.
        private val SOURCE_PACKAGES =
            setOf(
                "com.google.android.apps.messaging",
                "com.samsung.android.messaging",
                "com.android.mms",
                "com.android.shell",
            )

        fun isPermissionGranted(context: Context): Boolean =
            NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

        fun settingsIntent(context: Context) =
            Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
                .putExtra(
                    Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME,
                    ComponentName(context, SmsMonitorService::class.java).flattenToString(),
                )
    }
}
