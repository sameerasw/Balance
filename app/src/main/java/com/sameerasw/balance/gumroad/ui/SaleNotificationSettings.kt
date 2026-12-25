package com.sameerasw.balance.gumroad.ui

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sameerasw.balance.R
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.gumroad.data.GumroadRepository
import com.sameerasw.balance.gumroad.notifications.SaleChecks
import com.sameerasw.balance.gumroad.notifications.SaleNotifications
import com.sameerasw.balance.gumroad.notifications.SalePush
import com.sameerasw.balance.ui.components.DigitKeypad
import com.sameerasw.balance.ui.components.RollingText
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.core.pickers.SegmentedPicker
import com.sameerasw.balance.ui.core.sheets.BalanceBottomSheet
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil

@Composable
fun SaleNotificationSettings() {
    val context = LocalContext.current
    val settings = remember { SettingsRepository(context) }
    var hasPermission by remember { mutableStateOf(SaleNotifications.hasPermission(context)) }
    var isEnabled by remember { mutableStateOf(settings.isSaleNotificationsEnabled()) }
    var isRecurringEnabled by remember { mutableStateOf(settings.isRecurringSaleNotificationsEnabled()) }
    var checkMinutes by remember { mutableIntStateOf(settings.saleCheckMinutes()) }
    var minimumCents by remember { mutableLongStateOf(settings.saleMinimumCents()) }
    var showMinimum by remember { mutableStateOf(false) }
    val hasPush = remember { SalePush.isAvailable(context) }
    var lastPing by remember { mutableLongStateOf(settings.lastSalePing()) }

    val setEnabled: (Boolean) -> Unit = { enabled ->
        settings.setSaleNotificationsEnabled(enabled)
        isEnabled = enabled
        if (enabled) GumroadRepository.getInstance(context).restartSaleChecks() else SaleChecks.cancel(context)
    }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasPermission = granted
            if (granted) setEnabled(true)
        }
    LifecycleResumeEffect(Unit) {
        hasPermission = SaleNotifications.hasPermission(context)
        lastPing = settings.lastSalePing()
        onPauseOrDispose {}
    }
    val isOn = isEnabled && hasPermission

    RoundedCardContainer {
        IconToggleItem(
            iconRes = R.drawable.rounded_notifications_24,
            title = stringResource(R.string.gumroad_setting_sale_notifications),
            isChecked = isOn,
            onCheckedChange = { enabled ->
                if (enabled && !hasPermission) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else setEnabled(enabled)
            },
        )
        if (isOn) {
            IconToggleItem(
                iconRes = R.drawable.rounded_repeat_24,
                title = stringResource(R.string.gumroad_setting_recurring_notifications),
                isChecked = isRecurringEnabled,
                onCheckedChange = {
                    settings.setRecurringSaleNotificationsEnabled(it)
                    isRecurringEnabled = it
                },
            )
            IconToggleItem(
                iconRes = R.drawable.rounded_attach_money_24,
                title = stringResource(R.string.gumroad_setting_sale_minimum),
                description =
                    if (minimumCents > 0) GumroadFormat.money(minimumCents, "USD") else stringResource(R.string.gumroad_setting_sale_minimum_any),
                showToggle = false,
                onClick = { showMinimum = true },
            )
            val isPushActive = hasPush && lastPing > 0
            if (hasPush) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_bolt_24,
                    title = stringResource(R.string.gumroad_setting_instant),
                    description =
                        if (isPushActive) {
                            stringResource(R.string.gumroad_setting_instant_on, GumroadFormat.dateTime(lastPing))
                        } else {
                            stringResource(R.string.gumroad_setting_instant_waiting)
                        },
                    showToggle = false,
                )
            }
            if (!isPushActive) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_schedule_24,
                    title = stringResource(R.string.gumroad_setting_sale_interval),
                    description = stringResource(R.string.gumroad_setting_minutes, checkMinutes),
                    showToggle = false,
                )
                SegmentedPicker(
                    items = SaleChecks.INTERVALS_MINUTES,
                    selectedItem = checkMinutes,
                    onItemSelected = {
                        settings.setSaleCheckMinutes(it)
                        checkMinutes = it
                        SaleChecks.schedule(context, restart = true)
                    },
                    labelProvider = { FormatUtil.formatCount(it) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }

    if (showMinimum) {
        SaleMinimumSheet(
            initialCents = minimumCents,
            onSave = {
                settings.setSaleMinimumCents(it)
                minimumCents = it
                showMinimum = false
            },
            onDismiss = { showMinimum = false },
        )
    }
}

@Composable
private fun SaleMinimumSheet(
    initialCents: Long,
    onSave: (Long) -> Unit,
    onDismiss: () -> Unit,
) {
    val view = LocalView.current
    var input by remember { mutableStateOf(if (initialCents > 0) FormatUtil.amountToInput(initialCents) else "") }
    val update: (String) -> Unit = { if (FormatUtil.isValidAmountInput(it)) input = it }

    BalanceBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(R.string.gumroad_setting_sale_minimum),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            RollingText(
                text = GumroadFormat.withSymbol(FormatUtil.formatInputForDisplay(input), "USD"),
                style = MaterialTheme.typography.displayMedium.copy(fontFamily = GoogleSansFlexRounded),
                color = MaterialTheme.colorScheme.primary,
                anchorEnd = false,
            )
            DigitKeypad(
                onDigit = { digit -> update(if (input == "0") digit.toString() else input + digit) },
                onDecimal = { update(if (input.isEmpty()) "0." else "$input.") },
                onBackspace = { input = input.dropLast(1) },
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        onSave(0L)
                    },
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(56.dp),
                ) {
                    Text(stringResource(R.string.gumroad_setting_sale_minimum_any))
                }
                Button(
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        onSave(FormatUtil.parseAmountToCents(input) ?: 0L)
                    },
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(56.dp),
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}
