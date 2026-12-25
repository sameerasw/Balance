package com.sameerasw.balance.coffee

import com.google.gson.Gson
import com.sameerasw.balance.coffee.data.CoffeeEvents
import com.sameerasw.balance.coffee.data.api.CoffeeEventDto
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoffeeEventsTest {
    private fun event(
        id: String,
        cents: Long,
        status: String = "succeeded",
        kind: String = "donation",
        at: String = "2026-12-20T10:00:00Z",
        currency: String = "USD",
        interval: String = "month",
    ): CoffeeEventDto =
        Gson().fromJson(
            """{"id":"$id","kind":"$kind","status":"$status","amountCents":$cents,"currency":"$currency",
                "interval":"$interval","at":${Instant.parse(at).epochSecond}}""",
            CoffeeEventDto::class.java,
        )

    private fun totals(vararg events: CoffeeEventDto) = CoffeeEvents.totals(events.toList(), YearMonth.of(2026, 12), ZoneOffset.UTC)

    @Test
    fun countsOnlyThisMonthsKeptPayments() {
        val result =
            totals(
                event("a", 1_500),
                event("refunded", 500, status = "refunded"),
                event("november", 700, at = "2026-11-30T23:00:00Z"),
                event("euros", 900, currency = "EUR"),
            )
        assertEquals("USD", result.currency)
        assertEquals(1_500, result.monthCents)
    }

    @Test
    fun spreadsYearlyMembershipsOverTheYear() {
        val result =
            totals(
                event("a", 500, status = "active", kind = "membership"),
                event("b", 1_200, status = "active", kind = "recurring_donation", interval = "year"),
                event("gone", 500, status = "canceled", kind = "membership"),
            )
        assertEquals(600, result.recurringCents)
        assertEquals(2, result.activeMembers)
        assertEquals(0, result.monthCents)
    }

    @Test
    fun announcesOnlyWhatWasNotSavedBefore() {
        val saved = listOf(event("old", 500))
        val latest =
            listOf(
                event("newest", 300, at = "2026-12-22T10:00:00Z"),
                event("new", 300, at = "2026-12-21T10:00:00Z"),
                event("late_refund", 300, status = "refunded"),
                event("old", 500, status = "refunded"),
            )
        assertEquals(listOf("new", "newest"), CoffeeEvents.newSupport(saved, latest).map { it.id })
        assertTrue(CoffeeEvents.newSupport(latest, latest).isEmpty())
    }
}
