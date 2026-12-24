package com.sameerasw.balance.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

// Whole-table reads and writes for backing up and restoring everything at once.
@Dao
interface BackupDao {
    @Query("SELECT * FROM categories")
    suspend fun categories(): List<CategoryEntity>

    @Query("SELECT * FROM transactions")
    suspend fun transactions(): List<TransactionEntity>

    @Query("SELECT * FROM recurring_transactions")
    suspend fun recurringTransactions(): List<RecurringTransactionEntity>

    @Query("SELECT payout_key FROM gumroad_dismissed_payouts")
    suspend fun dismissedPayouts(): List<String>

    @Query("DELETE FROM categories")
    suspend fun deleteCategories()

    @Query("DELETE FROM transactions")
    suspend fun deleteTransactions()

    @Query("DELETE FROM recurring_transactions")
    suspend fun deleteRecurringTransactions()

    @Query("DELETE FROM gumroad_dismissed_payouts")
    suspend fun deleteDismissedPayouts()

    @Insert
    suspend fun insertCategories(categories: List<CategoryEntity>)

    @Insert
    suspend fun insertTransactions(transactions: List<TransactionEntity>)

    @Insert
    suspend fun insertRecurringTransactions(rules: List<RecurringTransactionEntity>)

    @Insert
    suspend fun insertDismissedPayouts(payouts: List<DismissedPayoutEntity>)
}
