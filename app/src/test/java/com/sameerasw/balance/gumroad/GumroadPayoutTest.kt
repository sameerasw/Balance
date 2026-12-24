package com.sameerasw.balance.gumroad

import com.google.gson.Gson
import com.sameerasw.balance.gumroad.data.api.PayoutsResponse
import com.sameerasw.balance.gumroad.data.toDomain
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GumroadPayoutTest {
    private fun parse(payout: String) = Gson().fromJson("""{"success":true,"payouts":[$payout]}""", PayoutsResponse::class.java).payouts!!.single()

    @Test
    fun readsACompletedPayout() {
        val payout =
            parse(
                """{"id":"abc==","amount":"30123.45","currency":"lkr","status":"completed","created_at":"2026-12-15T08:00:00Z",
                |"processed_at":"2026-12-16T08:00:00.123Z","payment_processor":"stripe","bank_account_visual":"******1234","paypal_email":null}
                """.trimMargin(),
            ).toDomain()!!
        assertEquals("abc==", payout.key)
        assertEquals(3_012_345L, payout.amountCents)
        assertTrue(payout.isInHomeCurrency)
        assertTrue(payout.isCompleted)
        assertEquals("******1234", payout.destination)
        assertEquals(Instant.parse("2026-12-15T08:00:00Z").toEpochMilli(), payout.createdAt)
    }

    @Test
    fun upcomingPayoutsKeepTheirDateInEveryTimeZone() {
        val dto = parse("""{"id":null,"amount":"120.00","currency":"usd","status":"payable","created_at":"2026-12-29T00:00:00Z"}""")
        listOf("Asia/Colombo", "America/Los_Angeles", "Pacific/Auckland").map(ZoneId::of).forEach { zone ->
            val payout = dto.toDomain(zone)!!
            assertEquals(LocalDate.of(2026, 12, 29), Instant.ofEpochMilli(payout.createdAt).atZone(zone).toLocalDate())
            assertEquals("upcoming_2026-12-29", payout.key)
            assertTrue(payout.isUpcoming)
            assertFalse(payout.isInHomeCurrency)
        }
    }

    @Test
    fun skipsPayoutsItCannotRead() {
        assertNull(parse("""{"id":"x","amount":null,"currency":"usd","status":"completed","created_at":"2026-12-29T00:00:00Z"}""").toDomain())
        assertNull(parse("""{"id":"x","amount":"1.00","currency":"usd","status":"completed","created_at":"soon"}""").toDomain())
    }
}
