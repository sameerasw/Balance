package com.sameerasw.balance.ui.activities

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerasw.balance.R
import com.sameerasw.balance.ui.components.BalanceFloatingToolbar
import com.sameerasw.balance.ui.components.MadebySameeraswCard
import com.sameerasw.balance.ui.components.dialogs.AboutSection
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.core.sheets.HelpBottomSheet
import com.sameerasw.balance.ui.features.ScreenColumn
import com.sameerasw.balance.ui.features.SectionLabel
import com.sameerasw.balance.ui.modifiers.BlurDirection
import com.sameerasw.balance.ui.modifiers.progressiveBlur
import com.sameerasw.balance.ui.theme.BalanceTheme
import com.sameerasw.balance.utils.setupEdgeToEdge
import com.sameerasw.balance.viewmodels.MainViewModel

class SettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupEdgeToEdge()

        setContent {
            val context = LocalContext.current
            val density = LocalDensity.current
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
            val isHapticsEnabled by viewModel.isHapticsEnabled
            val isDeveloperModeEnabled by viewModel.isDeveloperModeEnabled
            var showHelpSheet by remember { mutableStateOf(false) }

            BalanceTheme(pitchBlackTheme = isPitchBlackThemeEnabled) {
                Scaffold(
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ) { _ ->
                    val blurRadius = if (isBlurEnabled) 40f else 0f
                    val statusBarHeightPx =
                        with(density) {
                            WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx()
                        }

                    Box(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .progressiveBlur(
                                    blurRadius = blurRadius,
                                    height = statusBarHeightPx * 1.15f,
                                    direction = BlurDirection.TOP,
                                ),
                    ) {
                        ScreenColumn(
                            modifier =
                                Modifier.progressiveBlur(
                                    blurRadius = blurRadius,
                                    height = with(density) { 150.dp.toPx() },
                                    direction = BlurDirection.BOTTOM,
                                ),
                        ) {
                            SectionLabel(stringResource(R.string.settings_section_general))

                            RoundedCardContainer {
                                IconToggleItem(
                                    iconRes = R.drawable.rounded_vibration_24,
                                    title = stringResource(R.string.setting_haptics_title),
                                    description = stringResource(R.string.setting_haptics_desc),
                                    isChecked = isHapticsEnabled,
                                    onCheckedChange = { viewModel.setHapticsEnabled(context, it) },
                                )
                            }

                            SectionLabel(stringResource(R.string.settings_section_appearance))

                            RoundedCardContainer {
                                IconToggleItem(
                                    iconRes = R.drawable.rounded_palette_24,
                                    title = stringResource(R.string.setting_pitch_black_theme_title),
                                    description = stringResource(R.string.setting_pitch_black_theme_desc),
                                    isChecked = isPitchBlackThemeEnabled,
                                    onCheckedChange = { viewModel.setPitchBlackTheme(context, it) },
                                )
                                IconToggleItem(
                                    iconRes = R.drawable.rounded_blur_on_24,
                                    title = stringResource(R.string.label_use_blur),
                                    description = stringResource(R.string.desc_use_blur),
                                    isChecked = isBlurEnabled,
                                    onCheckedChange = { viewModel.setBlurEnabled(context, it) },
                                )
                            }

                            if (isDeveloperModeEnabled) {
                                SectionLabel(stringResource(R.string.settings_section_developer_options))

                                RoundedCardContainer {
                                    IconToggleItem(
                                        iconRes = R.drawable.rounded_info_24,
                                        title = stringResource(R.string.developer_options_empty_shrug),
                                        showToggle = false,
                                    )
                                }
                            }

                            MadebySameeraswCard()

                            RoundedCardContainer {
                                AboutSection(
                                    onAvatarLongClick = {
                                        val newState = !isDeveloperModeEnabled
                                        viewModel.setDeveloperModeEnabled(context, newState)
                                        Toast
                                            .makeText(
                                                context,
                                                if (newState) {
                                                    R.string.developer_options_enabled_toast
                                                } else {
                                                    R.string.developer_options_disabled_toast
                                                },
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                    },
                                )
                            }
                        }

                        BalanceFloatingToolbar(
                            title = stringResource(R.string.settings_title),
                            onBackClick = { finish() },
                            onHelpClick = { showHelpSheet = true },
                            modifier =
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .zIndex(1f),
                        )

                        if (showHelpSheet) {
                            HelpBottomSheet(onDismissRequest = { showHelpSheet = false })
                        }
                    }
                }
            }
        }
    }
}
