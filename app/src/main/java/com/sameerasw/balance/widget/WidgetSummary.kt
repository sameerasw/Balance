package com.sameerasw.balance.widget

import android.content.Context
import com.sameerasw.balance.data.repository.CategoryRepository
import com.sameerasw.balance.data.repository.RecurringTransactionRepository
import com.sameerasw.balance.data.repository.TransactionRepository
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.RecurringTransaction
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.data.GumroadRepository
import com.sameerasw.balance.gumroad.data.PayoutMatcher
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

data class WidgetSummary(
    val balanceCents: Long,
    val inCents: Long,
    val outCents: Long,
    // Still to arrive, soonest first
    val openPayouts: List<GumroadPayout>,
    val gumroad: Gumroad?,
    val upcoming: List<Entry>,
    val spending: List<Spending>,
    val recent: List<Entry>,
) {
    // A blank title falls back to a label in the widget
    data class Entry(
        val title: String,
        val amountCents: Long,
        val isDeposit: Boolean,
        val timestamp: Long,
        val category: Category? = null,
        val payout: GumroadPayout? = null,
    )

    data class Gumroad(
        val payouts: List<GumroadPayout>,
        val currency: String,
        val yearCents: Long,
        // Oldest first, ending with the current month
        val monthCents: List<Long>,
    )

    data class Spending(
        val title: String,
        val cents: Long,
        val fraction: Float,
        val category: Category?,
    )

    companion object {
        private const val DAY_MS = 24 * 60 * 60 * 1000L
        private const val UPCOMING_WINDOW_MS = 30 * DAY_MS
        private const val MAX_ENTRIES = 10
        private const val CHART_MONTHS = 6

        fun observe(context: Context): Flow<WidgetSummary> {
            val gumroad = GumroadRepository.getInstance(context)
            return combine(
                TransactionRepository(context).observeTransactions(),
                CategoryRepository(context).observeCategories(),
                RecurringTransactionRepository(context).observeRules(),
                gumroad.observePayouts(),
                gumroad.observeDismissed(),
            ) { transactions, categories, rules, payouts, dismissed ->
                from(transactions, categories, rules, payouts, dismissed, System.currentTimeMillis())
            }
        }

        fun from(
            transactions: List<Transaction>,
            categories: List<Category>,
            rules: List<RecurringTransaction>,
            payouts: List<GumroadPayout>,
            dismissed: Set<String>,
            now: Long,
            zone: ZoneId = ZoneId.systemDefault(),
        ): WidgetSummary {
            val categoriesById = categories.associateBy { it.id }

            fun titleOf(
                categoryId: Long?,
                note: String,
            ): String {
                val category = categoryId?.let { categoriesById[it] }
                return if (category != null && !category.isCustom) category.name else note.trim()
            }

            fun monthOf(timestamp: Long) = YearMonth.from(Instant.ofEpochMilli(timestamp).atZone(zone))

            val month = monthOf(now)
            val (deposits, withdrawals) =
                transactions.filter { monthOf(it.timestamp) == month }.partition { it.type == TransactionType.DEPOSIT }
            val outCents = withdrawals.sumOf { it.amountCents }

            val openPayouts = PayoutMatcher.forTimeline(payouts, transactions, dismissed, now).filterNot { it.isCompleted }.sortedBy { it.createdAt }
            val payoutEntries =
                openPayouts.map { Entry(title = "", amountCents = it.amountCents, isDeposit = true, timestamp = it.createdAt, payout = it) }
            val ruleEntries =
                rules
                    .filter { !it.isStopped && it.nextDueAt <= now + UPCOMING_WINDOW_MS }
                    .map {
                        Entry(
                            title = titleOf(it.categoryId, it.note),
                            amountCents = it.amountCents,
                            isDeposit = it.type == TransactionType.DEPOSIT,
                            timestamp = it.nextDueAt,
                            category = categoriesById[it.categoryId],
                        )
                    }

            return WidgetSummary(
                balanceCents = transactions.sumOf { it.signedAmountCents },
                inCents = deposits.sumOf { it.amountCents },
                outCents = outCents,
                openPayouts = openPayouts,
                gumroad = gumroadOf(openPayouts, payouts, month, ::monthOf),
                upcoming = (payoutEntries + ruleEntries).sortedBy { it.timestamp }.take(MAX_ENTRIES),
                spending =
                    withdrawals
                        .groupBy { transaction -> categoriesById[transaction.categoryId]?.takeUnless { it.isCustom } }
                        .map { (category, group) ->
                            val cents = group.sumOf { it.amountCents }
                            Spending(category?.name.orEmpty(), cents, cents.toFloat() / outCents, category)
                        }.sortedByDescending { it.cents }
                        .take(MAX_ENTRIES),
                recent =
                    transactions
                        .filter { it.timestamp <= now }
                        .sortedByDescending { it.timestamp }
                        .take(MAX_ENTRIES)
                        .map {
                            Entry(
                                title = titleOf(it.categoryId, it.note),
                                amountCents = it.amountCents,
                                isDeposit = it.type == TransactionType.DEPOSIT,
                                timestamp = it.timestamp,
                                category = categoriesById[it.categoryId],
                            )
                        },
            )
        }

        private fun gumroadOf(
            openPayouts: List<GumroadPayout>,
            payouts: List<GumroadPayout>,
            month: YearMonth,
            monthOf: (Long) -> YearMonth,
        ): Gumroad? {
            val completed = payouts.filter { it.isCompleted }.sortedByDescending { it.createdAt }
            val shown = (openPayouts + completed).take(MAX_ENTRIES)
            if (shown.isEmpty()) return null
            val currency = (completed.firstOrNull() ?: shown.first()).currency
            val byMonth =
                completed.filter { it.currency == currency }.groupBy { monthOf(it.createdAt) }.mapValues { (_, group) -> group.sumOf { it.amountCents } }
            return Gumroad(
                payouts = shown,
                currency = currency,
                yearCents = byMonth.filterKeys { it.year == month.year }.values.sum(),
                monthCents = (CHART_MONTHS - 1 downTo 0).map { byMonth[month.minusMonths(it.toLong())] ?: 0L },
            )
        }
    }
}
