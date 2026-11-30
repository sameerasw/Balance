package com.sameerasw.balance.viewmodels

import android.app.Application
import android.content.Context
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.data.repository.TransactionRepository
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionDraft
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.utils.HapticUtil
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.launch

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val transactionRepository = TransactionRepository(application)

    val isPitchBlackThemeEnabled = mutableStateOf(false)
    val isBlurEnabled = mutableStateOf(true)
    val isHapticsEnabled = mutableStateOf(true)
    val isDeveloperModeEnabled = mutableStateOf(false)

    val transactions = mutableStateOf<List<Transaction>>(emptyList())

    val balanceCents = derivedStateOf { transactions.value.sumOf { it.signedAmountCents } }

    private val currentMonthTransactions =
        derivedStateOf {
            val month = YearMonth.now()
            val zone = ZoneId.systemDefault()
            transactions.value.filter { YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone)) == month }
        }

    val monthInCents =
        derivedStateOf {
            currentMonthTransactions.value.filter { it.type == TransactionType.DEPOSIT }.sumOf { it.amountCents }
        }

    val monthOutCents =
        derivedStateOf {
            currentMonthTransactions.value.filter { it.type == TransactionType.WITHDRAWAL }.sumOf { it.amountCents }
        }

    val draft = mutableStateOf<TransactionDraft?>(null)

    // Set once a draft is saved; the draft is dropped in the same update that delivers the saved
    // row, so the totals never count it twice or flick back while Room is writing.
    private var isDraftCommitted = false

    val projectedBalanceCents = derivedStateOf { balanceCents.value + (draft.value?.signedAmountCents ?: 0) }

    val projectedMonthInCents =
        derivedStateOf {
            monthInCents.value + (draft.value?.takeIf { it.type == TransactionType.DEPOSIT }?.amountCents ?: 0)
        }

    val projectedMonthOutCents =
        derivedStateOf {
            monthOutCents.value + (draft.value?.takeIf { it.type == TransactionType.WITHDRAWAL }?.amountCents ?: 0)
        }

    init {
        viewModelScope.launch {
            transactionRepository.observeTransactions().collect {
                transactions.value = it
                if (isDraftCommitted) {
                    draft.value = null
                    isDraftCommitted = false
                }
            }
        }
    }

    fun updateDraft(newDraft: TransactionDraft?) {
        if (!isDraftCommitted) draft.value = newDraft
    }

    fun clearDraft() {
        if (!isDraftCommitted) draft.value = null
    }

    fun addTransaction(
        type: TransactionType,
        amountCents: Long,
        note: String,
    ) {
        if (draft.value != null) isDraftCommitted = true
        viewModelScope.launch {
            transactionRepository.addTransaction(type, amountCents, note)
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
