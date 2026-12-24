package com.sameerasw.balance.domain.model

enum class TransactionType {
    DEPOSIT,
    WITHDRAWAL,
}

data class Transaction(
    val id: Long,
    val type: TransactionType,
    val amountCents: Long,
    val note: String,
    val timestamp: Long,
    val categoryId: Long? = null,
    val source: String? = null,
    val smsBalanceCents: Long? = null,
    val payoutKey: String? = null,
) {
    val signedAmountCents: Long
        get() = if (type == TransactionType.DEPOSIT) amountCents else -amountCents

    val isFromSms: Boolean
        get() = source == SOURCE_SMS

    companion object {
        const val SOURCE_SMS = "SMS"
    }
}

data class TransactionDraft(
    val type: TransactionType,
    val amountCents: Long,
) {
    val signedAmountCents: Long
        get() = if (type == TransactionType.DEPOSIT) amountCents else -amountCents
}
