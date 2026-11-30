package com.sameerasw.balance.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY id ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Insert
    suspend fun insert(category: CategoryEntity): Long

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE transactions SET category_id = NULL WHERE category_id = :id")
    suspend fun detachTransactions(id: Long)

    // Clears the link explicitly too, so deleting never depends on foreign keys being enforced.
    @Transaction
    suspend fun delete(id: Long) {
        detachTransactions(id)
        deleteById(id)
    }
}
