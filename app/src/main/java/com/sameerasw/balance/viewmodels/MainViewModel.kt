package com.sameerasw.balance.viewmodels

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.utils.HapticUtil

class MainViewModel : ViewModel() {
    val isPitchBlackThemeEnabled = mutableStateOf(false)
    val isBlurEnabled = mutableStateOf(true)
    val isHapticsEnabled = mutableStateOf(true)
    val isDeveloperModeEnabled = mutableStateOf(false)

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
