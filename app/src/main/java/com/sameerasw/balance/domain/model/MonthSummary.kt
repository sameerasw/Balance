package com.sameerasw.balance.domain.model

import java.time.YearMonth

data class MonthSummary(
    val month: YearMonth,
    val inCents: Long,
    val outCents: Long,
    // Running balance after every transaction up to the end of this month.
    val endBalanceCents: Long,
)
