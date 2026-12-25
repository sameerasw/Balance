package com.sameerasw.balance.utils

import android.content.Context
import android.text.format.DateFormat
import androidx.compose.runtime.mutableStateOf
import androidx.core.text.util.LocalePreferences
import java.math.BigDecimal
import java.math.BigInteger
import java.text.DecimalFormatSymbols
import java.text.NumberFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.format.FormatStyle
import java.time.temporal.WeekFields
import java.util.Date
import java.util.Locale

object FormatUtil {
    fun formatAmount(amountCents: Long): String =
        NumberFormat.getNumberInstance(Locale.getDefault()).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(BigDecimal.valueOf(amountCents, 2))

    fun formatCount(count: Int): String = NumberFormat.getIntegerInstance(Locale.getDefault()).format(count)

    fun formatPercent(fraction: Float): String = NumberFormat.getPercentInstance(Locale.getDefault()).format(fraction)

    // The weekday, day and month, in the order the device's region writes them.
    fun formatDate(timestamp: Long): String = localDate(timestamp).format(bestFormatter("EEEdMMM"))

    fun formatDate(
        date: LocalDate,
        style: FormatStyle,
    ): String = date.format(DateTimeFormatter.ofLocalizedDate(style).localized())

    fun formatDate(
        timestamp: Long,
        style: FormatStyle,
    ): String = formatDate(localDate(timestamp), style)

    fun formatMonth(month: YearMonth): String = month.format(bestFormatter("yMMMM"))

    // Follows the device's 12/24-hour setting.
    fun formatTime(
        context: Context,
        timestamp: Long,
    ): String {
        observeDeviceFormat()
        return DateFormat.getTimeFormat(context).format(Date(timestamp))
    }

    fun formatDateTime(
        context: Context,
        timestamp: Long,
    ): String = "${formatDate(timestamp, FormatStyle.MEDIUM)} · ${formatTime(context, timestamp)}"

    // Includes the regional preference that can be set apart from the language.
    fun firstDayOfWeek(): DayOfWeek {
        val preferred = LocalePreferences.getFirstDayOfWeek()
        return DayOfWeek.entries.firstOrNull { it.name.take(3).equals(preferred, ignoreCase = true) }
            ?: WeekFields.of(Locale.getDefault()).firstDayOfWeek
    }

    val decimalSeparator: Char
        get() = DecimalFormatSymbols.getInstance(Locale.getDefault()).decimalSeparator

    // Changing the clock format or time zone doesn't restart an activity, so text on screen watches this instead.
    fun refreshDeviceFormat(context: Context) {
        deviceFormat.value = DateFormat.is24HourFormat(context) to ZoneId.systemDefault()
    }

    private val deviceFormat = mutableStateOf<Pair<Boolean, ZoneId>?>(null)

    private fun observeDeviceFormat() = deviceFormat.value

    private fun localDate(timestamp: Long): LocalDate {
        observeDeviceFormat()
        return Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).toLocalDate()
    }

    private fun bestFormatter(skeleton: String): DateTimeFormatter =
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(Locale.getDefault(), skeleton)).localized()

    private fun DateTimeFormatter.localized(): DateTimeFormatter {
        val locale = Locale.getDefault()
        return withLocale(locale).withDecimalStyle(DecimalStyle.of(locale))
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
        if (!input.contains('.')) return grouped
        val decimals = input.substringAfter('.').map { symbols.zeroDigit + it.digitToInt() }.joinToString("")
        return grouped + symbols.decimalSeparator + decimals
    }

    // Plain keypad text for an amount, without grouping or trailing zeros: 1250 -> "12.5".
    fun amountToInput(amountCents: Long): String = BigDecimal.valueOf(amountCents, 2).stripTrailingZeros().toPlainString()

    fun isValidAmountInput(input: String): Boolean = input.isEmpty() || AMOUNT_INPUT.matches(input)

    private val AMOUNT_INPUT = Regex("^\\d{0,12}(\\.\\d{0,2})?$")
}
