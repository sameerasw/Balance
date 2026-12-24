package com.sameerasw.balance.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["timestamp"]), Index(value = ["category_id"])],
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    // Stored by enum name so reordering TransactionType never changes existing rows.
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "note") val note: String,
    @ColumnInfo(name = "timestamp") val timestamp: Long,
    @ColumnInfo(name = "category_id") val categoryId: Long? = null,
    @ColumnInfo(name = "source") val source: String? = null,
    @ColumnInfo(name = "sms_balance_cents") val smsBalanceCents: Long? = null,
    @ColumnInfo(name = "payout_key") val payoutKey: String? = null,
)

fun TransactionEntity.toDomain(): Transaction =
    Transaction(
        id = id,
        type = TransactionType.valueOf(type),
        amountCents = amountCents,
        note = note,
        timestamp = timestamp,
        categoryId = categoryId,
        source = source,
        smsBalanceCents = smsBalanceCents,
        payoutKey = payoutKey,
    )

fun Transaction.toEntity(): TransactionEntity =
    TransactionEntity(
        id = id,
        type = type.name,
        amountCents = amountCents,
        note = note,
        timestamp = timestamp,
        categoryId = categoryId,
        source = source,
        smsBalanceCents = smsBalanceCents,
        payoutKey = payoutKey,
    )
