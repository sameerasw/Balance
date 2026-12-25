package com.sameerasw.balance.coffee.data

import com.sameerasw.balance.coffee.data.api.CoffeeEventDto
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

val CoffeeEventDto.isSubscription: Boolean
    get() = kind == "membership" || kind == "recurring_donation"

val CoffeeEventDto.isRefunded: Boolean
    get() = status == "refunded"

val CoffeeEventDto.isActiveSubscription: Boolean
    get() = isSubscription && status == "active"

val CoffeeEventDto.atMillis: Long
    get() = (at ?: 0L) * 1000

data class CoffeeTotals(
    val currency: String,
    val monthCents: Long,
    val recurringCents: Long,
    val activeMembers: Int,
)

object CoffeeEvents {
    // In the currency of the newest event; amounts in others can't be added up.
    fun totals(
        events: List<CoffeeEventDto>,
        month: YearMonth,
        zone: ZoneId = ZoneId.systemDefault(),
    ): CoffeeTotals {
        val currency = events.firstOrNull()?.currency ?: DEFAULT_CURRENCY
        val same = events.filter { (it.currency ?: DEFAULT_CURRENCY) == currency }
        val active = same.filter { it.isActiveSubscription }
        return CoffeeTotals(
            currency = currency,
            monthCents =
                same
                    .filter { !it.isSubscription && !it.isRefunded }
                    .filter { YearMonth.from(Instant.ofEpochMilli(it.atMillis).atZone(zone)) == month }
                    .sumOf { it.amountCents ?: 0L },
            recurringCents = active.sumOf { (it.amountCents ?: 0L) / if (it.interval == "year") 12 else 1 },
            activeMembers = events.count { it.isActiveSubscription },
        )
    }

    // Oldest first. Refunds and cancellations of something never seen aren't worth announcing.
    fun newSupport(
        saved: List<CoffeeEventDto>,
        latest: List<CoffeeEventDto>,
    ): List<CoffeeEventDto> {
        val known = saved.mapTo(HashSet()) { it.id }
        return latest
            .filter { it.id !in known && (it.status == "succeeded" || it.isActiveSubscription) }
            .sortedBy { it.at }
    }

    private const val DEFAULT_CURRENCY = "USD"
}
