package com.sameerasw.balance.viewmodels

import android.app.Application
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sameerasw.balance.R
import com.sameerasw.balance.data.repository.CategoryRepository
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.data.repository.TransactionRepository
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionDraft
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.utils.CategoryImageStore
import com.sameerasw.balance.utils.HapticUtil
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val transactionRepository = TransactionRepository(application)
    private val categoryRepository = CategoryRepository(application)

    val isPitchBlackThemeEnabled = mutableStateOf(false)
    val isBlurEnabled = mutableStateOf(true)
    val isHapticsEnabled = mutableStateOf(true)
    val isDeveloperModeEnabled = mutableStateOf(false)

    val transactions = mutableStateOf<List<Transaction>>(emptyList())

    val categories = mutableStateOf<List<Category>>(emptyList())

    val balanceCents = derivedStateOf { transactions.value.sumOf { it.signedAmountCents } }

    val draft = mutableStateOf<TransactionDraft?>(null)

    // The saved transaction the draft replaces while editing; its amount is taken out of the preview.
    val editingTransaction = mutableStateOf<Transaction?>(null)

    // Set once a draft is saved; the draft is dropped in the same update that delivers the saved
    // row, so the totals never count it twice or flick back while Room is writing.
    private var isDraftCommitted = false

    val projectedBalanceCents =
        derivedStateOf {
            balanceCents.value -
                (editingTransaction.value?.signedAmountCents ?: 0) +
                (draft.value?.signedAmountCents ?: 0)
        }

    // Totals since the 1st of the current month, with the same live preview as the balance: an edit
    // swaps its original amount for the draft, and a new draft counts towards this month.
    val projectedMonthInCents = derivedStateOf { projectedMonthTotal(TransactionType.DEPOSIT) }
    val projectedMonthOutCents = derivedStateOf { projectedMonthTotal(TransactionType.WITHDRAWAL) }

    private fun projectedMonthTotal(type: TransactionType): Long {
        val month = YearMonth.now()
        val zone = ZoneId.systemDefault()
        fun isThisMonth(timestamp: Long) = YearMonth.from(Instant.ofEpochMilli(timestamp).atZone(zone)) == month

        val editing = editingTransaction.value
        val saved =
            transactions.value
                .filter { it.type == type && it.id != editing?.id && isThisMonth(it.timestamp) }
                .sumOf { it.amountCents }
        val editingCounts = editing == null || isThisMonth(editing.timestamp)
        val pending = draft.value?.takeIf { it.type == type && editingCounts }?.amountCents ?: 0
        return saved + pending
    }

    init {
        viewModelScope.launch {
            categoryRepository.observeCategories().collect { categories.value = it }
        }
        viewModelScope.launch {
            transactionRepository.observeTransactions().collect {
                transactions.value = it
                if (isDraftCommitted) {
                    draft.value = null
                    editingTransaction.value = null
                    isDraftCommitted = false
                }
            }
        }
    }

    fun updateDraft(newDraft: TransactionDraft?) {
        if (!isDraftCommitted) draft.value = newDraft
    }

    fun startEditing(transaction: Transaction) {
        if (isDraftCommitted) return
        editingTransaction.value = transaction
        draft.value = TransactionDraft(transaction.type, transaction.amountCents)
    }

    fun clearDraft() {
        if (!isDraftCommitted) {
            draft.value = null
            editingTransaction.value = null
        }
    }

    fun addTransaction(
        type: TransactionType,
        amountCents: Long,
        note: String,
        categoryId: Long?,
        timestamp: Long?,
    ) {
        if (draft.value != null) isDraftCommitted = true
        viewModelScope.launch {
            transactionRepository.addTransaction(
                type = type,
                amountCents = amountCents,
                note = note,
                categoryId = categoryId,
                timestamp = timestamp ?: System.currentTimeMillis(),
            )
        }
    }

    // Keeps the original timestamp unless a new date and time was picked.
    fun updateTransaction(
        original: Transaction,
        type: TransactionType,
        amountCents: Long,
        note: String,
        categoryId: Long?,
        timestamp: Long?,
    ) {
        isDraftCommitted = true
        viewModelScope.launch {
            transactionRepository.updateTransaction(
                original.copy(
                    type = type,
                    amountCents = amountCents,
                    note = note,
                    categoryId = categoryId,
                    timestamp = timestamp ?: original.timestamp,
                ),
            )
        }
    }

    // pickedImage is a fresh photo picker result to copy in; otherwise category.imageUri is kept as is
    // (null when the user removed it). A replaced or removed icon file is deleted afterwards.
    fun saveCategory(
        category: Category,
        pickedImage: Uri?,
    ) {
        val app = getApplication<Application>()
        val previousImage = categories.value.firstOrNull { it.id == category.id }?.imageUri
        viewModelScope.launch {
            val imported = pickedImage?.let { CategoryImageStore.import(app, it) }
            if (pickedImage != null && imported == null) {
                Toast.makeText(app, R.string.category_image_failed, Toast.LENGTH_SHORT).show()
            }
            val imagePath = imported ?: category.imageUri
            val saved = category.copy(imageUri = imagePath)
            if (saved.id == 0L) categoryRepository.addCategory(saved) else categoryRepository.updateCategory(saved)
            if (previousImage != null && previousImage != imagePath) CategoryImageStore.delete(app, previousImage)
        }
    }

    // ids are one type's categories in their new order.
    fun reorderCategories(ids: List<Long>) {
        viewModelScope.launch { categoryRepository.reorderCategories(ids) }
    }

    fun deleteCategory(id: Long) {
        val app = getApplication<Application>()
        val image = categories.value.firstOrNull { it.id == id }?.imageUri
        viewModelScope.launch {
            categoryRepository.deleteCategory(id)
            CategoryImageStore.delete(app, image)
        }
    }

    fun check(context: Context) {
        val repo = SettingsRepository(context)
        isPitchBlackThemeEnabled.value = repo.isPitchBlackThemeEnabled()
        isBlurEnabled.value = repo.isBlurEnabled()
        isHapticsEnabled.value = repo.isHapticsEnabled()
        isDeveloperModeEnabled.value = repo.isDeveloperModeEnabled()
        HapticUtil.isAppHapticsEnabled.value = isHapticsEnabled.value
    }

    fun setPitchBlackTheme(context: Context, enabled: Boolean) {
        SettingsRepository(context).setPitchBlackThemeEnabled(enabled)
        isPitchBlackThemeEnabled.value = enabled
    }

    fun setBlurEnabled(context: Context, enabled: Boolean) {
        SettingsRepository(context).setBlurEnabled(enabled)
        isBlurEnabled.value = enabled
    }

    fun setHapticsEnabled(context: Context, enabled: Boolean) {
        SettingsRepository(context).setHapticsEnabled(enabled)
        isHapticsEnabled.value = enabled
        HapticUtil.isAppHapticsEnabled.value = enabled
    }

    fun setDeveloperModeEnabled(context: Context, enabled: Boolean) {
        SettingsRepository(context).setDeveloperModeEnabled(enabled)
        isDeveloperModeEnabled.value = enabled
    }
}
