package com.sameerasw.balance.viewmodels

import android.app.Application
import android.content.Context
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sameerasw.balance.R
import com.sameerasw.balance.data.repository.CategoryRepository
import com.sameerasw.balance.data.repository.RecurringTransactionRepository
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.data.repository.TransactionRepository
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.MonthSummary
import com.sameerasw.balance.domain.model.RecurringTransaction
import com.sameerasw.balance.domain.model.RepeatFrequency
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionDraft
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.utils.CategoryImageStore
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil
import com.sameerasw.balance.widget.SummaryWidget
import com.sameerasw.balance.widget.WidgetPages
import com.sameerasw.balance.widget.Widgets
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val transactionRepository = TransactionRepository(application)
    private val categoryRepository = CategoryRepository(application)
    private val recurringRepository = RecurringTransactionRepository(application)

    val isPitchBlackThemeEnabled = mutableStateOf(false)
    val isBlurEnabled = mutableStateOf(true)
    val isHapticsEnabled = mutableStateOf(true)
    val isDeveloperModeEnabled = mutableStateOf(false)
    val isShowTimeEnabled = mutableStateOf(true)

    val transactions = mutableStateOf<List<Transaction>>(emptyList())

    val categories = mutableStateOf<List<Category>>(emptyList())

    val recurringRules = mutableStateOf<List<RecurringTransaction>>(emptyList())

    // Refreshed whenever a screen resumes, so suggestions come and go as days pass.
    private val nowMillis = mutableStateOf(System.currentTimeMillis())

    // Repeating occurrences due within the next 3 days, or already due but not confirmed. Shown as
    // suggestions; they don't count towards any total until confirmed.
    val suggestedOccurrences =
        derivedStateOf {
            val horizon = nowMillis.value + SUGGESTION_WINDOW_MS
            recurringRules.value.filter { !it.isStopped && it.nextDueAt <= horizon }
        }

    // False until the first load from Room, so screens can wait instead of laying out an empty list first.
    val areCategoriesLoaded = mutableStateOf(false)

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

    // Per-month totals and end-of-month balances, oldest first, with the same live preview as the
    // balance: an edited transaction is swapped for its draft, and a new draft counts as made now.
    // The current month is always included so it has a row even before anything is added.
    val monthSummaries =
        derivedStateOf {
            val zone = ZoneId.systemDefault()
            fun monthOf(timestamp: Long) = YearMonth.from(Instant.ofEpochMilli(timestamp).atZone(zone))

            val editing = editingTransaction.value
            val pending = draft.value
            val entries =
                transactions.value
                    .filter { it.id != editing?.id }
                    .map { Triple(monthOf(it.timestamp), it.type, it.amountCents) }
                    .toMutableList()
            if (pending != null) {
                entries += Triple(editing?.let { monthOf(it.timestamp) } ?: YearMonth.now(), pending.type, pending.amountCents)
            }

            val byMonth = entries.groupBy { it.first }
            val months = (byMonth.keys + YearMonth.now()).sorted()
            var running = 0L
            months.map { month ->
                val monthEntries = byMonth[month].orEmpty()
                val inCents = monthEntries.filter { it.second == TransactionType.DEPOSIT }.sumOf { it.third }
                val outCents = monthEntries.filter { it.second == TransactionType.WITHDRAWAL }.sumOf { it.third }
                running += inCents - outCents
                MonthSummary(month, inCents, outCents, running)
            }
        }

    init {
        viewModelScope.launch {
            recurringRepository.stopDuplicateRules()
            recurringRepository.observeRules().collect {
                recurringRules.value = it
                launch { SummaryWidget().updateAll(getApplication()) }
            }
        }
        viewModelScope.launch {
            categoryRepository.observeCategories().collect {
                categories.value = it
                areCategoriesLoaded.value = true
            }
        }
        viewModelScope.launch {
            transactionRepository.observeTransactions().collect {
                transactions.value = it
                // Keeps the home screen widgets in step with every change.
                launch { Widgets.updateAll(getApplication()) }
                if (isDraftCommitted) {
                    draft.value = null
                    editingTransaction.value = null
                    isDraftCommitted = false
                }
            }
        }
    }

    // Saved balance right after this transaction, using the list's order (time, then id) for ties.
    fun balanceAfter(transaction: Transaction): Long =
        transactions.value
            .filter { it.timestamp < transaction.timestamp || (it.timestamp == transaction.timestamp && it.id <= transaction.id) }
            .sumOf { it.signedAmountCents }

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
        repeat: RepeatFrequency? = null,
    ) {
        val at = timestamp ?: System.currentTimeMillis()
        val isDue = at <= System.currentTimeMillis()
        // The entered transaction is recorded now unless its date is still ahead. A repeat only adds a
        // schedule: later occurrences show up as suggestions and count once confirmed.
        if (isDue) {
            if (draft.value != null) isDraftCommitted = true
        } else if (repeat != null) {
            draft.value = null
        }
        viewModelScope.launch {
            if (isDue || repeat == null) {
                transactionRepository.addTransaction(
                    type = type,
                    amountCents = amountCents,
                    note = note,
                    categoryId = categoryId,
                    timestamp = at,
                )
            }
            if (repeat != null) {
                recurringRepository.addRule(
                    RecurringTransaction(
                        id = 0,
                        type = type,
                        amountCents = amountCents,
                        note = note,
                        categoryId = categoryId,
                        frequency = repeat,
                        startAt = at,
                        occurrencesCreated = if (isDue) 1 else 0,
                    ),
                )
            }
        }
    }

    // Records a suggested occurrence as a real transaction at its scheduled time.
    fun confirmRecurring(rule: RecurringTransaction) {
        viewModelScope.launch { recurringRepository.confirmNext(rule) }
    }

    fun skipRecurring(rule: RecurringTransaction) {
        viewModelScope.launch { recurringRepository.skipNext(rule) }
    }

    // Home shows only repeating transactions while this is on, grouped by subscriptionFrequency's periods.
    var isSubscriptionsView by mutableStateOf(false)
    var subscriptionFrequency by mutableStateOf(RepeatFrequency.MONTHLY)

    // Null when not searching; the chat shows only matches while it's set.
    var searchQuery by mutableStateOf<String?>(null)

    // The last deleted transaction, kept while its undo chip is showing.
    var recentlyDeleted by mutableStateOf<Transaction?>(null)
        private set

    fun deleteTransaction(transaction: Transaction) {
        recentlyDeleted = transaction
        viewModelScope.launch { transactionRepository.deleteTransaction(transaction.id) }
    }

    fun undoDelete() {
        val transaction = recentlyDeleted ?: return
        recentlyDeleted = null
        viewModelScope.launch { transactionRepository.restoreTransaction(transaction) }
    }

    fun dismissUndo() {
        recentlyDeleted = null
    }

    // Stops a rule; transactions it already added stay.
    fun stopRecurringRule(id: Long) {
        viewModelScope.launch { recurringRepository.stopRule(id) }
    }

    // An edited suggestion renews its schedule: the edited values and time become the next occurrence,
    // and later ones follow from there. Choosing no repeat just stops it.
    fun renewRecurring(
        rule: RecurringTransaction,
        type: TransactionType,
        amountCents: Long,
        note: String,
        categoryId: Long?,
        timestamp: Long?,
        repeat: RepeatFrequency?,
    ) {
        viewModelScope.launch {
            if (repeat == null) {
                recurringRepository.stopRule(rule.id)
            } else {
                recurringRepository.renewRule(
                    old = rule,
                    renewed =
                        rule.copy(
                            type = type,
                            amountCents = amountCents,
                            note = note,
                            categoryId = categoryId,
                            frequency = repeat,
                            startAt = timestamp ?: rule.nextDueAt,
                            occurrencesCreated = 0,
                        ),
                )
            }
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
        repeat: RepeatFrequency? = null,
    ) {
        isDraftCommitted = true
        val at = timestamp ?: original.timestamp
        viewModelScope.launch {
            transactionRepository.updateTransaction(
                original.copy(
                    type = type,
                    amountCents = amountCents,
                    note = note,
                    categoryId = categoryId,
                    timestamp = at,
                    payoutKey = original.payoutKey.takeIf { type == TransactionType.DEPOSIT },
                ),
            )
            // This transaction is the first occurrence; later ones show up as suggestions.
            if (repeat != null) {
                recurringRepository.addRule(
                    RecurringTransaction(
                        id = 0,
                        type = type,
                        amountCents = amountCents,
                        note = note,
                        categoryId = categoryId,
                        frequency = repeat,
                        startAt = at,
                        occurrencesCreated = 1,
                    ),
                )
            }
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

    fun setWidgetPages(pages: WidgetPages) {
        SettingsRepository(getApplication()).setWidgetPages(pages)
        viewModelScope.launch { SummaryWidget().updateAll(getApplication()) }
    }

    fun check(context: Context) {
        nowMillis.value = System.currentTimeMillis()
        FormatUtil.refreshDeviceFormat(context)
        val repo = SettingsRepository(context)
        isPitchBlackThemeEnabled.value = repo.isPitchBlackThemeEnabled()
        isBlurEnabled.value = repo.isBlurEnabled()
        isHapticsEnabled.value = repo.isHapticsEnabled()
        isDeveloperModeEnabled.value = repo.isDeveloperModeEnabled()
        isShowTimeEnabled.value = repo.isShowTimeEnabled()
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

    fun setShowTimeEnabled(context: Context, enabled: Boolean) {
        SettingsRepository(context).setShowTimeEnabled(enabled)
        isShowTimeEnabled.value = enabled
    }

    fun setDeveloperModeEnabled(context: Context, enabled: Boolean) {
        SettingsRepository(context).setDeveloperModeEnabled(enabled)
        isDeveloperModeEnabled.value = enabled
    }
}

private const val SUGGESTION_WINDOW_MS = 3L * 24 * 60 * 60 * 1000
