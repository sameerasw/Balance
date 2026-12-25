package com.sameerasw.balance.coffee

import com.google.gson.Gson
import com.google.gson.JsonParser
import com.sameerasw.balance.coffee.data.CoffeeHistory
import com.sameerasw.balance.coffee.data.api.CoffeeEventDto
import com.sameerasw.balance.coffee.data.api.PastExtraDto
import com.sameerasw.balance.coffee.data.api.PastSubscriptionDto
import com.sameerasw.balance.coffee.data.api.PastSupportDto
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CoffeeHistoryTest {
    private val gson = Gson()

    private fun support(json: String) = CoffeeHistory.toEvent(gson.fromJson(json, PastSupportDto::class.java))

    private val support =
        support(
            """{"support_id":245731,"support_note":null,"support_coffees":3,"transaction_id":"pi_1","support_created_on":"2026-08-05 09:38:26",
                "supporter_name":null,"support_coffee_price":"5.0000","is_refunded":null,"support_currency":"USD","payer_name":"Alex"}""",
        )!!

    @Test
    fun readsPastSupport() {
        assertEquals(1_500L, support.amountCents)
        assertEquals("Alex", support.name)
        assertEquals("succeeded", support.status)
        assertEquals(Instant.parse("2026-08-05T09:38:26Z").epochSecond, support.at)
        val refunded = support("""{"support_id":1,"support_coffee_price":"5","support_created_on":"2026-08-05 09:38:26","is_refunded":1}""")
        assertEquals("refunded", refunded?.status)
    }

    @Test
    fun readsMembersAndShopPurchases() {
        val json =
            """{"subscription_id":7,"subscription_coffee_num":1,"subscription_coffee_price":"5.000","subscription_currency":"USD",
                "subscription_created_on":"2026-01-01 00:00:00","subscription_duration_type":"DURATION"}"""
        fun member(duration: String) =
            CoffeeHistory.toEvent(gson.fromJson(json.replace("DURATION", duration), PastSubscriptionDto::class.java), isActive = true)
        assertEquals("active", member("month")?.status)
        assertNull(member("lifetime-giveaway"))
        val extra =
            """{"purchase_id":30,"purchased_on":"2026-05-22 13:17:48","purchase_is_revoked":0,"purchase_amount":"8.00",
                "purchase_currency":"USD","payer_name":"","extra":{"reward_title":"Wallpapers"}}"""
        val purchase = CoffeeHistory.toEvent(gson.fromJson(extra, PastExtraDto::class.java))
        assertEquals("Wallpapers", purchase?.title)
        assertNull(purchase?.name)
        assertEquals(800L, purchase?.amountCents)
    }

    @Test
    fun cleansUpAPastedToken() {
        assertEquals("abc.def", CoffeeHistory.cleanToken(" Bearer abc.\n def \n"))
    }

    @Test
    fun readsPagesHoweverTheRowsAreSent() {
        fun page(json: String) = CoffeeHistory.page(JsonParser.parseString(json))
        assertEquals(2, page("""{"data":[{},{}],"last_page":3}""").rows.size)
        assertEquals(3, page("""{"data":[],"last_page":"3"}""").lastPage)
        assertEquals(2, page("""{"data":{"0":{},"4":{}}}""").rows.size)
        assertEquals(0, page("""{"error":"No supporters"}""").rows.size)
    }

    @Test
    fun skipsOnlyTheRowsThatCannotBeRead() {
        val rows =
            JsonParser
                .parseString("""[{"support_id":"oops"},{"support_id":2,"support_coffee_price":"5","support_created_on":"2026-08-05 09:38:26"}]""")
                .asJsonArray
                .toList()
        val events = CoffeeHistory.events(rows, PastSupportDto::class.java, gson) { CoffeeHistory.toEvent(it) }
        assertEquals(listOf("past_support:2"), events.map { it.id })
    }

    @Test
    fun keepsTheWebhooksCopyOfTheSameSupport() {
        val byTransaction = support.copy(id = "donation:1", status = "refunded", name = "Someone else")
        assertEquals(listOf("donation:1"), merged(byTransaction))
        // Saved before transaction IDs were, and in another time zone
        val byDetails = support.copy(id = "donation:2", txn = null, at = support.at!! + 5 * 3600)
        assertEquals(listOf("donation:2"), merged(byDetails))
    }

    @Test
    fun keepsSeparateSupportFromTheSamePerson() {
        val laterOne = support.copy(id = "donation:3", txn = "pi_2", at = support.at!! + 3 * 24 * 3600)
        assertEquals(listOf("donation:3", "past_support:245731"), merged(laterOne))
    }

    private fun merged(event: CoffeeEventDto) = CoffeeHistory.merge(listOf(event), listOf(support)).map { it.id }
}
