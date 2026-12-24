package com.sameerasw.balance.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sort_order ASC, id ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Insert
    suspend fun insert(category: CategoryEntity): Long

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("SELECT * FROM categories ORDER BY sort_order ASC, id ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT COALESCE(MAX(sort_order), -1) + 1 FROM categories")
    suspend fun nextSortOrder(): Int

    @Query("UPDATE categories SET sort_order = :sortOrder WHERE id = :id")
    suspend fun setSortOrder(
        id: Long,
        sortOrder: Int,
    )

    @Transaction
    suspend fun reorder(ids: List<Long>) {
        ids.forEachIndexed { index, id -> setSortOrder(id, index) }
    }

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE transactions SET category_id = NULL WHERE category_id = :id")
    suspend fun detachTransactions(id: Long)

    @Query("UPDATE recurring_transactions SET category_id = NULL WHERE category_id = :id")
    suspend fun detachRecurring(id: Long)

    // Clears the link explicitly too, so deleting never depends on foreign keys being enforced.
    @Transaction
    suspend fun delete(id: Long) {
        detachTransactions(id)
        detachRecurring(id)
        deleteById(id)
    }
}
