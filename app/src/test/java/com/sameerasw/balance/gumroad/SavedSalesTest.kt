package com.sameerasw.balance.gumroad

import com.google.gson.Gson
import com.sameerasw.balance.gumroad.data.SavedSales
import com.sameerasw.balance.gumroad.data.api.SaleDto
import com.sameerasw.balance.gumroad.data.api.SalesResponse
import org.junit.Assert.assertEquals
import org.junit.Test

class SavedSalesTest {
    private fun sale(
        day: Int,
        refunded: Boolean = false,
    ) = Gson().fromJson(
        """{"id":"$day","created_at":"2026-12-${day.toString().padStart(2, '0')}T10:00:00Z","refunded":$refunded}""",
        SaleDto::class.java,
    )

    private fun sales(vararg days: Int) = days.map { sale(it) }

    private val SalesResponse.ids get() = sales.orEmpty().map { it.id }

    private val saved = SalesResponse(sales(5, 4, 3), nextPageKey = "older")

    @Test
    fun putsNewSalesOnTopAndKeepsTheRest() {
        val result = SavedSales.refresh(saved, sales(7, 6, 5), nextPageKey = "next")
        assertEquals(listOf("7", "6", "5", "4", "3"), result.ids)
        assertEquals("older", result.nextPageKey)
    }

    @Test
    fun startsOverWhenSalesCouldBeMissingInBetween() {
        val result = SavedSales.refresh(saved, sales(9, 8), nextPageKey = "next")
        assertEquals(listOf("9", "8"), result.ids)
        assertEquals("next", result.nextPageKey)
    }

    @Test
    fun aCompleteListReplacesTheSavedOne() {
        val result = SavedSales.refresh(saved, sales(5, 4), nextPageKey = null)
        assertEquals(listOf("5", "4"), result.ids)
        assertEquals(null, result.nextPageKey)
    }

    @Test
    fun updatesRefundsAndDropsRemovedSales() {
        val result = SavedSales.prepend(saved, listOf(sale(5, refunded = true), sale(3)))
        assertEquals(listOf("5", "3"), result.ids)
        assertEquals(true, result.sales.orEmpty().first().refunded)
    }

    @Test
    fun appendsOlderPages() {
        val result = SavedSales.append(saved, SalesResponse(sales(3, 2), nextPageKey = null))
        assertEquals(listOf("5", "4", "3", "2"), result.ids)
        assertEquals(null, result.nextPageKey)
    }
}
