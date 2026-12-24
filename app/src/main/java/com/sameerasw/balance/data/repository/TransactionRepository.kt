package com.sameerasw.balance.data.repository

import android.content.Context
import com.sameerasw.balance.data.local.BalanceDatabase
import com.sameerasw.balance.data.local.toDomain
import com.sameerasw.balance.data.local.toEntity
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.data.PayoutMatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class TransactionRepository(context: Context) {
    private val dao = BalanceDatabase.getInstance(context).transactionDao()

    fun observeTransactions(): Flow<List<Transaction>> = dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    suspend fun addTransaction(
        type: TransactionType,
        amountCents: Long,
        note: String,
        categoryId: Long?,
        timestamp: Long = System.currentTimeMillis(),
    ): Long =
        dao.insert(
            Transaction(
                id = 0,
                type = type,
                amountCents = amountCents,
                note = note,
                timestamp = timestamp,
                categoryId = categoryId,
            ).toEntity(),
        )

    suspend fun addSmsTransaction(
        type: TransactionType,
        amountCents: Long,
        note: String,
        balanceCents: Long,
        timestamp: Long,
    ): Long =
        dao.insert(
            Transaction(
                id = 0,
                type = type,
                amountCents = amountCents,
                note = note,
                timestamp = timestamp,
                source = Transaction.SOURCE_SMS,
                smsBalanceCents = balanceCents,
            ).toEntity(),
        )

    suspend fun mergeSmsIntoPayoutDeposit(
        amountCents: Long,
        balanceCents: Long,
        timestamp: Long,
    ): Boolean {
        val deposit = PayoutMatcher.depositForSms(amountCents, timestamp, dao.getAll().map { it.toDomain() }) ?: return false
        dao.update(
            deposit.copy(source = Transaction.SOURCE_SMS, smsBalanceCents = balanceCents, timestamp = timestamp).toEntity(),
        )
        return true
    }

    suspend fun updateTransaction(transaction: Transaction) = dao.update(transaction.toEntity())

    suspend fun deleteTransaction(id: Long) = dao.deleteById(id)

    // Puts a deleted transaction back under its old id, so it returns to the same place.
    suspend fun restoreTransaction(transaction: Transaction): Long {
        // The payout may have been linked to another deposit since
        val payoutKey = transaction.payoutKey?.takeIf { dao.countForPayout(it) == 0 }
        return dao.insert(transaction.copy(payoutKey = payoutKey).toEntity())
    }
}
