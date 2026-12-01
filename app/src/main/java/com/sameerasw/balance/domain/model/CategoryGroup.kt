package com.sameerasw.balance.domain.model

// Preset groups a type can belong to. Stored by enum name in the type's group column.
enum class CategoryGroup {
    COMMUTE,
    FUEL,
    BILLS,
    UTILITIES,
    MOBILE,
    INTERNET,
    HOUSING,
    FOOD,
    GROCERIES,
    SHOPPING,
    HEALTH,
    FITNESS,
    ENTERTAINMENT,
    GAMING,
    EDUCATION,
    TRAVEL,
    PETS,
    GIFTS,
    INCOME,
    SAVINGS,
    ;

    companion object {
        // Unknown or blank values (like older free-text groups) count as no group.
        fun fromKey(key: String?): CategoryGroup? = entries.firstOrNull { it.name == key }
    }
}
