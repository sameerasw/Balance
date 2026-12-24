package com.sameerasw.balance.gumroad.data.api

import com.google.gson.annotations.SerializedName

data class PayoutsResponse(
    val payouts: List<PayoutDto>?,
    @SerializedName("next_page_key") val nextPageKey: String?,
)

data class PayoutDto(
    // Null for upcoming payouts
    val id: String?,
    val amount: String?,
    val currency: String?,
    val status: String?,
    @SerializedName("created_at") val createdAt: String?,
    @SerializedName("processed_at") val processedAt: String?,
    @SerializedName("payment_processor") val paymentProcessor: String?,
    @SerializedName("bank_account_visual") val bankAccountVisual: String?,
    @SerializedName("paypal_email") val paypalEmail: String?,
)

data class UserResponse(
    val user: UserDto?,
)

data class UserDto(
    val name: String?,
    val bio: String?,
    val url: String?,
    @SerializedName("twitter_handle") val twitterHandle: String?,
)

data class SalesResponse(
    val sales: List<SaleDto>?,
    @SerializedName("next_page_key") val nextPageKey: String?,
)

data class SaleDto(
    val id: String,
    val email: String?,
    @SerializedName("created_at") val createdAt: String?,
    @SerializedName("product_name") val productName: String?,
    @SerializedName("formatted_total_price") val formattedTotalPrice: String?,
    // USD cents, whatever currency the product is listed in
    val price: Long?,
    @SerializedName("gumroad_fee") val gumroadFee: Long?,
    @SerializedName("order_id") val orderId: Long?,
    val refunded: Boolean?,
    // Only on memberships; false for the first payment
    @SerializedName("recurring_charge") val recurringCharge: Boolean?,
    @SerializedName("is_gift_receiver_purchase") val isGiftReceiverPurchase: Boolean?,
    @SerializedName("is_bundle_product_purchase") val isBundleProductPurchase: Boolean?,
)

data class ProductsResponse(
    val products: List<ProductDto>?,
)

data class ProductResponse(
    val success: Boolean?,
    val message: String?,
    val product: ProductDto?,
)

data class ProductDto(
    val id: String,
    val name: String?,
    val description: String?,
    val published: Boolean?,
    val tags: List<String>?,
    @SerializedName("formatted_price") val formattedPrice: String?,
    @SerializedName("short_url") val shortUrl: String?,
    @SerializedName("thumbnail_url") val thumbnailUrl: String?,
    @SerializedName("sales_count") val salesCount: String?,
    @SerializedName("sales_usd_cents") val salesUsdCents: String?,
)

data class MessageResponse(
    val success: Boolean?,
    val message: String?,
)
