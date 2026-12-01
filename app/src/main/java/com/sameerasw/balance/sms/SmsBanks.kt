package com.sameerasw.balance.sms

import androidx.annotation.StringRes
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.TransactionType

data class ParsedSms(
    val type: TransactionType,
    val amountCents: Long,
    val balanceCents: Long,
)

enum class SmsBank(
    val id: String,
    @StringRes val labelRes: Int,
    private val senders: Set<String>,
) {
    BOC("boc", R.string.sms_bank_boc, setOf("BOC")),
    ;

    fun matchesSender(sender: String): Boolean = sender.trim().uppercase() in senders

    // e.g. "POS/ATM Transaction Rs 748.25 From A/C No XXXXXXXXXX023. Balance available Rs 972905.89 - ..."
    fun parse(body: String): ParsedSms? {
        val amount = AMOUNT.find(body)?.groupValues?.get(1)?.toCents() ?: return null
        val balance = BALANCE.find(body)?.groupValues?.get(1)?.toCents() ?: return null
        val type =
            when {
                DEPOSIT_HINT.containsMatchIn(body) -> TransactionType.DEPOSIT
                WITHDRAWAL_HINT.containsMatchIn(body) -> TransactionType.WITHDRAWAL
                else -> return null
            }
        return ParsedSms(type, amount, balance)
    }

    companion object {
        private val AMOUNT = Regex("""Rs\.?\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
        private val BALANCE = Regex("""Balance available Rs\.?\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE)
        private val WITHDRAWAL_HINT = Regex("""\bFrom A/C\b|debited|withdraw""", RegexOption.IGNORE_CASE)
        private val DEPOSIT_HINT = Regex("""\bTo A/C\b|credited|deposit""", RegexOption.IGNORE_CASE)

        private fun String.toCents(): Long? =
            replace(",", "").toBigDecimalOrNull()?.movePointRight(2)?.toLong()
    }
}
