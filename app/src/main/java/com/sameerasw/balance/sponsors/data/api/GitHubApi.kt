package com.sameerasw.balance.sponsors.data.api

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface GitHubApi {
    @POST("graphql")
    suspend fun query(
        @Header("Authorization") authorization: String,
        @Body request: GraphQlRequest,
    ): SponsorsResponse

    companion object {
        private const val BASE_URL = "https://api.github.com/"

        const val SPONSORS_QUERY =
            "query { viewer { login avatarUrl(size: 192) estimatedNextSponsorsPayoutInCents monthlyEstimatedSponsorsIncomeInCents " +
                "sponsorsListing { nextPayoutDate } " +
                "sponsorshipsAsMaintainer(activeOnly: true, includePrivate: true) { totalCount } " +
                "sponsorsActivities(first: 20, period: ALL, actions: [NEW_SPONSORSHIP], orderBy: {field: TIMESTAMP, direction: DESC}) { " +
                "nodes { id timestamp sponsorsTier { isOneTime monthlyPriceInCents } sponsor { " +
                "... on User { login name avatarUrl(size: 192) } ... on Organization { login name avatarUrl(size: 192) } } } } } }"

        val instance: GitHubApi by lazy {
            Retrofit
                .Builder()
                .baseUrl(BASE_URL)
                .addConverterFactory(GsonConverterFactory.create())
                .build()
                .create(GitHubApi::class.java)
        }
    }
}
