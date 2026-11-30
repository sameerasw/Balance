package com.sameerasw.balance.data.repository

import android.content.Context
import com.sameerasw.balance.data.local.BalanceDatabase
import com.sameerasw.balance.data.local.toDomain
import com.sameerasw.balance.data.local.toEntity
import com.sameerasw.balance.domain.model.Category
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CategoryRepository(context: Context) {
    private val dao = BalanceDatabase.getInstance(context).categoryDao()

    fun observeCategories(): Flow<List<Category>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    // New categories go to the end of the list.
    suspend fun addCategory(category: Category): Long =
        dao.insert(category.copy(id = 0, sortOrder = dao.nextSortOrder()).toEntity())

    suspend fun reorderCategories(ids: List<Long>) = dao.reorder(ids)

    suspend fun updateCategory(category: Category) = dao.update(category.toEntity())

    suspend fun deleteCategory(id: Long) = dao.delete(id)
}
