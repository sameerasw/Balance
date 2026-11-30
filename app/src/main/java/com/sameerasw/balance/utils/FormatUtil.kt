package com.sameerasw.balance.utils

import android.content.Context
import android.text.format.DateFormat
import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale

object FormatUtil {
    fun formatAmount(amountCents: Long): String =
        NumberFormat.getNumberInstance(Locale.getDefault()).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(BigDecimal.valueOf(amountCents, 2))

    fun formatDateTime(
        context: Context,
        timestamp: Long,
    ): String = "${formatDate(timestamp)} · ${formatTime(context, timestamp)}"

    // Reads like "20th Nov, Mon".
    fun formatDate(timestamp: Long): String {
        val locale = Locale.getDefault()
        val dateTime = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
        val day = dateTime.dayOfMonth
        val month = dateTime.format(DateTimeFormatter.ofPattern("MMM", locale))
        val weekday = dateTime.format(DateTimeFormatter.ofPattern("EEE", locale))
        return "${day}${ordinalSuffix(day, locale)} $month, $weekday"
    }

    // Follows the device's 12/24-hour setting.
    fun formatTime(
        context: Context,
        timestamp: Long,
    ): String = DateFormat.getTimeFormat(context).format(Date(timestamp))

    // English ordinals only; other languages get the plain day number.
    private fun ordinalSuffix(
        day: Int,
        locale: Locale,
    ): String {
        if (locale.language != Locale.ENGLISH.language) return ""
        if (day in 11..13) return "th"
        return when (day % 10) {
            1 -> "st"
            2 -> "nd"
            3 -> "rd"
            else -> "th"
        }
    }

    // Accepts digits with at most one '.' and two decimals; returns null for anything else or zero.
    fun parseAmountToCents(input: String): Long? {
        if (input.isBlank() || !AMOUNT_INPUT.matches(input)) return null
        val cents = input.toBigDecimalOrNull()?.movePointRight(2)?.toLong() ?: return null
        return cents.takeIf { it > 0 }
    }

    // Plain keypad text for an amount, without grouping or trailing zeros: 1250 -> "12.5".
    fun amountToInput(amountCents: Long): String = BigDecimal.valueOf(amountCents, 2).stripTrailingZeros().toPlainString()

    fun isValidAmountInput(input: String): Boolean = input.isEmpty() || AMOUNT_INPUT.matches(input)

    private val AMOUNT_INPUT = Regex("^\\d{0,12}(\\.\\d{0,2})?$")
}
