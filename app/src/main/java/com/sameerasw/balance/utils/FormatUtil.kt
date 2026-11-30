package com.sameerasw.balance.utils

import java.text.NumberFormat
import java.util.Locale

object FormatUtil {
    fun formatAmount(amount: Double): String =
        NumberFormat.getNumberInstance(Locale.getDefault()).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }.format(amount)
}
