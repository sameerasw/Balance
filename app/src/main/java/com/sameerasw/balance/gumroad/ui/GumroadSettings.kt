package com.sameerasw.balance.gumroad.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.GumroadViewModel
import com.sameerasw.balance.gumroad.data.GumroadException
import com.sameerasw.balance.gumroad.data.GumroadRepository
import com.sameerasw.balance.gumroad.notifications.SaleNotifications
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.core.sheets.EditFieldBottomSheet
import com.sameerasw.balance.ui.core.sheets.FieldInputType
import com.sameerasw.balance.ui.features.SectionLabel
import com.sameerasw.balance.ui.features.SettingsPage
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

@Composable
fun GumroadSettings(
    isDeveloperModeEnabled: Boolean,
    modifier: Modifier = Modifier,
    viewModel: GumroadViewModel = viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val repository = remember { GumroadRepository.getInstance(context) }
    val isConnected by repository.observeConnected().collectAsState(initial = repository.isConnected)
    val isGroupedByMonth by repository.isGroupedByMonth.collectAsState()
    val startDate by repository.startDate.collectAsState()
    var showStartDate by remember { mutableStateOf(false) }
    var showDisconnect by remember { mutableStateOf(false) }
    if (!isConnected) {
        ConnectPage(isConnecting = viewModel.isConnecting, error = viewModel.connectError, onConnect = viewModel::connect)
        return
    }

    val changeStartDate: (LocalDate?) -> Unit = { date ->
        repository.setStartDate(date)
        scope.launch {
            try {
                repository.sync(full = true)
            } catch (_: GumroadException) {
            }
        }
    }

    SettingsPage(title = stringResource(R.string.gumroad), modifier = modifier) {
        SectionLabel(stringResource(R.string.gumroad_tab_payouts))
        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_calendar_today_24,
                title = stringResource(R.string.gumroad_setting_group_by_month),
                isChecked = isGroupedByMonth,
                onCheckedChange = repository::setGroupedByMonth,
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_history_24,
                title = stringResource(R.string.gumroad_setting_start_date),
                description =
                    startDate
                        ?.let { GumroadFormat.date(it.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()) }
                        ?: stringResource(R.string.gumroad_setting_start_date_all),
                showToggle = false,
                onClick = { showStartDate = true },
            )
        }

        SectionLabel(stringResource(R.string.gumroad_setting_notifications))
        SaleNotificationSettings()

        ProductsSection(viewModel)

        SectionLabel(stringResource(R.string.gumroad_setting_account))
        RoundedCardContainer {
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
                    iconRes = R.drawable.ic_gumroad_glyph,
                    title = stringResource(R.string.developer_test_sale_notification),
                    showToggle = false,
                    onClick = { SaleNotifications.postTest(context) },
                )
            }
        }
    }

    if (showStartDate) {
        EditFieldBottomSheet(
            title = stringResource(R.string.gumroad_setting_start_date),
            initialValue = startDate?.toString().orEmpty(),
            defaultValue = "",
            inputType = FieldInputType.DATE,
            onSave = { value -> runCatching { LocalDate.parse(value) }.onSuccess(changeStartDate) },
            onResetToDefault = { changeStartDate(null) },
            onDismissRequest = { showStartDate = false },
        )
    }
    if (showDisconnect) {
        ConfirmDialog(
            title = stringResource(R.string.gumroad_disconnect_title),
            text = stringResource(R.string.gumroad_disconnect_desc),
            confirmLabel = stringResource(R.string.gumroad_disconnect),
            onConfirm = {
                showDisconnect = false
                scope.launch { repository.disconnect() }
            },
            onDismiss = { showDisconnect = false },
        )
    }
}
