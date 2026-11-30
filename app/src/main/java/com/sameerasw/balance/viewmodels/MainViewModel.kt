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

    init {
        viewModelScope.launch {
            transactionRepository.observeTransactions().collect { transactions.value = it }
        }
    }

    fun addTransaction(
        type: TransactionType,
        amountCents: Long,
        note: String,
    ) {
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
