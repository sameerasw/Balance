package com.sameerasw.balance.ui.activities

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerasw.balance.ui.components.BlurredScreen
import com.sameerasw.balance.ui.features.SettingsDetail
import com.sameerasw.balance.ui.features.SettingsDetailScreen
import com.sameerasw.balance.ui.features.SettingsScreen
import com.sameerasw.balance.ui.features.SettingsTab
import com.sameerasw.balance.ui.theme.BalanceTheme
import com.sameerasw.balance.utils.setupEdgeToEdge
import com.sameerasw.balance.viewmodels.MainViewModel

class SettingsActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge()
        val initialTab = SettingsTab.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_TAB) } ?: SettingsTab.BALANCE
        val detail = SettingsDetail.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_DETAIL) }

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
                    if (detail != null) {
                        SettingsDetailScreen(detail = detail, viewModel = viewModel, modifier = scrollContentModifier)
                    } else {
                        SettingsScreen(viewModel = viewModel, initialTab = initialTab, modifier = scrollContentModifier)
                    }
                }
            }
        }
    }

    companion object {
        private const val EXTRA_TAB = "tab"
        private const val EXTRA_DETAIL = "detail"

        fun intent(
            context: Context,
            tab: SettingsTab,
        ): Intent = Intent(context, SettingsActivity::class.java).putExtra(EXTRA_TAB, tab.name)

        fun detailIntent(
            context: Context,
            detail: SettingsDetail,
        ): Intent = Intent(context, SettingsActivity::class.java).putExtra(EXTRA_DETAIL, detail.name)
    }
}
