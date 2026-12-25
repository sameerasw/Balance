package com.sameerasw.balance.gumroad.data

import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import kotlin.math.abs

object PayoutMatcher {
    private const val DAY_MS = 24 * 60 * 60 * 1000L
    private const val EARLY_MS = DAY_MS
    private const val ARRIVAL_WINDOW_MS = 14 * DAY_MS
    private const val MANUAL_WINDOW_MS = 30 * DAY_MS

    // Banks can take a fee out of an incoming payout.
    private const val CLOSE_AMOUNT_FRACTION = 0.1
    private const val MAX_CANDIDATES = 5

    fun autoLinks(
        payouts: List<GumroadPayout>,
        transactions: List<Transaction>,
        dismissed: Set<String>,
    ): Map<String, Long> {
        val linked = linkedKeys(transactions)
        val deposits = openDeposits(transactions)
        val matches =
            payouts
                .filter { it.isCompleted && it.isInHomeCurrency && it.key !in linked && it.key !in dismissed }
                .associate { payout ->
                    payout.key to
                        deposits.filter { it.amountCents == payout.amountCents && it.arrivedWithin(payout, ARRIVAL_WINDOW_MS) }
                }
        val claims = matches.values.flatten().groupingBy { it.id }.eachCount()
        return matches
            .mapNotNull { (key, fits) ->
                fits.singleOrNull()?.takeIf { claims[it.id] == 1 }?.let { key to it.id }
            }.toMap()
    }

    // The user's own type for that source, or else whichever one its newest linked deposit has.
    fun categoryFor(
        categories: List<Category>,
        transactions: List<Transaction>,
        source: PayoutSource = PayoutSource.GUMROAD,
    ): Category? {
        val depositTypes = categories.filter { it.type == TransactionType.DEPOSIT }
        return depositTypes.firstOrNull { type -> source.categoryNames.any { type.name.trim().equals(it, ignoreCase = true) } }
            ?: depositTypes.firstOrNull { type -> source.categoryNames.any { type.name.contains(it, ignoreCase = true) } }
            ?: transactions
                .filter { it.payoutKey != null && PayoutSource.of(it.payoutKey) == source && it.categoryId != null }
                .maxByOrNull { it.timestamp }
                ?.let { linked -> depositTypes.firstOrNull { it.id == linked.categoryId } }
    }

    fun candidates(
        payout: GumroadPayout,
        transactions: List<Transaction>,
    ): List<Transaction> {
        val nearby = openDeposits(transactions).filter { it.arrivedWithin(payout, MANUAL_WINDOW_MS) }
        val sorted =
            if (payout.isInHomeCurrency) {
                nearby
                    .filter { abs(it.amountCents - payout.amountCents) <= payout.amountCents * CLOSE_AMOUNT_FRACTION }
                    .sortedBy { abs(it.amountCents - payout.amountCents) }
            } else {
                nearby.sortedBy { abs(it.timestamp - payout.createdAt) }
            }
        return sorted.take(MAX_CANDIDATES)
    }

    fun forTimeline(
        payouts: List<GumroadPayout>,
        transactions: List<Transaction>,
        dismissed: Set<String>,
        now: Long,
    ): List<GumroadPayout> {
        val linked = linkedKeys(transactions)
        return payouts.filter { payout ->
            payout.key !in linked &&
                payout.key !in dismissed &&
                (payout.isUpcoming || payout.isAwaitingArrival(now))
        }
    }

    private fun GumroadPayout.isAwaitingArrival(now: Long): Boolean =
        when {
            // Gumroad reports when these complete; GitHub never does
            isInFlight && source == PayoutSource.GUMROAD -> true
            // Older unlinked payouts may predate the log
            isInFlight || isCompleted -> now - createdAt <= ARRIVAL_WINDOW_MS
            else -> false
        }

    fun depositForSms(
        amountCents: Long,
        postedAt: Long,
        transactions: List<Transaction>,
    ): Transaction? =
        transactions
            .filter {
                it.type == TransactionType.DEPOSIT &&
                    it.payoutKey != null &&
                    it.source == null &&
                    it.amountCents == amountCents &&
                    postedAt in (it.timestamp - EARLY_MS)..(it.timestamp + ARRIVAL_WINDOW_MS)
            }.maxByOrNull { it.timestamp }

    private fun linkedKeys(transactions: List<Transaction>): Set<String> = transactions.mapNotNullTo(HashSet()) { it.payoutKey }

    private fun openDeposits(transactions: List<Transaction>): List<Transaction> =
        transactions.filter { it.type == TransactionType.DEPOSIT && it.payoutKey == null }

    private fun Transaction.arrivedWithin(
        payout: GumroadPayout,
        windowMs: Long,
    ): Boolean = timestamp in (payout.createdAt - EARLY_MS)..(payout.createdAt + windowMs)
}
