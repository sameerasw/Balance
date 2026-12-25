package com.sameerasw.balance.gumroad.data

import com.sameerasw.balance.gumroad.data.api.SaleDto
import com.sameerasw.balance.gumroad.data.api.SalesResponse
import com.sameerasw.balance.gumroad.notifications.createdMillis

// Saved sales are newest first with no gaps, and nextPageKey continues after the oldest one.
object SavedSales {
    fun overlaps(
        saved: SalesResponse?,
        fresh: List<SaleDto>,
    ): Boolean {
        val savedIds = saved?.sales.orEmpty().mapTo(HashSet()) { it.id }
        return fresh.any { it.id in savedIds }
    }

    // [fresh] are the newest sales. Without an overlap there may be sales missing in between, so they start over.
    fun refresh(
        saved: SalesResponse?,
        fresh: List<SaleDto>,
        nextPageKey: String?,
    ): SalesResponse =
        if (saved != null && nextPageKey != null && overlaps(saved, fresh)) {
            prepend(saved, fresh)
        } else {
            SalesResponse(fresh.distinctBy { it.id }, nextPageKey)
        }

    fun prepend(
        saved: SalesResponse,
        fresh: List<SaleDto>,
    ): SalesResponse {
        val oldestFresh = fresh.mapNotNull { it.createdMillis }.minOrNull() ?: return saved
        // Newer than that but not in the fresh list means Gumroad no longer has it
        val older = saved.sales.orEmpty().filter { (it.createdMillis ?: 0L) <= oldestFresh }
        return saved.copy(sales = (fresh + older).distinctBy { it.id })
    }

    fun append(
        saved: SalesResponse?,
        older: SalesResponse,
    ): SalesResponse = older.copy(sales = (saved?.sales.orEmpty() + older.sales.orEmpty()).distinctBy { it.id })
}
