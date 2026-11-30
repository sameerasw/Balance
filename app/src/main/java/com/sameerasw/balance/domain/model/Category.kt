package com.sameerasw.balance.domain.model

// A preset transaction type, e.g. "Salary" for money in or "Food" for money out.
data class Category(
    val id: Long,
    val name: String,
    val type: TransactionType,
    val imageUri: String? = null,
    val color: Int? = null,
    val sortOrder: Int = 0,
) {
    val initial: String
        get() = name.trim().firstOrNull()?.uppercase() ?: ""

    // A nameless type is a custom one: each transaction's note is used as its title instead.
    val isCustom: Boolean
        get() = name.isBlank()
}
