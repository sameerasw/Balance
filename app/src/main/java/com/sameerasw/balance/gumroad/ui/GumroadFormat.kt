package com.sameerasw.balance.gumroad.ui

import androidx.annotation.StringRes
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.data.parseDateTime
import com.sameerasw.balance.utils.FormatUtil
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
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
        Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

    fun dateTime(value: String?): String =
        value
            ?.let(::parseDateTime)
            ?.let { dateTime(it.toInstant().toEpochMilli()) }
            .orEmpty()

    fun dateTime(timestamp: Long): String =
        Instant
            .ofEpochMilli(timestamp)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))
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
