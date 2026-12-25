package com.sameerasw.balance.gumroad.ui

import androidx.annotation.StringRes
import com.sameerasw.balance.BalanceApp
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.data.parseDateTime
import com.sameerasw.balance.utils.FormatUtil
import java.math.BigDecimal
import java.text.DecimalFormat
import java.text.NumberFormat
import java.time.format.FormatStyle
import java.util.Currency
import java.util.Locale

object GumroadFormat {
    fun money(
        cents: Long,
        currency: String,
    ): String =
        runCatching {
            NumberFormat
                .getCurrencyInstance(Locale.getDefault())
                .apply {
                    this.currency = Currency.getInstance(currency)
                    minimumFractionDigits = 2
                    maximumFractionDigits = 2
                }.format(BigDecimal.valueOf(cents, 2))
        }.getOrElse { "${FormatUtil.formatAmount(cents)} $currency".trim() }

    fun timelineAmount(payout: GumroadPayout): String =
        if (payout.isInHomeCurrency) FormatUtil.formatAmount(payout.amountCents) else money(payout.amountCents, payout.currency)

    fun date(timestamp: Long): String =
        FormatUtil.formatDate(timestamp, FormatStyle.MEDIUM)

    fun dateTime(value: String?): String =
        value
            ?.let(::parseDateTime)
            ?.let { dateTime(it.toInstant().toEpochMilli()) }
            .orEmpty()

    fun dateTime(timestamp: Long): String = FormatUtil.formatDateTime(BalanceApp.context, timestamp)

    // Puts the currency's symbol where the device's region writes it.
    fun withSymbol(
        amount: String,
        currency: String,
    ): String {
        val format = NumberFormat.getCurrencyInstance(Locale.getDefault()) as? DecimalFormat ?: return "$amount $currency"
        format.currency = Currency.getInstance(currency)
        return format.positivePrefix + amount + format.positiveSuffix
    }
}

@StringRes
fun GumroadPayout.statusRes(): Int =
    when {
        isPaused -> R.string.gumroad_status_paused
        isUpcoming -> R.string.gumroad_status_upcoming
        isCompleted -> R.string.gumroad_status_completed
        isInFlight -> R.string.gumroad_status_in_flight
        status == "failed" -> R.string.gumroad_status_failed
        else -> R.string.gumroad_status_returned
    }
