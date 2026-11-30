package com.sameerasw.balance.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType

@Entity(
    tableName = "transactions",
    indices = [Index(value = ["timestamp"])],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    // Stored by enum name so reordering TransactionType never changes existing rows.
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "note") val note: String,
    @ColumnInfo(name = "timestamp") val timestamp: Long,
)

fun TransactionEntity.toDomain(): Transaction =
    Transaction(
        id = id,
        type = TransactionType.valueOf(type),
        amountCents = amountCents,
        note = note,
        timestamp = timestamp,
    )

fun Transaction.toEntity(): TransactionEntity =
    TransactionEntity(
        id = id,
        type = type.name,
        amountCents = amountCents,
        note = note,
        timestamp = timestamp,
    )
