package com.sameerasw.balance.sponsors.data

import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.data.PayoutSource
import com.sameerasw.balance.sponsors.data.api.SavedSponsorPayout
import com.sameerasw.balance.sponsors.data.api.SponsorActivityDto
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId

// GitHub only reports the next payout, so earlier ones are remembered here to link to their deposits.
object SponsorPayouts {
    private const val MAX_SAVED = 24
    private const val CURRENCY = "USD"
    private const val STATUS_IN_FLIGHT = "processing"
    private const val STATUS_COMPLETED = "completed"
    private const val ARRIVAL_DAYS = 14L

    fun update(
        saved: List<SavedSponsorPayout>,
        nextDate: LocalDate?,
        nextCents: Long,
        today: LocalDate,
    ): List<SavedSponsorPayout> {
        val past = saved.filter { payout -> payout.localDate?.let { it <= today } == true }
        val next = if (nextDate != null && nextCents > 0) SavedSponsorPayout(nextDate.toString(), nextCents) else null
        return (listOfNotNull(next) + past.filter { it.date != next?.date }).sortedByDescending { it.date }.take(MAX_SAVED)
    }

    fun toPayouts(
        saved: List<SavedSponsorPayout>,
        today: LocalDate,
        zone: ZoneId = ZoneId.systemDefault(),
    ): List<GumroadPayout> =
        saved.mapNotNull { payout ->
            val date = payout.localDate ?: return@mapNotNull null
            GumroadPayout(
                key = PayoutSource.GITHUB_KEY_PREFIX + payout.date,
                amountCents = payout.amountCents,
                currency = CURRENCY,
                status = if (today > date.plusDays(ARRIVAL_DAYS)) STATUS_COMPLETED else STATUS_IN_FLIGHT,
                createdAt = date.atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli(),
                processedAt = null,
                processor = null,
                destination = null,
                isUpcoming = date >= today,
            )
        }

    fun markLinked(
        payouts: List<GumroadPayout>,
        linkedKeys: Set<String>,
    ): List<GumroadPayout> = payouts.map { if (it.key in linkedKeys) it.copy(status = STATUS_COMPLETED) else it }

    private val SavedSponsorPayout.localDate: LocalDate?
        get() = runCatching { LocalDate.parse(date) }.getOrNull()
}

val SponsorActivityDto.createdMillis: Long?
    get() = timestamp?.let { runCatching { OffsetDateTime.parse(it).toInstant().toEpochMilli() }.getOrNull() }

val SponsorActivityDto.sponsorName: String?
    get() = sponsor?.name?.takeIf { it.isNotBlank() } ?: sponsor?.login
