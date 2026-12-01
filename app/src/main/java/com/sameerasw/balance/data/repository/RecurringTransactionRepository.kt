package com.sameerasw.balance.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.sameerasw.balance.data.local.BalanceDatabase
import com.sameerasw.balance.data.local.TransactionEntity
import com.sameerasw.balance.data.local.toDomain
import com.sameerasw.balance.data.local.toEntity
import com.sameerasw.balance.domain.model.RecurringTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class RecurringTransactionRepository(context: Context) {
    private val database = BalanceDatabase.getInstance(context)
    private val dao = database.recurringTransactionDao()
    private val transactionDao = database.transactionDao()

    fun observeRules(): Flow<List<RecurringTransaction>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    suspend fun addRule(rule: RecurringTransaction): Long =
        database.withTransaction {
            dao.insert(rule.copy(id = 0).toEntity()).also { stopDuplicates() }
        }

    // Rules on the same cycle would suggest every occurrence twice, so only the one furthest along
    // stays active. The rest are stopped rather than deleted so their past transactions still show
    // as repeating.
    suspend fun stopDuplicateRules() = database.withTransaction { stopDuplicates() }

    private suspend fun stopDuplicates() {
        val kept = mutableListOf<RecurringTransaction>()
        dao
            .getAll()
            .map { it.toDomain() }
            .filterNot { it.isStopped }
            .sortedWith(compareByDescending<RecurringTransaction> { it.nextDueAt }.thenBy { it.id })
            .forEach { rule ->
                if (kept.any { it.isSameScheduleAs(rule) }) dao.stop(rule.id) else kept += rule
            }
    }

    suspend fun stopRule(id: Long) = dao.stop(id)

    // Passes over the next occurrence without recording it; the one after becomes the next.
    suspend fun skipNext(rule: RecurringTransaction) = dao.setOccurrencesCreated(rule.id, rule.occurrencesCreated + 1)

    // Ends the old schedule and continues with the edited one from its next occurrence.
    suspend fun renewRule(
        old: RecurringTransaction,
        renewed: RecurringTransaction,
    ) = database.withTransaction {
        dao.stop(old.id)
        dao.insert(renewed.copy(id = 0, isStopped = false).toEntity())
        stopDuplicates()
    }

    // Records the rule's next occurrence as a real transaction at its scheduled time and moves the rule
    // on to the one after. The transaction and the counter are written together.
    suspend fun confirmNext(rule: RecurringTransaction) =
        database.withTransaction {
            transactionDao.insert(
                TransactionEntity(
                    type = rule.type.name,
                    amountCents = rule.amountCents,
                    note = rule.note,
                    timestamp = rule.nextDueAt,
                    categoryId = rule.categoryId,
                ),
            )
            dao.setOccurrencesCreated(rule.id, rule.occurrencesCreated + 1)
        }
}
