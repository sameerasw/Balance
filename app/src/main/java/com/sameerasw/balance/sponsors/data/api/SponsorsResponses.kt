package com.sameerasw.balance.sponsors.data.api

data class GraphQlRequest(
    val query: String,
)

data class SponsorsResponse(
    val data: SponsorsData?,
    val errors: List<GraphQlError>?,
)

data class GraphQlError(
    val message: String?,
)

data class SponsorsData(
    val viewer: ViewerDto?,
)

data class ViewerDto(
    val login: String?,
    val avatarUrl: String?,
    // USD cents, and only an estimate until it's paid
    val estimatedNextSponsorsPayoutInCents: Long?,
    val monthlyEstimatedSponsorsIncomeInCents: Long?,
    // Null without a Sponsors profile
    val sponsorsListing: SponsorsListingDto?,
    val sponsorshipsAsMaintainer: SponsorCountDto?,
    val sponsorsActivities: SponsorActivitiesDto?,
)

data class SponsorsListingDto(
    val nextPayoutDate: String?,
)

data class SponsorCountDto(
    val totalCount: Int?,
)

data class SponsorActivitiesDto(
    val nodes: List<SponsorActivityDto?>?,
)

data class SponsorActivityDto(
    val id: String,
    val timestamp: String?,
    val sponsor: SponsorDto?,
    val sponsorsTier: SponsorTierDto?,
)

data class SponsorDto(
    val login: String?,
    val name: String?,
    val avatarUrl: String?,
)

data class SponsorTierDto(
    val isOneTime: Boolean?,
    val monthlyPriceInCents: Long?,
)

// What's kept on the device between refreshes
data class SavedSponsors(
    val login: String?,
    val avatarUrl: String?,
    val monthlyIncomeCents: Long,
    val sponsorCount: Int,
    val payouts: List<SavedSponsorPayout>,
    val recent: List<SponsorActivityDto>,
)

data class SavedSponsorPayout(
    val date: String,
    val amountCents: Long,
)
