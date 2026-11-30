package com.sameerasw.balance.ui.features

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.sameerasw.balance.R
import com.sameerasw.balance.ui.components.MadebySameeraswCard
import com.sameerasw.balance.ui.components.PullTitleHeader
import com.sameerasw.balance.ui.components.dialogs.AboutSection
import com.sameerasw.balance.ui.components.rememberPullTitleHeaderState
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.core.sheets.HelpBottomSheet
import com.sameerasw.balance.viewmodels.MainViewModel

@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val headerState = rememberPullTitleHeaderState()

    val isPitchBlackThemeEnabled by viewModel.isPitchBlackThemeEnabled
    val isBlurEnabled by viewModel.isBlurEnabled
    val isHapticsEnabled by viewModel.isHapticsEnabled
    val isDeveloperModeEnabled by viewModel.isDeveloperModeEnabled
    var showHelpSheet by remember { mutableStateOf(false) }

    ScreenColumn(
        modifier = modifier,
        nestedScrollConnection = headerState.nestedScrollConnection,
    ) {
        PullTitleHeader(
            title = stringResource(R.string.settings_title),
            state = headerState,
        )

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

        SectionLabel(stringResource(R.string.settings_section_support))

        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_help_24,
                title = stringResource(R.string.help_guides_title),
                showToggle = false,
                onClick = { showHelpSheet = true },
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

    if (showHelpSheet) {
        HelpBottomSheet(onDismissRequest = { showHelpSheet = false })
    }
}
