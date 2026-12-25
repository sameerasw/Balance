package com.sameerasw.balance.utils

import com.sameerasw.balance.gumroad.ui.GumroadFormat
import java.time.LocalDate
import java.time.format.FormatStyle
import java.util.Locale
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FormatUtilTest {
    private val original = Locale.getDefault()

    @After
    fun restoreLocale() = Locale.setDefault(original)

    @Test
    fun keypadInputUsesTheRegionsSeparators() {
        Locale.setDefault(Locale.forLanguageTag("en-LK-u-fw-mon"))
        assertEquals("1,200.5", FormatUtil.formatInputForDisplay("1200.5"))
        Locale.setDefault(Locale.GERMANY)
        assertEquals("1.200,5", FormatUtil.formatInputForDisplay("1200.5"))
        assertEquals("1.200,50", FormatUtil.formatAmount(120_050))
        assertEquals(',', FormatUtil.decimalSeparator)
    }

    @Test
    fun keypadInputUsesTheRegionsDigitsThroughout() {
        Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"))
        assertTrue(FormatUtil.formatInputForDisplay("12.34").none { it in '0'..'9' })
    }

    @Test
    fun currencySymbolGoesWhereTheRegionPutsIt() {
        Locale.setDefault(Locale.US)
        assertEquals("$12", GumroadFormat.withSymbol("12", "USD"))
        Locale.setDefault(Locale.GERMANY)
        assertTrue(GumroadFormat.withSymbol("12", "USD").startsWith("12"))
    }

    @Test
    fun datesFollowTheRegion() {
        val date = LocalDate.of(2026, 12, 25)
        Locale.setDefault(Locale.US)
        val american = FormatUtil.formatDate(date, FormatStyle.MEDIUM)
        Locale.setDefault(Locale.UK)
        assertNotEquals(american, FormatUtil.formatDate(date, FormatStyle.MEDIUM))
    }
}
