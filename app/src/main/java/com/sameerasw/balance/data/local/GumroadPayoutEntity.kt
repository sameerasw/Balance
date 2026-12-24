package com.sameerasw.balance.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.sameerasw.balance.gumroad.data.GumroadPayout

@Entity(tableName = "gumroad_payouts")
data class GumroadPayoutEntity(
    @PrimaryKey @ColumnInfo(name = "payout_key") val payoutKey: String,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "currency") val currency: String,
    @ColumnInfo(name = "status") val status: String,
    @ColumnInfo(name = "created_at") val createdAt: Long,
    @ColumnInfo(name = "processed_at") val processedAt: Long?,
    @ColumnInfo(name = "processor") val processor: String?,
    @ColumnInfo(name = "destination") val destination: String?,
    @ColumnInfo(name = "is_upcoming") val isUpcoming: Boolean,
)

@Entity(tableName = "gumroad_dismissed_payouts")
data class DismissedPayoutEntity(
    @PrimaryKey @ColumnInfo(name = "payout_key") val payoutKey: String,
)

fun GumroadPayoutEntity.toDomain(): GumroadPayout =
    GumroadPayout(
        key = payoutKey,
        amountCents = amountCents,
        currency = currency,
        status = status,
        createdAt = createdAt,
        processedAt = processedAt,
        processor = processor,
        destination = destination,
        isUpcoming = isUpcoming,
    )

fun GumroadPayout.toEntity(): GumroadPayoutEntity =
    GumroadPayoutEntity(
        payoutKey = key,
        amountCents = amountCents,
        currency = currency,
        status = status,
        createdAt = createdAt,
        processedAt = processedAt,
        processor = processor,
        destination = destination,
        isUpcoming = isUpcoming,
    )
