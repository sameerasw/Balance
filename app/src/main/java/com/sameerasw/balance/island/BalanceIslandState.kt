package com.sameerasw.balance.island

import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.Transaction

data class BalanceIslandState(
    val balanceCents: Long = 0L,
    val monthInCents: Long = 0L,
    val monthOutCents: Long = 0L,
    val recentTransactions: List<Transaction> = emptyList(),
    val categoriesById: Map<Long, Category> = emptyMap(),
    val showCompact: Boolean = false,
    val payout: PayoutIslandState? = null,
)
