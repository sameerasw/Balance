package com.sameerasw.balance.gumroad.data

import com.sameerasw.balance.gumroad.data.api.PayoutDto
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset

data class GumroadPayout(
    val key: String,
    val amountCents: Long,
    val currency: String,
    val status: String,
    val createdAt: Long,
    val processedAt: Long?,
    val processor: String?,
    val destination: String?,
    val isUpcoming: Boolean,
) {
    val isCompleted: Boolean
        get() = status == "completed"

    val isInFlight: Boolean
        get() = !isUpcoming && status in IN_FLIGHT_STATUSES

    val isPaused: Boolean
        get() = status == "paused"

    val isInHomeCurrency: Boolean
        get() = currency == HOME_CURRENCY

    companion object {
        // Balance's amounts carry no currency; the supported banks all report rupees.
        const val HOME_CURRENCY = "LKR"

        private val IN_FLIGHT_STATUSES = setOf("creating", "processing", "unclaimed")
    }
}

fun PayoutDto.toDomain(zone: ZoneId = ZoneId.systemDefault()): GumroadPayout? {
    val cents = amount?.toBigDecimalOrNull()?.toCents() ?: return null
    val created = createdAt?.let(::parseDateTime) ?: return null
    val isUpcoming = id == null
    return GumroadPayout(
        // Upcoming payouts have no id, but there is only ever one per date.
        key = id ?: "upcoming_${created.toLocalDate()}",
        amountCents = cents,
        currency = currency.orEmpty().uppercase(),
        status = status.orEmpty().lowercase(),
        createdAt =
            if (isUpcoming) {
                // Only the date means anything; noon keeps it on that date in the local time zone.
                created.toLocalDate().atTime(LocalTime.NOON).atZone(zone).toInstant().toEpochMilli()
            } else {
                created.toInstant().toEpochMilli()
            },
        processedAt = processedAt?.let(::parseDateTime)?.toInstant()?.toEpochMilli(),
        processor = paymentProcessor,
        destination = bankAccountVisual ?: paypalEmail,
        isUpcoming = isUpcoming,
    )
}

fun parseDateTime(value: String): OffsetDateTime? =
    runCatching { OffsetDateTime.parse(value) }
        .recoverCatching { LocalDate.parse(value).atStartOfDay().atOffset(ZoneOffset.UTC) }
        .getOrNull()

private fun BigDecimal.toCents(): Long = movePointRight(2).setScale(0, RoundingMode.HALF_UP).toLong()
