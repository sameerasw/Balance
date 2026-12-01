package com.sameerasw.balance.utils

import android.content.Context
import androidx.biometric.BiometricManager.Authenticators
import androidx.biometric.BiometricPrompt
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.sameerasw.balance.R
import com.sameerasw.balance.data.repository.SettingsRepository

// Locks the app behind the fingerprint, face or screen lock whenever it leaves the screen.
object AppLock {
    // Starts locked when the lock is on; cleared by a successful unlock.
    val isLocked = mutableStateOf(false)

    fun init(context: Context) {
        val settings = SettingsRepository(context)
        isLocked.value = settings.isAppLockEnabled()
        // The whole app going to the background locks it; moving between its own screens doesn't.
        ProcessLifecycleOwner.get().lifecycle.addObserver(
            object : DefaultLifecycleObserver {
                override fun onStop(owner: LifecycleOwner) {
                    if (settings.isAppLockEnabled()) isLocked.value = true
                }
            },
        )
    }

    fun authenticate(
        activity: FragmentActivity,
        onSuccess: () -> Unit,
    ) {
        val prompt =
            BiometricPrompt(
                activity,
                ContextCompat.getMainExecutor(activity),
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        onSuccess()
                    }
                },
            )
        val info =
            BiometricPrompt.PromptInfo
                .Builder()
                .setTitle(activity.getString(R.string.app_lock_prompt_title))
                // Falls back to the device PIN, pattern or password when biometrics aren't set up.
                .setAllowedAuthenticators(Authenticators.BIOMETRIC_STRONG or Authenticators.DEVICE_CREDENTIAL)
                .build()
        prompt.authenticate(info)
    }

    fun unlock(activity: FragmentActivity) = authenticate(activity) { isLocked.value = false }
}
