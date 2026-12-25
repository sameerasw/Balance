package com.sameerasw.balance.sponsors.data.api

import com.google.gson.annotations.SerializedName
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.Headers
import retrofit2.http.POST

interface GitHubSignInApi {
    @FormUrlEncoded
    @Headers("Accept: application/json")
    @POST("login/device/code")
    suspend fun requestCode(
        @Field("client_id") clientId: String,
        @Field("scope") scope: String,
    ): DeviceCodeDto

    @FormUrlEncoded
    @Headers("Accept: application/json")
    @POST("login/oauth/access_token")
    suspend fun requestToken(
        @Field("client_id") clientId: String,
        @Field("device_code") deviceCode: String,
        @Field("grant_type") grantType: String,
    ): DeviceTokenDto

    companion object {
        private const val BASE_URL = "https://github.com/"

        // The same GitHub OAuth app as Essentials
        const val CLIENT_ID = "Ov23lisMyhKfjlM5M5ec"
        const val GRANT_TYPE = "urn:ietf:params:oauth:grant-type:device_code"

        // read:org is only for the names of sponsors that are organizations
        const val SCOPES = "read:user read:org"

        val instance: GitHubSignInApi by lazy {
            Retrofit
                .Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GitHubSignInApi::class.java)
        }
    }
}

data class DeviceCodeDto(
    @SerializedName("device_code") val deviceCode: String?,
    @SerializedName("user_code") val userCode: String?,
    @SerializedName("verification_uri") val verificationUri: String?,
    // Seconds
    @SerializedName("expires_in") val expiresIn: Long?,
    val interval: Long?,
)

data class DeviceTokenDto(
    @SerializedName("access_token") val accessToken: String?,
    val error: String?,
)
