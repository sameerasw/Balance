package com.sameerasw.balance.coffee.data

import com.google.gson.Gson
import com.google.gson.JsonElement
import com.sameerasw.balance.coffee.data.api.CoffeeEventDto
import com.sameerasw.balance.coffee.data.api.PastExtraDto
import com.sameerasw.balance.coffee.data.api.PastSubscriptionDto
import com.sameerasw.balance.coffee.data.api.PastSupportDto
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDateTime
import java.time.ZoneOffset
import kotlin.math.abs

object CoffeeHistory {
    // Past dates come without a time zone, so the same payment can look up to this far apart.
    private const val SAME_PAYMENT_SECONDS = 14 * 60 * 60L

    // The token can pick up line breaks or a "Bearer" when copied, which a request header can't contain.
    fun cleanToken(input: String): String = input.filterNot { it.isWhitespace() || it == '"' }.removePrefix("Bearer")

    class Page(
        val rows: List<JsonElement>,
        val lastPage: Int,
    )

    // The rows are usually a list, but can come as an object with numbered keys, or be missing when there are none.
    fun page(json: JsonElement): Page {
        val root = if (json.isJsonObject) json.asJsonObject else return Page(emptyList(), lastPage = 1)
        val data = root.get("data")
        val rows =
            when {
                data == null -> emptyList()
                data.isJsonArray -> data.asJsonArray.toList()
                data.isJsonObject -> data.asJsonObject.entrySet().map { it.value }
                else -> emptyList()
            }
        return Page(rows, lastPage = root.get("last_page")?.takeIf { it.isJsonPrimitive }?.asString?.toIntOrNull() ?: 1)
    }

    // Skips rows that can't be read, unless that's all of them.
    fun <T> events(
        rows: List<JsonElement>,
        type: Class<T>,
        gson: Gson,
        toEvent: (T) -> CoffeeEventDto?,
    ): List<CoffeeEventDto> {
        val parsed = rows.map { row -> runCatching { gson.fromJson(row, type) } }
        parsed.firstOrNull()?.exceptionOrNull()?.let { if (parsed.all { row -> row.isFailure }) throw it }
        return parsed.mapNotNull { it.getOrNull() }.mapNotNull(toEvent)
    }

    fun toEvent(support: PastSupportDto): CoffeeEventDto? =
        event(
            id = "past_support:${support.id}",
            kind = "donation",
            status = if (isTrue(support.isRefunded)) "refunded" else "succeeded",
            amountCents = cents(support.coffeePrice, support.coffees),
            currency = support.currency,
            date = support.createdOn,
            coffees = support.coffees,
            name = support.supporterName?.takeIf { it.isNotBlank() } ?: support.payerName,
            note = support.note,
            txn = support.transactionId,
        )

    fun toEvent(
        subscription: PastSubscriptionDto,
        isActive: Boolean,
    ): CoffeeEventDto? {
        // Leaves out free ones, like lifetime giveaways
        if (subscription.durationType !in PAID_INTERVALS) return null
        return event(
            id = "past_member:${subscription.id}",
            kind = "membership",
            status = if (isActive) "active" else "canceled",
            amountCents = cents(subscription.coffeePrice, subscription.coffees),
            currency = subscription.currency,
            date = subscription.createdOn,
            interval = subscription.durationType,
            name = subscription.payerName,
            note = subscription.note,
            txn = subscription.transactionId,
        )
    }

    fun toEvent(purchase: PastExtraDto): CoffeeEventDto? =
        event(
            id = "past_extra:${purchase.id}",
            kind = "extra_purchase",
            status = if (isTrue(purchase.isRevoked)) "refunded" else "succeeded",
            amountCents = cents(purchase.amount, 1),
            currency = purchase.currency,
            date = purchase.purchasedOn,
            name = purchase.payerName,
            title = purchase.extra?.title,
        )

    // Newest first. Where both have the same support, the webhook's entry wins, since it keeps being updated.
    fun merge(
        events: List<CoffeeEventDto>,
        past: List<CoffeeEventDto>,
    ): List<CoffeeEventDto> {
        if (past.isEmpty()) return events
        val transactions = events.mapNotNullTo(HashSet()) { it.txn }
        val onlyPast = past.filter { old -> old.txn !in transactions && events.none { it.looksLike(old) } }
        return (events + onlyPast).sortedByDescending { it.at }
    }

    private fun CoffeeEventDto.looksLike(other: CoffeeEventDto): Boolean =
        isSubscription == other.isSubscription &&
            amountCents == other.amountCents &&
            currency == other.currency &&
            name?.trim().equals(other.name?.trim(), ignoreCase = true) &&
            abs((at ?: 0L) - (other.at ?: 0L)) <= SAME_PAYMENT_SECONDS

    private fun event(
        id: String,
        kind: String,
        status: String,
        amountCents: Long?,
        currency: String?,
        date: String?,
        interval: String? = null,
        coffees: Int? = null,
        name: String? = null,
        title: String? = null,
        note: String? = null,
        txn: String? = null,
    ): CoffeeEventDto? {
        if (amountCents == null) return null
        val at = date?.let(::epochSecond) ?: return null
        return CoffeeEventDto(
            id = id,
            kind = kind,
            status = status,
            amountCents = amountCents,
            currency = currency?.uppercase(),
            at = at,
            interval = interval,
            coffees = coffees,
            name = name?.takeIf { it.isNotBlank() },
            title = title?.takeIf { it.isNotBlank() },
            note = note?.takeIf { it.isNotBlank() },
            txn = txn?.takeIf { it.isNotBlank() },
        )
    }

    private fun cents(
        price: String?,
        count: Int?,
    ): Long? =
        price
            ?.toBigDecimalOrNull()
            ?.multiply(BigDecimal.valueOf((count ?: 1).toLong()))
            ?.movePointRight(2)
            ?.setScale(0, RoundingMode.HALF_UP)
            ?.toLong()

    private fun epochSecond(date: String): Long? =
        runCatching { LocalDateTime.parse(date.trim().replace(' ', 'T').removeSuffix("Z")).toEpochSecond(ZoneOffset.UTC) }.getOrNull()

    private fun isTrue(value: Any?): Boolean =
        when (value) {
            is Boolean -> value
            is Number -> value.toInt() != 0
            is String -> value == "1" || value.equals("true", ignoreCase = true)
            else -> false
        }

    private val PAID_INTERVALS = setOf("month", "year")
}
