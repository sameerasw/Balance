package com.sameerasw.balance.utils

import android.content.Context
import android.text.format.DateFormat
import java.math.BigDecimal
import java.math.BigInteger
import java.text.DecimalFormatSymbols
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

    // Keypad input shown with the locale's grouping and decimal separator ("1200.5" -> "1,200.5"),
    // so it lines up character by character with formatAmount() when the sheet morphs between them.
    fun formatInputForDisplay(input: String): String {
        if (input.isEmpty()) return "0"
        val symbols = DecimalFormatSymbols.getInstance(Locale.getDefault())
        val whole = input.substringBefore('.')
        val grouped =
            NumberFormat.getIntegerInstance(Locale.getDefault()).format(whole.toBigIntegerOrNull() ?: BigInteger.ZERO)
        return if (input.contains('.')) grouped + symbols.decimalSeparator + input.substringAfter('.') else grouped
    }

    // Plain keypad text for an amount, without grouping or trailing zeros: 1250 -> "12.5".
    fun amountToInput(amountCents: Long): String = BigDecimal.valueOf(amountCents, 2).stripTrailingZeros().toPlainString()

    fun isValidAmountInput(input: String): Boolean = input.isEmpty() || AMOUNT_INPUT.matches(input)

    private val AMOUNT_INPUT = Regex("^\\d{0,12}(\\.\\d{0,2})?$")
}
