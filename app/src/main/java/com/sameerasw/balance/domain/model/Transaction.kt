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
) {
    val signedAmountCents: Long
        get() = if (type == TransactionType.DEPOSIT) amountCents else -amountCents
}

data class TransactionDraft(
    val type: TransactionType,
    val amountCents: Long,
) {
    val signedAmountCents: Long
        get() = if (type == TransactionType.DEPOSIT) amountCents else -amountCents
}
