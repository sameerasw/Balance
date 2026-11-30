package com.sameerasw.balance.utils

import android.content.Context
import android.text.format.DateFormat
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Date
import java.util.Locale

object FormatUtil {
    fun formatAmount(amountCents: Long): String =
        NumberFormat.getNumberInstance(Locale.getDefault()).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(BigDecimal.valueOf(amountCents, 2))

    // Uses the device's date order and 12/24-hour setting.
    fun formatDateTime(
        context: Context,
        timestamp: Long,
    ): String {
        val date = Date(timestamp)
        return DateFormat.getDateFormat(context).format(date) + " " + DateFormat.getTimeFormat(context).format(date)
    }

    // Accepts digits with at most one '.' and two decimals; returns null for anything else or zero.
    fun parseAmountToCents(input: String): Long? {
        if (input.isBlank() || !AMOUNT_INPUT.matches(input)) return null
        val cents = input.toBigDecimalOrNull()?.movePointRight(2)?.toLong() ?: return null
        return cents.takeIf { it > 0 }
    }

    fun isValidAmountInput(input: String): Boolean = input.isEmpty() || AMOUNT_INPUT.matches(input)

    private val AMOUNT_INPUT = Regex("^\\d{0,12}(\\.\\d{0,2})?$")
}
