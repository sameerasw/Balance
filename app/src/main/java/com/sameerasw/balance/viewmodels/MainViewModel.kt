package com.sameerasw.balance.viewmodels

import android.content.Context
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.utils.HapticUtil
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId

class MainViewModel : ViewModel() {
    val isPitchBlackThemeEnabled = mutableStateOf(false)
    val isBlurEnabled = mutableStateOf(true)
    val isHapticsEnabled = mutableStateOf(true)
    val isDeveloperModeEnabled = mutableStateOf(false)

    val transactions = mutableStateListOf<Transaction>()

    val balanceCents = derivedStateOf { transactions.sumOf { it.signedAmountCents } }

    private val currentMonthTransactions =
        derivedStateOf {
            val month = YearMonth.now()
            val zone = ZoneId.systemDefault()
            transactions.filter { YearMonth.from(Instant.ofEpochMilli(it.timestamp).atZone(zone)) == month }
        }

    val monthInCents =
        derivedStateOf {
            currentMonthTransactions.value.filter { it.type == TransactionType.DEPOSIT }.sumOf { it.amountCents }
        }

    val monthOutCents =
        derivedStateOf {
            currentMonthTransactions.value.filter { it.type == TransactionType.WITHDRAWAL }.sumOf { it.amountCents }
        }

    fun addTransaction(
        type: TransactionType,
        amountCents: Long,
        note: String,
    ) {
        val now = System.currentTimeMillis()
        transactions.add(
            0,
            Transaction(
                id = now,
                type = type,
                amountCents = amountCents,
                note = note,
                timestamp = now,
            ),
        )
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
