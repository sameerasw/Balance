package com.sameerasw.balance.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.sameerasw.balance.domain.model.RecurringTransaction
import com.sameerasw.balance.domain.model.RepeatFrequency
import com.sameerasw.balance.domain.model.TransactionType

@Entity(
    tableName = "recurring_transactions",
    indices = [Index(value = ["category_id"])],
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
)
data class RecurringTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    // Enums are stored by name, same as transactions.
    @ColumnInfo(name = "type") val type: String,
    @ColumnInfo(name = "amount_cents") val amountCents: Long,
    @ColumnInfo(name = "note") val note: String,
    @ColumnInfo(name = "category_id") val categoryId: Long?,
    @ColumnInfo(name = "frequency") val frequency: String,
    @ColumnInfo(name = "start_at") val startAt: Long,
    @ColumnInfo(name = "occurrences_created") val occurrencesCreated: Int,
    @ColumnInfo(name = "is_stopped", defaultValue = "0") val isStopped: Boolean = false,
)

fun RecurringTransactionEntity.toDomain(): RecurringTransaction =
    RecurringTransaction(
        id = id,
        type = TransactionType.valueOf(type),
        amountCents = amountCents,
        note = note,
        categoryId = categoryId,
        frequency = RepeatFrequency.valueOf(frequency),
        startAt = startAt,
        occurrencesCreated = occurrencesCreated,
        isStopped = isStopped,
    )

fun RecurringTransaction.toEntity(): RecurringTransactionEntity =
    RecurringTransactionEntity(
        id = id,
        type = type.name,
        amountCents = amountCents,
        note = note,
        categoryId = categoryId,
        frequency = frequency.name,
        startAt = startAt,
        occurrencesCreated = occurrencesCreated,
        isStopped = isStopped,
    )
