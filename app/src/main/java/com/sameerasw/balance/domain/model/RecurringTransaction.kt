package com.sameerasw.balance.domain.model

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

enum class RepeatFrequency {
    DAILY,
    WEEKLY,
    MONTHLY,
    YEARLY,
}

// A rule that adds the same transaction on a schedule. Occurrence n falls n periods after startAt, so a
// monthly rule on the 31st stays on the 31st (or the month's last day) instead of drifting earlier.
data class RecurringTransaction(
    val id: Long,
    val type: TransactionType,
    val amountCents: Long,
    val note: String,
    val categoryId: Long?,
    val frequency: RepeatFrequency,
    val startAt: Long,
    // How many occurrences have already been added as transactions.
    val occurrencesCreated: Int,
    // A stopped rule suggests nothing more but is kept, so its past transactions still show as repeating.
    val isStopped: Boolean = false,
) {
    fun occurrenceAt(index: Int): Long {
        val start: ZonedDateTime = Instant.ofEpochMilli(startAt).atZone(ZoneId.systemDefault())
        val n = index.toLong()
        val due =
            when (frequency) {
                RepeatFrequency.DAILY -> start.plusDays(n)
                RepeatFrequency.WEEKLY -> start.plusWeeks(n)
                RepeatFrequency.MONTHLY -> start.plusMonths(n)
                RepeatFrequency.YEARLY -> start.plusYears(n)
            }
        return due.toInstant().toEpochMilli()
    }

    val nextDueAt: Long
        get() = occurrenceAt(occurrencesCreated)
}
