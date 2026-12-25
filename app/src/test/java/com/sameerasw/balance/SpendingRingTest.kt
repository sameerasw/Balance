package com.sameerasw.balance

import com.sameerasw.balance.ui.components.SpendingRing
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SpendingRingTest {
    private fun lengths(vararg fractions: Float) = SpendingRing.arcLengths(fractions.toList(), available = 1_000f, minLength = 10f)

    @Test
    fun sharesTheRingByFraction() {
        assertEquals(listOf(750f, 250f), lengths(0.75f, 0.25f))
        assertEquals(listOf(1_000f), lengths(1f))
    }

    @Test
    fun tinySlicesStayVisibleWithoutOutgrowingTheRing() {
        val result = lengths(0.9f, 0.098f, 0.001f, 0.001f)
        assertEquals(10f, result[2], 0.01f)
        assertEquals(10f, result[3], 0.01f)
        assertEquals(1_000f, result.sum(), 0.1f)
        assertTrue(result[0] > result[1] && result[1] > result[2])
    }

    @Test
    fun manySlicesShareWhatThereIs() {
        val result = SpendingRing.arcLengths(List(200) { 1f / 200 }, available = 1_000f, minLength = 10f)
        assertEquals(1_000f, result.sum(), 0.1f)
        assertTrue(result.all { it > 0f })
    }
}
