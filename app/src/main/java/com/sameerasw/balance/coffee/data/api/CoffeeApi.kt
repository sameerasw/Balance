package com.sameerasw.balance.coffee.data.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

// The sameerasw.com Worker, which keeps the events Buy Me a Coffee sends to its webhook.
interface CoffeeApi {
    @GET("api/coffee/events")
    suspend fun events(
        @Header("Authorization") authorization: String,
        @Query("cursor") cursor: String?,
    ): CoffeeEventsResponse

    companion object {
        private const val BASE_URL = "https://sameerasw.com/"

        val instance: CoffeeApi by lazy {
            Retrofit
                .Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(CoffeeApi::class.java)
        }
    }
}

data class CoffeeEventsResponse(
    val events: List<CoffeeEventDto>?,
    val cursor: String?,
)

data class CoffeeEventDto(
    val id: String,
    val kind: String?,
    val status: String?,
    val amountCents: Long?,
    val currency: String?,
    // Unix seconds
    val at: Long?,
    // Only on memberships and monthly support: "month" or "year"
    val interval: String?,
    val coffees: Int?,
    val name: String?,
    // The shop item, commission, wishlist item or membership level
    val title: String?,
    val note: String?,
    // Stripe's ID for the payment or subscription
    val txn: String?,
)
