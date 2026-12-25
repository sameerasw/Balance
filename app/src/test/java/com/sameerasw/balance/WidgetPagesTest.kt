package com.sameerasw.balance

import com.sameerasw.balance.widget.SummaryPage
import com.sameerasw.balance.widget.WidgetPages
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetPagesTest {
    @Test
    fun keepsTheSavedOrder() {
        val pages =
            WidgetPages(
                visible = SummaryPage.entries.reversed().filter { it != SummaryPage.RECENT },
                hidden = listOf(SummaryPage.RECENT),
            )
        assertEquals(pages, WidgetPages.parse(pages.serialize()))
        assertEquals(WidgetPages.DEFAULT, WidgetPages.parse(null))
    }

    @Test
    fun addsNewPagesAtTheEndAndIgnoresUnknownOnes() {
        val pages = WidgetPages.parse("MONTH,GONE,OVERVIEW,MONTH|GUMROAD")
        assertEquals(listOf(SummaryPage.MONTH, SummaryPage.OVERVIEW), pages.visible.take(2))
        assertEquals(listOf(SummaryPage.GUMROAD), pages.hidden)
        assertEquals(SummaryPage.entries.toSet(), (pages.visible + pages.hidden).toSet())
        assertEquals(SummaryPage.entries.size, pages.visible.size + pages.hidden.size)
    }

    @Test
    fun everythingCanBeSavedAsHidden() {
        val pages = WidgetPages(visible = emptyList(), hidden = SummaryPage.entries)
        assertEquals(pages, WidgetPages.parse(pages.serialize()))
    }
}
