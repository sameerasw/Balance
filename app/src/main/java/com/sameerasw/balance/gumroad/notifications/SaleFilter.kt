package com.sameerasw.balance.gumroad.notifications

import com.sameerasw.balance.gumroad.data.api.SaleDto
import com.sameerasw.balance.gumroad.data.parseDateTime

object SaleFilter {
    private const val PING_GRACE_MS = 10 * 60 * 1000L

    fun hasMissedPing(
        newSales: List<SaleDto>,
        now: Long,
    ): Boolean = newSales.any { sale -> sale.createdMillis?.let { now - it > PING_GRACE_MS } == true }

    fun newSales(
        sales: List<SaleDto>,
        since: Long,
        seenIds: Set<String>,
    ): List<SaleDto> =
        sales
            .filter { it.id !in seenIds && (it.createdMillis ?: 0L) >= since }
            .sortedBy { it.createdMillis }

    fun shouldNotify(
        sale: SaleDto,
        minCents: Long,
        includesRecurring: Boolean,
    ): Boolean {
        // Zero-priced copies of a sale that is already listed on its own
        if (sale.isGiftReceiverPurchase == true || sale.isBundleProductPurchase == true) return false
        if (sale.refunded == true) return false
        if (sale.isRecurring && !includesRecurring) return false
        return (sale.price ?: 0L) >= minCents
    }
}

val SaleDto.isRecurring: Boolean
    get() = recurringCharge == true

val SaleDto.createdMillis: Long?
    get() = createdAt?.let(::parseDateTime)?.toInstant()?.toEpochMilli()
