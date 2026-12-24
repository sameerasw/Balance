package com.sameerasw.balance.gumroad

import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.data.PayoutMatcher
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PayoutMatcherTest {
    private val now = 1_800_000_000_000L

    private fun payout(
        key: String = "p1",
        amountCents: Long = 3_000_000,
        currency: String = "LKR",
        status: String = "completed",
        createdAt: Long = now,
        isUpcoming: Boolean = false,
    ) = GumroadPayout(key, amountCents, currency, status, createdAt, null, null, null, isUpcoming)

    private fun deposit(
        id: Long = 1,
        amountCents: Long = 3_000_000,
        timestamp: Long = now + DAY,
        type: TransactionType = TransactionType.DEPOSIT,
        payoutKey: String? = null,
        source: String? = null,
    ) = Transaction(id, type, amountCents, "", timestamp, source = source, payoutKey = payoutKey)

    @Test
    fun linksTheOnlyExactDeposit() {
        val transactions = listOf(deposit(id = 1), deposit(id = 2, amountCents = 2_999_999))
        assertEquals(mapOf("p1" to 1L), PayoutMatcher.autoLinks(listOf(payout()), transactions, emptySet()))
    }

    @Test
    fun leavesAmbiguousDepositsAlone() {
        val twoDeposits = listOf(deposit(id = 1), deposit(id = 2))
        assertTrue(PayoutMatcher.autoLinks(listOf(payout()), twoDeposits, emptySet()).isEmpty())
        val twoPayouts = listOf(payout("p1"), payout("p2", createdAt = now - DAY))
        assertTrue(PayoutMatcher.autoLinks(twoPayouts, listOf(deposit()), emptySet()).isEmpty())
    }

    @Test
    fun neverLinksAcrossCurrencies() {
        assertTrue(PayoutMatcher.autoLinks(listOf(payout(currency = "USD")), listOf(deposit()), emptySet()).isEmpty())
    }

    @Test
    fun skipsDismissedLinkedAndUnfinishedPayouts() {
        assertTrue(PayoutMatcher.autoLinks(listOf(payout()), listOf(deposit()), setOf("p1")).isEmpty())
        val alreadyLinked = listOf(deposit(id = 1, payoutKey = "p1"), deposit(id = 2))
        assertTrue(PayoutMatcher.autoLinks(listOf(payout()), alreadyLinked, emptySet()).isEmpty())
        assertTrue(PayoutMatcher.autoLinks(listOf(payout(status = "processing")), listOf(deposit()), emptySet()).isEmpty())
    }

    @Test
    fun ignoresWithdrawalsAndDepositsOutsideTheWindow() {
        val transactions =
            listOf(
                deposit(id = 1, type = TransactionType.WITHDRAWAL),
                deposit(id = 2, timestamp = now - 2 * DAY),
                deposit(id = 3, timestamp = now + 15 * DAY),
            )
        assertTrue(PayoutMatcher.autoLinks(listOf(payout()), transactions, emptySet()).isEmpty())
    }

    @Test
    fun offersCloseAmountsClosestFirst() {
        val transactions =
            listOf(
                deposit(id = 1, amountCents = 2_900_000),
                deposit(id = 2, amountCents = 2_990_000),
                deposit(id = 3, amountCents = 1_000_000),
                deposit(id = 4, amountCents = 2_995_000, payoutKey = "other"),
            )
        assertEquals(listOf(2L, 1L), PayoutMatcher.candidates(payout(), transactions).map { it.id })
    }

    @Test
    fun offersDepositsByDateForOtherCurrencies() {
        val transactions =
            listOf(deposit(id = 1, timestamp = now + 5 * DAY), deposit(id = 2, timestamp = now + DAY, amountCents = 77))
        assertEquals(listOf(2L, 1L), PayoutMatcher.candidates(payout(currency = "USD", amountCents = 10_000), transactions).map { it.id })
    }

    @Test
    fun timelineShowsWhatIsStillOpen() {
        val payouts =
            listOf(
                payout("upcoming", currency = "USD", status = "payable", createdAt = now + 40 * DAY, isUpcoming = true),
                payout("sent", status = "processing"),
                payout("arrived", createdAt = now - 3 * DAY),
                payout("old", createdAt = now - 30 * DAY),
                payout("linked"),
                payout("dismissed"),
                payout("failed", status = "failed"),
            )
        val shown = PayoutMatcher.forTimeline(payouts, listOf(deposit(payoutKey = "linked")), setOf("dismissed"), now)
        assertEquals(listOf("upcoming", "sent", "arrived"), shown.map { it.key })
    }

    @Test
    fun smsMergesIntoTheDepositAddedForItsPayout() {
        val added = deposit(id = 1, timestamp = now, payoutKey = "p1")
        assertEquals(1L, PayoutMatcher.depositForSms(3_000_000, now + 3 * DAY, listOf(added))?.id)
    }

    @Test
    fun smsDoesNotMergeIntoAnythingElse() {
        val transactions =
            listOf(
                deposit(id = 1, timestamp = now),
                deposit(id = 2, timestamp = now, payoutKey = "p1", source = Transaction.SOURCE_SMS),
                deposit(id = 3, timestamp = now, payoutKey = "p2", amountCents = 1),
                deposit(id = 4, timestamp = now - 20 * DAY, payoutKey = "p3"),
            )
        assertNull(PayoutMatcher.depositForSms(3_000_000, now + DAY, transactions))
    }

    @Test
    fun prefersTheTypeNamedGumroad() {
        val spending = Category(1, "Gumroad", TransactionType.WITHDRAWAL)
        val sales = Category(2, "Gumroad sales", TransactionType.DEPOSIT)
        val gumroad = Category(3, " gumroad ", TransactionType.DEPOSIT)
        val income = Category(4, "Income", TransactionType.DEPOSIT)
        val linked = listOf(deposit(payoutKey = "p1").copy(categoryId = 4))
        assertEquals(gumroad, PayoutMatcher.categoryFor(listOf(spending, sales, gumroad, income), linked))
        assertEquals(sales, PayoutMatcher.categoryFor(listOf(spending, sales, income), linked))
        assertEquals(income, PayoutMatcher.categoryFor(listOf(spending, income), linked))
        assertNull(PayoutMatcher.categoryFor(listOf(spending, income), emptyList()))
    }

    private companion object {
        const val DAY = 24 * 60 * 60 * 1000L
    }
}
