package com.sameerasw.balance.widget

import android.content.Context
import com.sameerasw.balance.coffee.data.CoffeeEvents
import com.sameerasw.balance.coffee.data.CoffeeRepository
import com.sameerasw.balance.coffee.data.CoffeeTotals
import com.sameerasw.balance.coffee.data.api.CoffeeEventDto
import com.sameerasw.balance.coffee.data.isActiveSubscription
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
import com.sameerasw.balance.gumroad.data.PayoutSource
import com.sameerasw.balance.sponsors.data.SponsorsRepository
import com.sameerasw.balance.sponsors.data.api.SavedSponsors
import com.sameerasw.balance.sponsors.data.api.SponsorActivityDto
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.onStart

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
    // Null until connected
    val sponsors: Sponsors? = null,
    val coffee: Coffee? = null,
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
        // Null when nothing is waiting to be paid out
        val available: Money?,
        val receivedThisMonth: Money,
    )

    data class Sponsors(
        val nextPayout: GumroadPayout?,
        val monthlyIncome: Money,
        val sponsorCount: Int,
        val recent: List<SponsorActivityDto>,
    )

    data class Coffee(
        val totals: CoffeeTotals,
        val recent: List<CoffeeEventDto>,
    )

    data class Money(
        val cents: Long,
        val currency: String,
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
        private const val SPONSORS_CURRENCY = "USD"

        fun observe(context: Context): Flow<WidgetSummary> {
            val gumroad = GumroadRepository.getInstance(context)
            val sponsors = SponsorsRepository.getInstance(context)
            val coffee = CoffeeRepository.getInstance(context)
            val transactions = TransactionRepository(context).observeTransactions()
            val payouts =
                combine(gumroad.observePayouts(), sponsors.payouts, gumroad.observeDismissed()) { fromGumroad, fromSponsors, dismissed ->
                    Triple(fromGumroad, fromSponsors, dismissed)
                }
            val balance =
                combine(
                    transactions,
                    CategoryRepository(context).observeCategories(),
                    RecurringTransactionRepository(context).observeRules(),
                    payouts,
                ) { latest, categories, rules, (gumroadPayouts, sponsorPayouts, dismissed) ->
                    from(latest, categories, rules, gumroadPayouts, dismissed, System.currentTimeMillis(), sponsorPayouts = sponsorPayouts)
                }
            return combine(
                balance,
                sponsors.saved,
                sponsors.payouts,
                coffee.events.onStart { coffee.loadSaved() },
                coffee.observeConnected(),
            ) { summary, savedSponsors, sponsorPayouts, coffeeEvents, isCoffeeConnected ->
                summary.copy(
                    sponsors = savedSponsors?.let { sponsorsOf(it, sponsorPayouts) },
                    coffee = if (isCoffeeConnected) coffeeOf(coffeeEvents.orEmpty(), YearMonth.now()) else null,
                )
            }
        }

        fun sponsorsOf(
            saved: SavedSponsors,
            payouts: List<GumroadPayout>,
        ): Sponsors =
            Sponsors(
                nextPayout = payouts.firstOrNull { it.isUpcoming },
                monthlyIncome = Money(saved.monthlyIncomeCents, SPONSORS_CURRENCY),
                sponsorCount = saved.sponsorCount,
                recent = saved.recent.take(MAX_ENTRIES),
            )

        fun coffeeOf(
            events: List<CoffeeEventDto>,
            month: YearMonth,
        ): Coffee =
            Coffee(
                totals = CoffeeEvents.totals(events, month),
                recent = events.filter { it.status == "succeeded" || it.isActiveSubscription }.take(MAX_ENTRIES),
            )

        fun from(
            transactions: List<Transaction>,
            categories: List<Category>,
            rules: List<RecurringTransaction>,
            payouts: List<GumroadPayout>,
            dismissed: Set<String>,
            now: Long,
            zone: ZoneId = ZoneId.systemDefault(),
            sponsorPayouts: List<GumroadPayout> = emptyList(),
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

            val openPayouts = PayoutMatcher.forTimeline(payouts + sponsorPayouts, transactions, dismissed, now).filterNot { it.isCompleted }.sortedBy { it.createdAt }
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
                gumroad = gumroadOf(openPayouts.filter { it.source == PayoutSource.GUMROAD }, payouts, month, ::monthOf),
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
            val upcoming = openPayouts.filter { it.isUpcoming }
            val completed = payouts.filter { it.isCompleted }.sortedByDescending { it.createdAt }
            val currency = (completed.firstOrNull() ?: openPayouts.firstOrNull() ?: return null).currency
            val monthPayouts = completed.filter { it.currency == currency && monthOf(it.createdAt) == month }
            return Gumroad(
                available = upcoming.firstOrNull()?.let { first -> Money(upcoming.sumOf { it.amountCents }, first.currency) },
                receivedThisMonth = Money(monthPayouts.sumOf { it.amountCents }, currency),
            )
        }
    }
}
