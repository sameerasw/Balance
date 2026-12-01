package com.sameerasw.balance.ui.activities

import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerasw.balance.ui.components.BlurredScreen
import com.sameerasw.balance.ui.features.SettingsScreen
import com.sameerasw.balance.ui.theme.BalanceTheme
import com.sameerasw.balance.utils.setupEdgeToEdge
import com.sameerasw.balance.viewmodels.MainViewModel

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val viewModel: MainViewModel = viewModel()

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner) {
                val observer =
                    LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) viewModel.check(context)
                    }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val isPitchBlackThemeEnabled by viewModel.isPitchBlackThemeEnabled
            val isBlurEnabled by viewModel.isBlurEnabled

            BalanceTheme(pitchBlackTheme = isPitchBlackThemeEnabled) {
                BlurredScreen(isBlurEnabled = isBlurEnabled) { scrollContentModifier ->
                    SettingsScreen(viewModel = viewModel, modifier = scrollContentModifier)
                }
            }
        }
    }
}
