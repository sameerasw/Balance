package com.sameerasw.balance.sponsors

import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.data.PayoutMatcher
import com.sameerasw.balance.gumroad.data.PayoutSource
import com.sameerasw.balance.sponsors.data.SponsorPayouts
import com.sameerasw.balance.sponsors.data.api.SavedSponsorPayout
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SponsorPayoutsTest {
    private val january = LocalDate.of(2027, 1, 22)
    private val february = LocalDate.of(2027, 2, 22)

    private fun saved(
        date: LocalDate,
        cents: Long,
    ) = SavedSponsorPayout(date.toString(), cents)

    @Test
    fun replacesTheEstimateUntilItsDate() {
        val result = SponsorPayouts.update(listOf(saved(january, 1_000)), january, 2_500, today = january.minusDays(5))
        assertEquals(listOf(saved(january, 2_500)), result)
    }

    @Test
    fun dropsAnEstimateThatMoved() {
        val result = SponsorPayouts.update(listOf(saved(january, 1_000)), january.plusDays(1), 1_000, today = january.minusDays(5))
        assertEquals(listOf(saved(january.plusDays(1), 1_000)), result)
    }

    @Test
    fun remembersAPayoutOnceTheNextOneIsAnnounced() {
        val result = SponsorPayouts.update(listOf(saved(january, 2_500)), february, 0, today = january)
        assertEquals(listOf(saved(january, 2_500)), result)
        val later = SponsorPayouts.update(result, february, 500, today = january.plusDays(3))
        assertEquals(listOf(saved(february, 500), saved(january, 2_500)), later)
    }

    @Test
    fun isUpcomingThroughItsDate() {
        val list = listOf(saved(january, 2_500))
        assertTrue(SponsorPayouts.toPayouts(list, january, ZoneOffset.UTC).single().isUpcoming)
        val sent = SponsorPayouts.toPayouts(list, january.plusDays(1), ZoneOffset.UTC).single()
        assertFalse(sent.isUpcoming)
        assertTrue(sent.isInFlight)
        assertEquals(PayoutSource.GITHUB, sent.source)
    }

    @Test
    fun countsAsPaidOnceLinkedOrLongPast() {
        val list = listOf(saved(january, 2_500))
        val sent = SponsorPayouts.toPayouts(list, january.plusDays(1), ZoneOffset.UTC)
        assertTrue(SponsorPayouts.markLinked(sent, setOf("github_2027-01-22")).single().isCompleted)
        assertFalse(SponsorPayouts.markLinked(sent, emptySet()).single().isCompleted)
        assertTrue(SponsorPayouts.toPayouts(list, january.plusDays(15), ZoneOffset.UTC).single().isCompleted)
    }

    @Test
    fun leavesTheTimelineTwoWeeksAfterItWasSent() {
        fun shownAfter(days: Long): Boolean {
            val today = january.plusDays(days)
            val now = today.atTime(LocalTime.NOON).toInstant(ZoneOffset.UTC).toEpochMilli()
            val payouts = SponsorPayouts.toPayouts(listOf(saved(january, 2_500)), today, ZoneOffset.UTC)
            return PayoutMatcher.forTimeline(payouts, emptyList(), emptySet(), now).isNotEmpty()
        }
        assertTrue(shownAfter(3))
        assertFalse(shownAfter(20))
    }

    @Test
    fun keepsTheTwoSourcesTypesApart() {
        val gumroad = Category(id = 1, name = "Store", type = TransactionType.DEPOSIT)
        val github = Category(id = 2, name = "Sponsors", type = TransactionType.DEPOSIT)
        val linked =
            listOf(
                Transaction(1, TransactionType.DEPOSIT, 100, "", 1_000, categoryId = 1, payoutKey = "abc"),
                Transaction(2, TransactionType.DEPOSIT, 100, "", 2_000, categoryId = 2, payoutKey = "github_2027-01-22"),
            )
        assertEquals(gumroad, PayoutMatcher.categoryFor(listOf(gumroad, github), linked, PayoutSource.GUMROAD))
        assertEquals(github, PayoutMatcher.categoryFor(listOf(gumroad, github), linked, PayoutSource.GITHUB))
    }
}
