package com.sameerasw.balance.coffee.data.api

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Headers
import retrofit2.http.Query

// Buy Me a Coffee's older API, no longer maintained. Only used to import what happened before the webhook.
interface CoffeeHistoryApi {
    @Headers(USER_AGENT, ACCEPT)
    @GET("api/v1/supporters")
    suspend fun supporters(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int,
    ): JsonElement

    @Headers(USER_AGENT, ACCEPT)
    @GET("api/v1/subscriptions")
    suspend fun subscriptions(
        @Header("Authorization") authorization: String,
        @Query("status") status: String,
        @Query("page") page: Int,
    ): JsonElement

    @Headers(USER_AGENT, ACCEPT)
    @GET("api/v1/extras")
    suspend fun extras(
        @Header("Authorization") authorization: String,
        @Query("page") page: Int,
    ): JsonElement

    companion object {
        private const val BASE_URL = "https://developers.buymeacoffee.com/"

        // Requests under OkHttp's default name are refused with a 403, and ones that don't ask for JSON get a login page
        private const val USER_AGENT = "User-Agent: Balance/1.0 (Android)"
        private const val ACCEPT = "Accept: application/json"

        val instance: CoffeeHistoryApi by lazy {
            Retrofit
                .Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(CoffeeHistoryApi::class.java)
        }
    }
}

data class PastSupportDto(
    @SerializedName("support_id") val id: Long,
    @SerializedName("support_note") val note: String?,
    @SerializedName("support_coffees") val coffees: Int?,
    @SerializedName("support_coffee_price") val coffeePrice: String?,
    @SerializedName("support_currency") val currency: String?,
    @SerializedName("support_created_on") val createdOn: String?,
    @SerializedName("transaction_id") val transactionId: String?,
    // Null, or a number or a boolean
    @SerializedName("is_refunded") val isRefunded: Any?,
    @SerializedName("supporter_name") val supporterName: String?,
    @SerializedName("payer_name") val payerName: String?,
)

data class PastSubscriptionDto(
    @SerializedName("subscription_id") val id: Long,
    @SerializedName("subscription_message") val note: String?,
    @SerializedName("subscription_coffee_num") val coffees: Int?,
    @SerializedName("subscription_coffee_price") val coffeePrice: String?,
    @SerializedName("subscription_currency") val currency: String?,
    @SerializedName("subscription_created_on") val createdOn: String?,
    // "month", "year", or something like "lifetime-giveaway"
    @SerializedName("subscription_duration_type") val durationType: String?,
    @SerializedName("transaction_id") val transactionId: String?,
    @SerializedName("payer_name") val payerName: String?,
)

data class PastExtraDto(
    @SerializedName("purchase_id") val id: Long,
    @SerializedName("purchase_amount") val amount: String?,
    @SerializedName("purchase_currency") val currency: String?,
    @SerializedName("purchased_on") val purchasedOn: String?,
    @SerializedName("purchase_is_revoked") val isRevoked: Any?,
    @SerializedName("payer_name") val payerName: String?,
    val extra: PastExtraItemDto?,
)

data class PastExtraItemDto(
    @SerializedName("reward_title") val title: String?,
)
