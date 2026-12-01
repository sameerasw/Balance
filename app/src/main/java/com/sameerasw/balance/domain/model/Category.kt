package com.sameerasw.balance.domain.model

// A preset transaction type, e.g. "Salary" for money in or "Food" for money out.
data class Category(
    val id: Long,
    val name: String,
    val type: TransactionType,
    val imageUri: String? = null,
    val color: Int? = null,
    val sortOrder: Int = 0,
    // Key of the preset group this type belongs to; see group.
    val groupName: String? = null,
) {
    val group: CategoryGroup?
        get() = CategoryGroup.fromKey(groupName)

    val initial: String
        get() = name.trim().firstOrNull()?.uppercase() ?: ""

    // A nameless type is a custom one: each transaction's note is used as its title instead.
    val isCustom: Boolean
        get() = name.isBlank()
}
