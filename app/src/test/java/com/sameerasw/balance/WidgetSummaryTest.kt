package com.sameerasw.balance

import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.RecurringTransaction
import com.sameerasw.balance.domain.model.RepeatFrequency
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.widget.WidgetSummary
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetSummaryTest {
    private val zone = ZoneId.systemDefault()
    private val now = at(12, 25)

    private fun at(
        month: Int,
        day: Int,
    ) = LocalDateTime.of(2026, month, day, 12, 0).atZone(zone).toInstant().toEpochMilli()

    private fun rule(
        id: Long,
        startAt: Long,
        isStopped: Boolean = false,
    ) = RecurringTransaction(id, TransactionType.WITHDRAWAL, 500, "rent", null, RepeatFrequency.MONTHLY, startAt, 0, isStopped)

    @Test
    fun summarisesTheMonthAndWhatIsComing() {
        val food = Category(1, "Food", TransactionType.WITHDRAWAL)
        val transactions =
            listOf(
                Transaction(1, TransactionType.DEPOSIT, 10_000, "", at(11, 1)),
                Transaction(2, TransactionType.DEPOSIT, 5_000, "pay", at(12, 1)),
                Transaction(3, TransactionType.WITHDRAWAL, 3_000, "", at(12, 2), categoryId = 1),
                Transaction(4, TransactionType.WITHDRAWAL, 1_000, "", at(12, 3)),
            )
        val payout = GumroadPayout("upcoming", 17_001, "USD", "payable", at(12, 29), null, null, null, isUpcoming = true)
        val rules = listOf(rule(1, at(12, 27)), rule(2, at(12, 26), isStopped = true), rule(3, at(12, 25) + 40 * DAY))
        val summary = WidgetSummary.from(transactions, listOf(food), rules, listOf(payout), emptySet(), now, zone)

        assertEquals(11_000, summary.balanceCents)
        assertEquals(5_000, summary.inCents)
        assertEquals(4_000, summary.outCents)
        assertEquals(listOf(payout), summary.openPayouts)
        assertEquals(listOf("rent", ""), summary.upcoming.map { it.title })
        assertEquals(listOf("Food" to 0.75f, "" to 0.25f), summary.spending.map { it.title to it.fraction })
        assertEquals(listOf("", "Food", "pay", ""), summary.recent.map { it.title })
    }

    @Test
    fun listsGitHubPayoutsWithoutCountingThemAsGumroads() {
        val gumroad = GumroadPayout("upcoming", 17_001, "USD", "payable", at(12, 29), null, null, null, isUpcoming = true)
        val github = GumroadPayout("github_2026-12-27", 5_000, "USD", "processing", at(12, 27), null, null, null, isUpcoming = true)
        val summary =
            WidgetSummary.from(emptyList(), emptyList(), emptyList(), listOf(gumroad), emptySet(), now, zone, sponsorPayouts = listOf(github))

        assertEquals(listOf(github, gumroad), summary.openPayouts)
        assertEquals(listOf(github, gumroad), summary.upcoming.map { it.payout })
        assertEquals(17_001L, summary.gumroad?.available?.cents)
    }

    @Test
    fun showsPayoutsOnTheirWayBeforeUpcomingOnes() {
        fun payout(
            key: String,
            status: String,
            createdAt: Long,
            currency: String = "LKR",
        ) = GumroadPayout(key, 1_000, currency, status, createdAt, null, null, null, isUpcoming = status == "payable")

        val payouts =
            listOf(
                payout("next", "payable", at(12, 29), currency = "USD"),
                payout("sent", "processing", at(12, 22)),
                payout("december", "completed", at(12, 8)),
                payout("november", "completed", at(11, 24)),
                payout("lastYear", "completed", LocalDateTime.of(2025, 12, 1, 12, 0).atZone(zone).toInstant().toEpochMilli()),
            )
        val linked = Transaction(1, TransactionType.DEPOSIT, 1_000, "", at(12, 9), payoutKey = "december")
        val summary = WidgetSummary.from(listOf(linked), emptyList(), emptyList(), payouts, emptySet(), now, zone)

        assertEquals(listOf("sent", "next"), summary.openPayouts.map { it.key })
        val gumroad = summary.gumroad!!
        assertEquals(WidgetSummary.Money(1_000, "USD"), gumroad.available)
        assertEquals(WidgetSummary.Money(1_000, "LKR"), gumroad.receivedThisMonth)
    }

    @Test
    fun handlesAnEmptyLog() {
        val summary = WidgetSummary.from(emptyList(), emptyList(), emptyList(), emptyList(), emptySet(), now, zone)
        assertEquals(0, summary.balanceCents)
        assertNull(summary.gumroad)
        assertTrue(summary.spending.isEmpty())
    }

    private companion object {
        const val DAY = 24 * 60 * 60 * 1000L
    }
}
