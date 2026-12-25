package com.sameerasw.balance.ui.features

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.fragment.app.FragmentActivity
import com.sameerasw.balance.R
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.sheets.WidgetPagesSheet
import com.sameerasw.balance.utils.AppLock
import com.sameerasw.balance.viewmodels.MainViewModel

@Composable
fun AppSettings(
    viewModel: MainViewModel,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val settings = remember { SettingsRepository(context) }
    val isPitchBlackThemeEnabled by viewModel.isPitchBlackThemeEnabled
    val isBlurEnabled by viewModel.isBlurEnabled
    val isHapticsEnabled by viewModel.isHapticsEnabled
    val isDeveloperModeEnabled by viewModel.isDeveloperModeEnabled
    var showWidgetPages by remember { mutableStateOf(false) }
    var isAppLockEnabled by remember { mutableStateOf(settings.isAppLockEnabled()) }

    SettingsPage(title = stringResource(R.string.settings_tab_app), modifier = modifier) {
        SectionLabel(stringResource(R.string.settings_section_general))

        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_lock_24,
                title = stringResource(R.string.app_lock_title),
                isChecked = isAppLockEnabled,
                onCheckedChange = { enabled ->
                    // Turning it on or off needs an unlock, so someone else can't just switch it off.
                    val activity = context as? FragmentActivity ?: return@IconToggleItem
                    AppLock.authenticate(activity) {
                        settings.setAppLockEnabled(enabled)
                        isAppLockEnabled = enabled
                    }
                },
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_vibration_24,
                title = stringResource(R.string.setting_haptics_title),
                isChecked = isHapticsEnabled,
                onCheckedChange = { viewModel.setHapticsEnabled(context, it) },
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_widgets_24,
                title = stringResource(R.string.widget_pages_title),
                showToggle = false,
                onClick = { showWidgetPages = true },
            )
        }

        SectionLabel(stringResource(R.string.settings_section_appearance))

        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_palette_24,
                title = stringResource(R.string.setting_pitch_black_theme_title),
                isChecked = isPitchBlackThemeEnabled,
                onCheckedChange = { viewModel.setPitchBlackTheme(context, it) },
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_blur_on_24,
                title = stringResource(R.string.label_use_blur),
                isChecked = isBlurEnabled,
                onCheckedChange = { viewModel.setBlurEnabled(context, it) },
            )
        }

        if (isDeveloperModeEnabled) {
            SectionLabel(stringResource(R.string.settings_section_developer_options))

            RoundedCardContainer {
                IconToggleItem(
                    iconRes = R.drawable.rounded_app_registration_24,
                    title = stringResource(R.string.settings_section_developer_options),
                    isChecked = true,
                    onCheckedChange = { viewModel.setDeveloperModeEnabled(context, it) },
                )
            }
        }
    }

    if (showWidgetPages) {
        WidgetPagesSheet(
            pages = remember { settings.widgetPages() },
            onChange = viewModel::setWidgetPages,
            onDismissRequest = { showWidgetPages = false },
        )
    }
}
