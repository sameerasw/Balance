package com.sameerasw.balance.domain.model

import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

private const val HOUR_MS = 60 * 60 * 1000L
private const val DAY_MS = 24 * HOUR_MS

// How far apart two occurrences can be and still count as the same slot of a cycle.
enum class RepeatFrequency(
    val sameSlotToleranceMs: Long,
) {
    DAILY(3 * HOUR_MS),
    WEEKLY(DAY_MS),
    MONTHLY(5 * DAY_MS),
    YEARLY(15 * DAY_MS),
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

    // Same type, amount and frequency, with one schedule landing on (or close to) the other's cycle.
    // Covers an older occurrence being added with a repeat after a newer one already had its own rule.
    fun isSameScheduleAs(other: RecurringTransaction): Boolean =
        type == other.type &&
            amountCents == other.amountCents &&
            frequency == other.frequency &&
            (hasOccurrenceNear(other.startAt) || other.hasOccurrenceNear(startAt))

    private fun hasOccurrenceNear(time: Long): Boolean {
        val tolerance = frequency.sameSlotToleranceMs
        var index = 0
        while (true) {
            val at = occurrenceAt(index)
            if (abs(at - time) <= tolerance) return true
            if (at > time + tolerance) return false
            index++
        }
    }
}
