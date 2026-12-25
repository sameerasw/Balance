package com.sameerasw.balance.coffee.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerasw.balance.R
import com.sameerasw.balance.coffee.CoffeeViewModel
import com.sameerasw.balance.coffee.notifications.CoffeeChecks
import com.sameerasw.balance.coffee.notifications.CoffeeNotifications
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.gumroad.ui.ConfirmDialog
import com.sameerasw.balance.gumroad.ui.TokenForm
import com.sameerasw.balance.ui.components.NotificationToggle
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.core.sheets.BalanceBottomSheet
import com.sameerasw.balance.ui.features.SectionLabel

@Composable
fun CoffeeSettings(
    isDeveloperModeEnabled: Boolean,
    viewModel: CoffeeViewModel = viewModel(),
) {
    val context = LocalContext.current
    val settings = remember { SettingsRepository(context) }
    val past by viewModel.past.collectAsState()
    var showImport by remember { mutableStateOf(false) }
    var showDisconnect by remember { mutableStateOf(false) }

    if (!viewModel.isConnected) {
        TokenForm(
            labelRes = R.string.coffee_key_label,
            helpRes = R.string.coffee_key_help,
            isConnecting = viewModel.isLoading,
            error = viewModel.error,
            onConnect = viewModel::connect,
        )
        return
    }

    SectionLabel(stringResource(R.string.gumroad_setting_notifications))
    NotificationToggle(
        titleRes = R.string.coffee_channel,
        isInitiallyEnabled = settings.isCoffeeNotificationsEnabled(),
        onEnabledChange = {
            settings.setCoffeeNotificationsEnabled(it)
            CoffeeChecks.schedule(context)
        },
    )

    SectionLabel(stringResource(R.string.gumroad_setting_account))
    RoundedCardContainer {
        IconToggleItem(
            iconRes = R.drawable.rounded_history_24,
            title = stringResource(R.string.coffee_import),
            description = if (past.isEmpty()) null else pluralStringResource(R.plurals.coffee_import_count, past.size, past.size),
            showToggle = false,
            onClick = { showImport = true },
        )
        IconToggleItem(
            iconRes = R.drawable.rounded_delete_24,
            title = stringResource(R.string.gumroad_disconnect),
            showToggle = false,
            onClick = { showDisconnect = true },
        )
    }

    if (isDeveloperModeEnabled) {
        SectionLabel(stringResource(R.string.settings_section_developer_options))
        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_local_cafe_24,
                title = stringResource(R.string.developer_test_coffee_notification),
                showToggle = false,
                onClick = { CoffeeNotifications.postTest(context) },
            )
        }
    }

    if (showImport) {
        BalanceBottomSheet(onDismissRequest = { showImport = false }) {
            Column(
                modifier =
                    Modifier
                        .padding(horizontal = 24.dp, vertical = 16.dp)
                        .imePadding(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                TokenForm(
                    labelRes = R.string.gumroad_token_label,
                    helpRes = R.string.coffee_import_help,
                    isConnecting = viewModel.isImporting,
                    error = viewModel.importError,
                    onConnect = { token -> viewModel.importPast(token) { showImport = false } },
                    buttonRes = R.string.coffee_import_action,
                )
            }
        }
    }

    if (showDisconnect) {
        ConfirmDialog(
            title = stringResource(R.string.coffee_disconnect_title),
            text = stringResource(R.string.coffee_disconnect_desc),
            confirmLabel = stringResource(R.string.gumroad_disconnect),
            onConfirm = {
                showDisconnect = false
                viewModel.disconnect()
            },
            onDismiss = { showDisconnect = false },
        )
    }
}
