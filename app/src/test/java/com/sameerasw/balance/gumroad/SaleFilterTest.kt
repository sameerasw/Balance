package com.sameerasw.balance.gumroad

import com.google.gson.Gson
import com.sameerasw.balance.gumroad.data.api.SaleDto
import com.sameerasw.balance.gumroad.notifications.SaleFilter
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SaleFilterTest {
    private val since = Instant.parse("2026-12-25T10:00:00Z").toEpochMilli()

    private fun sale(
        id: String = "a",
        createdAt: String = "2026-12-25T10:05:00Z",
        price: Long = 1_000,
        extra: String = "",
    ) = Gson().fromJson("""{"id":"$id","created_at":"$createdAt","price":$price$extra}""", SaleDto::class.java)

    @Test
    fun returnsUnseenSalesOldestFirst() {
        val sales =
            listOf(
                sale("newest", "2026-12-25T10:09:00Z"),
                sale("seen", "2026-12-25T10:07:00Z"),
                sale("oldest", "2026-12-25T10:01:00Z"),
                sale("before", "2026-12-25T09:59:00Z"),
            )
        assertEquals(listOf("oldest", "newest"), SaleFilter.newSales(sales, since, setOf("seen")).map { it.id })
    }

    @Test
    fun respectsTheMinimum() {
        assertTrue(SaleFilter.shouldNotify(sale(price = 500), minCents = 500, includesRecurring = false))
        assertFalse(SaleFilter.shouldNotify(sale(price = 499), minCents = 500, includesRecurring = false))
        assertTrue(SaleFilter.shouldNotify(sale(price = 0), minCents = 0, includesRecurring = false))
    }

    @Test
    fun recurringChargesNeedTheirOwnSetting() {
        val renewal = sale(extra = ""","recurring_charge":true""")
        assertFalse(SaleFilter.shouldNotify(renewal, minCents = 0, includesRecurring = false))
        assertTrue(SaleFilter.shouldNotify(renewal, minCents = 0, includesRecurring = true))
        val firstPayment = sale(extra = ""","recurring_charge":false""")
        assertTrue(SaleFilter.shouldNotify(firstPayment, minCents = 0, includesRecurring = false))
    }

    @Test
    fun oldNewSalesMeanAPingWasMissed() {
        val now = Instant.parse("2026-12-25T10:20:00Z").toEpochMilli()
        assertTrue(SaleFilter.hasMissedPing(listOf(sale(createdAt = "2026-12-25T10:05:00Z")), now))
        assertFalse(SaleFilter.hasMissedPing(listOf(sale(createdAt = "2026-12-25T10:15:00Z")), now))
        assertFalse(SaleFilter.hasMissedPing(emptyList(), now))
    }

    @Test
    fun skipsRefundsAndDuplicateRows() {
        listOf("refunded", "is_gift_receiver_purchase", "is_bundle_product_purchase").forEach { flag ->
            assertFalse(SaleFilter.shouldNotify(sale(extra = ""","$flag":true"""), minCents = 0, includesRecurring = true))
        }
    }
}
