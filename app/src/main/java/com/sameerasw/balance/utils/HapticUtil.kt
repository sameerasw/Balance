package com.sameerasw.balance.utils

import android.content.Context
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.mutableStateOf
import kotlin.math.pow

private const val RAMP_STEP_MS = 20L

object HapticUtil {
    val isAppHapticsEnabled = mutableStateOf(true)

    fun performUIHaptic(view: View) {
        if (!isAppHapticsEnabled.value) return
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun performLightHaptic(view: View) {
        if (!isAppHapticsEnabled.value) return
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    // The faint tick for things passing by while scrolling, like a list's rows.
    fun performScrollTickHaptic(view: View) {
        if (!isAppHapticsEnabled.value) return
        val constant =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                HapticFeedbackConstants.SEGMENT_FREQUENT_TICK
            } else {
                HapticFeedbackConstants.CLOCK_TICK
            }
        view.performHapticFeedback(constant)
    }

    // A short rising rumble that settles into a light tingle, for a transaction just added.
    fun performCreatedHaptic(view: View) {
        if (!isAppHapticsEnabled.value) return
        val vibrator = view.context.getSystemService(VibratorManager::class.java)?.defaultVibrator
        val primitives =
            intArrayOf(
                VibrationEffect.Composition.PRIMITIVE_LOW_TICK,
                VibrationEffect.Composition.PRIMITIVE_TICK,
            )
        if (vibrator == null || !vibrator.areAllPrimitivesSupported(*primitives)) {
            view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
            return
        }
        val effect =
            VibrationEffect
                .startComposition()
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.3f)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.5f, 25)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_LOW_TICK, 0.7f, 25)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.4f, 45)
                .addPrimitive(VibrationEffect.Composition.PRIMITIVE_TICK, 0.25f, 30)
                .compose()
        vibrator.vibrate(effect)
    }

    // Builds up while the toolbar is held, as in Essentials.
    fun startTickRampHaptic(
        context: Context,
        durationMs: Long,
    ) {
        if (!isAppHapticsEnabled.value) return
        val vibrator = context.getSystemService(VibratorManager::class.java)?.defaultVibrator ?: return
        if (!vibrator.hasVibrator()) return
        val effect =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.BAKLAVA && vibrator.areEnvelopeEffectsSupported()) {
                VibrationEffect
                    .BasicEnvelopeBuilder()
                    .setInitialSharpness(0.1f)
                    .addControlPoint(0.08f, 0.2f, (durationMs * 0.35f).toLong())
                    .addControlPoint(0.35f, 0.5f, (durationMs * 0.4f).toLong())
                    .addControlPoint(0.75f, 0.85f, (durationMs * 0.25f).toLong())
                    .addControlPoint(0f, 0.85f, 20L)
                    .build()
            } else if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE)) {
                VibrationEffect
                    .startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_SLOW_RISE, 0.8f)
                    .compose()
            } else {
                val steps = (durationMs / RAMP_STEP_MS).toInt().coerceAtLeast(10)
                val amplitudes = IntArray(steps) { (1 + 79 * ((it + 1f) / steps).pow(1.6f)).toInt() }
                VibrationEffect.createWaveform(LongArray(steps) { RAMP_STEP_MS }, amplitudes, -1)
            }
        runCatching { vibrator.vibrate(effect) }
    }

    fun stopHoldHaptic(context: Context) {
        context.getSystemService(VibratorManager::class.java)?.defaultVibrator?.cancel()
    }

    fun performOpenClickHaptic(context: Context) {
        if (!isAppHapticsEnabled.value) return
        val vibrator = context.getSystemService(VibratorManager::class.java)?.defaultVibrator ?: return
        if (!vibrator.hasVibrator()) return
        vibrator.cancel()
        vibrator.vibrate(
            if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
                VibrationEffect
                    .startComposition()
                    .addPrimitive(VibrationEffect.Composition.PRIMITIVE_CLICK, 1f)
                    .compose()
            } else {
                VibrationEffect.createPredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
            },
        )
    }

    fun performVirtualKeyHaptic(view: View) {
        if (!isAppHapticsEnabled.value) return
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    fun performHeavyHaptic(view: View) {
        if (!isAppHapticsEnabled.value) return
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
    }

    fun performCustomHaptic(
        view: View,
        strength: Float,
    ) {
        if (!isAppHapticsEnabled.value) return

        val vibrator =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vibratorManager =
                    view.context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vibratorManager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                view.context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                if (vibrator.areAllPrimitivesSupported(VibrationEffect.Composition.PRIMITIVE_CLICK)) {
                    val effect =
                        VibrationEffect
                            .startComposition()
                            .addPrimitive(
                                VibrationEffect.Composition.PRIMITIVE_CLICK,
                                strength,
                            ).compose()

                    val attrs =
                        VibrationAttributes.createForUsage(VibrationAttributes.USAGE_TOUCH)
                    vibrator.vibrate(effect, attrs)
                    return
                }
            } catch (_: Exception) {
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val hasAmplitudeControl = vibrator.hasAmplitudeControl()
            if (hasAmplitudeControl) {
                val amplitude = (strength * strength * 255).toInt().coerceIn(1, 255)
                val effect = VibrationEffect.createOneShot(12, amplitude)
                vibrator.vibrate(effect)
            } else {
                if (strength < 0.5f) {
                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                } else {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                }
            }
        } else {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }
}
