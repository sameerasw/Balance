package com.sameerasw.balance.gumroad.data.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface GumroadApi {
    @GET("v2/payouts")
    suspend fun payouts(
        @Header("Authorization") authorization: String,
        @Query("after") after: String?,
        @Query("page_key") pageKey: String?,
    ): PayoutsResponse

    @GET("v2/user")
    suspend fun user(
        @Header("Authorization") authorization: String,
    ): UserResponse

    @GET("v2/sales")
    suspend fun sales(
        @Header("Authorization") authorization: String,
        @Query("after") after: String?,
        @Query("page_key") pageKey: String?,
    ): SalesResponse

    @GET("v2/products")
    suspend fun products(
        @Header("Authorization") authorization: String,
    ): ProductsResponse

    @PUT("v2/products/{id}/enable")
    suspend fun enableProduct(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
    ): ProductResponse

    @PUT("v2/products/{id}/disable")
    suspend fun disableProduct(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
    ): ProductResponse

    @DELETE("v2/products/{id}")
    suspend fun deleteProduct(
        @Header("Authorization") authorization: String,
        @Path("id") id: String,
    ): MessageResponse

    companion object {
        private const val BASE_URL = "https://api.gumroad.com/"

        val instance: GumroadApi by lazy {
            Retrofit
                .Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GumroadApi::class.java)
        }
    }
}
