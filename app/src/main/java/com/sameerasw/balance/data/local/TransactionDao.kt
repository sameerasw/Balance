package com.sameerasw.balance.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC, id DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Insert
    suspend fun insert(transaction: TransactionEntity): Long

    @Update
    suspend fun update(transaction: TransactionEntity)

    @Query("SELECT COALESCE(SUM(CASE WHEN type = 'DEPOSIT' THEN amount_cents ELSE -amount_cents END), 0) FROM transactions")
    suspend fun balanceCents(): Long

    @Query("SELECT MAX(timestamp) FROM transactions")
    suspend fun latestTimestamp(): Long?

    @Query(
        "SELECT COUNT(*) FROM transactions WHERE source = :source AND type = :type " +
            "AND amount_cents = :amountCents AND sms_balance_cents = :balanceCents",
    )
    suspend fun countSmsMatches(source: String, type: String, amountCents: Long, balanceCents: Long): Int

    @Query("SELECT COUNT(*) FROM transactions WHERE payout_key = :payoutKey")
    suspend fun countForPayout(payoutKey: String): Int

    @Query("UPDATE transactions SET payout_key = :payoutKey WHERE id = :id")
    suspend fun setPayout(id: Long, payoutKey: String)

    @Query("UPDATE transactions SET category_id = :categoryId WHERE id = :id AND category_id IS NULL")
    suspend fun setCategoryIfMissing(id: Long, categoryId: Long)

    @Query("UPDATE transactions SET payout_key = NULL WHERE payout_key = :payoutKey")
    suspend fun clearPayout(payoutKey: String)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)
}
