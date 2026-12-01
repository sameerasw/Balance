package com.sameerasw.balance.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface RecurringTransactionDao {
    @Query("SELECT * FROM recurring_transactions ORDER BY id ASC")
    fun observeAll(): Flow<List<RecurringTransactionEntity>>

    @Query("SELECT * FROM recurring_transactions")
    suspend fun getAll(): List<RecurringTransactionEntity>

    @Insert
    suspend fun insert(rule: RecurringTransactionEntity): Long

    @Query("UPDATE recurring_transactions SET occurrences_created = :count WHERE id = :id")
    suspend fun setOccurrencesCreated(
        id: Long,
        count: Int,
    )

    @Query("UPDATE recurring_transactions SET is_stopped = 1 WHERE id = :id")
    suspend fun stop(id: Long)

    @Query("DELETE FROM recurring_transactions WHERE id = :id")
    suspend fun deleteById(id: Long)
}
