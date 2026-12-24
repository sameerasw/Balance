package com.sameerasw.balance.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface GumroadDao {
    @Query("SELECT * FROM gumroad_payouts ORDER BY created_at DESC")
    fun observePayouts(): Flow<List<GumroadPayoutEntity>>

    @Query("SELECT * FROM gumroad_payouts ORDER BY created_at DESC")
    suspend fun payouts(): List<GumroadPayoutEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPayouts(payouts: List<GumroadPayoutEntity>)

    @Query("DELETE FROM gumroad_payouts")
    suspend fun deletePayouts()

    @Query("DELETE FROM gumroad_payouts WHERE is_upcoming = 1")
    suspend fun deleteUpcomingPayouts()

    @Query("SELECT payout_key FROM gumroad_dismissed_payouts")
    fun observeDismissed(): Flow<List<String>>

    @Query("SELECT payout_key FROM gumroad_dismissed_payouts")
    suspend fun dismissed(): List<String>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun dismiss(payout: DismissedPayoutEntity)

    @Query("DELETE FROM gumroad_dismissed_payouts WHERE payout_key = :payoutKey")
    suspend fun undismiss(payoutKey: String)
}
