package com.sameerasw.balance.domain.model

// A preset transaction type, e.g. "Salary" for money in or "Food" for money out.
data class Category(
    val id: Long,
    val name: String,
    val type: TransactionType,
    val imageUri: String? = null,
    val color: Int? = null,
) {
    val initial: String
        get() = name.trim().firstOrNull()?.uppercase() ?: ""
}
