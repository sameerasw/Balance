package com.sameerasw.balance.ui.features

import android.Manifest
import com.sameerasw.balance.utils.HapticUtil
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.Alignment
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.clickable
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.sameerasw.balance.R
import com.sameerasw.balance.data.backup.BackupManager
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.notifications.SaleNotifications
import com.sameerasw.balance.gumroad.ui.GumroadSettings
import com.sameerasw.balance.reminders.DailyReminder
import com.sameerasw.balance.sms.SmsBank
import com.sameerasw.balance.sms.SmsMonitorService
import com.sameerasw.balance.ui.components.MadebySameeraswCard
import com.sameerasw.balance.ui.components.PullTitleHeader
import com.sameerasw.balance.ui.components.TimePickerCard
import com.sameerasw.balance.ui.components.dialogs.AboutSection
import com.sameerasw.balance.ui.components.rememberPullTitleHeaderState
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.core.sheets.HelpBottomSheet
import com.sameerasw.balance.ui.core.sheets.PermissionItem
import com.sameerasw.balance.ui.core.sheets.PermissionsBottomSheet
import com.sameerasw.balance.ui.sheets.CategorySheet
import com.sameerasw.balance.utils.AppLock
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.viewmodels.MainViewModel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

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
    val isShowTimeEnabled by viewModel.isShowTimeEnabled
    var showHelpSheet by remember { mutableStateOf(false) }
    val categories by viewModel.categories
    val allRecurringRules by viewModel.recurringRules
    val recurringRules = allRecurringRules.filterNot { it.isStopped }
    var categorySheet by remember { mutableStateOf<CategorySheetTarget?>(null) }
    val scope = rememberCoroutineScope()
    val settings = remember { SettingsRepository(context) }
    var isReminderEnabled by remember { mutableStateOf(settings.isReminderEnabled()) }
    var reminderMinutes by remember { mutableIntStateOf(settings.reminderMinutes()) }
    var showReminderTime by remember { mutableStateOf(false) }
    var isAppLockEnabled by remember { mutableStateOf(settings.isAppLockEnabled()) }
    var isSmsMonitorEnabled by remember { mutableStateOf(settings.isSmsMonitorEnabled()) }
    var enabledSmsBanks by remember { mutableStateOf(settings.enabledSmsBanks()) }
    var hasNotificationAccess by remember { mutableStateOf(SmsMonitorService.isPermissionGranted(context)) }
    var showSmsPermissionSheet by remember { mutableStateOf(false) }
    LifecycleResumeEffect(Unit) {
        hasNotificationAccess = SmsMonitorService.isPermissionGranted(context)
        if (hasNotificationAccess && showSmsPermissionSheet) {
            showSmsPermissionSheet = false
            settings.setSmsMonitorEnabled(true)
            isSmsMonitorEnabled = true
        }
        onPauseOrDispose {}
    }
    val setReminderEnabled: (Boolean) -> Unit = { enabled ->
        settings.setReminderEnabled(enabled)
        isReminderEnabled = enabled
        DailyReminder.schedule(context)
    }
    val notificationPermission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) setReminderEnabled(true)
        }
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    val backupResult: (Result<BackupManager.Counts>, Int) -> Unit = { result, successRes ->
        val message =
            result.fold(
                onSuccess = { counts -> context.getString(successRes, counts.transactions, counts.categories) },
                onFailure = { context.getString(R.string.backup_failed) },
            )
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }
    val exportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
            if (uri != null) {
                scope.launch { backupResult(runCatching { BackupManager.export(context, uri) }, R.string.backup_done) }
            }
        }
    val importLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) pendingRestore = uri
        }

    // Wait for the type lists so the screen doesn't lay out without them and then jump down.
    val areCategoriesLoaded by viewModel.areCategoriesLoaded
    AnimatedVisibility(visible = areCategoriesLoaded, enter = fadeIn()) {
        ScreenColumn(
            modifier = modifier,
            nestedScrollConnection = headerState.nestedScrollConnection,
        ) {
            PullTitleHeader(
                title = stringResource(R.string.settings_title),
                state = headerState,
            )

            TransactionType.entries.forEach { type ->
                SectionLabel(stringResource(type.sectionTitleRes()))
                CategoryList(
                    categories = categories.filter { it.type == type },
                    onCategoryClick = { categorySheet = CategorySheetTarget(it, it.type) },
                    onAddClick = { categorySheet = CategorySheetTarget(null, type) },
                    onReorder = viewModel::reorderCategories,
                )
            }

            if (recurringRules.isNotEmpty()) {
                SectionLabel(stringResource(R.string.settings_section_repeating))
                RecurringList(
                    rules = recurringRules,
                    categories = categories,
                    onStop = viewModel::stopRecurringRule,
                )
            }

            SectionLabel(stringResource(R.string.settings_section_backup))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(SplitButtonDefaults.Spacing),
            ) {
                SplitButtonDefaults.LeadingButton(
                    onClick = {
                        val date = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE)
                        exportLauncher.launch("balance-backup-$date.json")
                    },
                    shapes = SplitButtonDefaults.leadingButtonShapesFor(BACKUP_BUTTON_HEIGHT),
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(BACKUP_BUTTON_HEIGHT),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_save_24),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.backup_export_title))
                }
                SplitButtonDefaults.TrailingButton(
                    onClick = { importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain")) },
                    shapes = SplitButtonDefaults.trailingButtonShapesFor(BACKUP_BUTTON_HEIGHT),
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(BACKUP_BUTTON_HEIGHT),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_download_24),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(R.string.backup_import_title))
                }
            }

            SectionLabel(stringResource(R.string.settings_section_general))

            RoundedCardContainer {
                val reminderTime =
                    FormatUtil.formatTime(
                        context,
                        LocalDate.now().atTime(reminderMinutes / 60, reminderMinutes % 60)
                            .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                    )
                IconToggleItem(
                    iconRes = R.drawable.rounded_notifications_24,
                    title = stringResource(R.string.setting_reminder_title),
                    description = reminderTime,
                    isChecked = isReminderEnabled,
                    onCheckedChange = { enabled ->
                        val granted =
                            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                                PackageManager.PERMISSION_GRANTED
                        if (enabled && !granted) {
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            setReminderEnabled(enabled)
                        }
                    },
                    // Tapping the row (not the switch) picks the time.
                    onClick = { showReminderTime = true },
                )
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
            }

            SectionLabel(stringResource(R.string.sms_monitor_title))

            RoundedCardContainer {
                IconToggleItem(
                    iconRes = R.drawable.rounded_sms_24,
                    title = stringResource(R.string.sms_monitor_title),
                    isChecked = isSmsMonitorEnabled && hasNotificationAccess,
                    onCheckedChange = { enabled ->
                        if (enabled && !hasNotificationAccess) {
                            showSmsPermissionSheet = true
                        } else {
                            settings.setSmsMonitorEnabled(enabled)
                            isSmsMonitorEnabled = enabled
                        }
                    },
                )
                if (isSmsMonitorEnabled && hasNotificationAccess) {
                    SmsBankListCard(
                        enabledBanks = enabledSmsBanks,
                        onToggle = { bank, enabled ->
                            settings.setSmsBankEnabled(bank.id, enabled)
                            enabledSmsBanks = settings.enabledSmsBanks()
                        },
                    )
                }
            }

            GumroadSettings()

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
                IconToggleItem(
                    iconRes = R.drawable.rounded_schedule_24,
                    title = stringResource(R.string.setting_show_time_title),
                    isChecked = isShowTimeEnabled,
                    onCheckedChange = { viewModel.setShowTimeEnabled(context, it) },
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
                        iconRes = R.drawable.rounded_notifications_24,
                        title = stringResource(R.string.developer_test_notification),
                        showToggle = false,
                        onClick = {
                            val granted =
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                                    PackageManager.PERMISSION_GRANTED
                            if (granted) {
                                scope.launch(Dispatchers.IO) { DailyReminder.notify(context, force = true) }
                            } else {
                                notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                    )
                    IconToggleItem(
                        iconRes = R.drawable.ic_gumroad_glyph,
                        title = stringResource(R.string.developer_test_sale_notification),
                        showToggle = false,
                        onClick = { SaleNotifications.postTest(context) },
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
    }

    if (showHelpSheet) {
        HelpBottomSheet(onDismissRequest = { showHelpSheet = false })
    }

    if (showSmsPermissionSheet) {
        PermissionsBottomSheet(
            onDismissRequest = { showSmsPermissionSheet = false },
            featureTitle = stringResource(R.string.sms_monitor_title),
            permissions = listOf(smsPermissionItem(context, hasNotificationAccess)),
        )
    }

    if (showReminderTime) {
        Dialog(onDismissRequest = { showReminderTime = false }) {
            TimePickerCard(
                initialMillis =
                    LocalDate.now().atTime(reminderMinutes / 60, reminderMinutes % 60)
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                onConfirm = { picked ->
                    val time = Instant.ofEpochMilli(picked).atZone(ZoneId.systemDefault())
                    reminderMinutes = time.hour * 60 + time.minute
                    settings.setReminderMinutes(reminderMinutes)
                    DailyReminder.schedule(context)
                    showReminderTime = false
                },
                onDismiss = { showReminderTime = false },
            )
        }
    }

    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            icon = { Icon(painter = painterResource(id = R.drawable.rounded_download_24), contentDescription = null) },
            title = { Text(stringResource(R.string.backup_import_confirm_title)) },
            text = { Text(stringResource(R.string.backup_import_confirm_desc)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingRestore = null
                        scope.launch { backupResult(runCatching { BackupManager.restore(context, uri) }, R.string.backup_restored) }
                    },
                ) { Text(stringResource(R.string.backup_import_confirm)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestore = null }) { Text(stringResource(R.string.action_cancel)) }
            },
        )
    }

    categorySheet?.let { target ->
        key(target) {
            CategorySheet(
                category = target.category,
                defaultType = target.type,
                onDismissRequest = { categorySheet = null },
                onSave = viewModel::saveCategory,
                onDelete = viewModel::deleteCategory,
            )
        }
    }
}

private fun TransactionType.sectionTitleRes(): Int =
    when (this) {
        TransactionType.DEPOSIT -> R.string.settings_section_deposit_types
        TransactionType.WITHDRAWAL -> R.string.settings_section_withdrawal_types
    }

private data class CategorySheetTarget(
    val category: Category?,
    val type: TransactionType,
)

private val BACKUP_BUTTON_HEIGHT = 56.dp

@Composable
private fun smsPermissionItem(
    context: Context,
    isGranted: Boolean,
) = PermissionItem(
    iconRes = R.drawable.rounded_notifications_24,
    title = stringResource(R.string.perm_notification_access_title),
    description = stringResource(R.string.perm_notification_access_desc),
    dependentFeatures = listOf(stringResource(R.string.sms_monitor_title)),
    actionLabel = stringResource(if (isGranted) R.string.perm_action_granted else R.string.perm_action_grant),
    isGranted = isGranted,
    action = { context.startActivity(SmsMonitorService.settingsIntent(context)) },
)

@Composable
private fun SmsBankListCard(
    enabledBanks: Set<String>,
    onToggle: (SmsBank, Boolean) -> Unit,
) {
    val view = LocalView.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraSmall,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceBright),
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            Text(
                text = stringResource(R.string.sms_monitor_banks),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
            )
            SmsBank.entries.forEach { bank ->
                val checked = bank.id in enabledBanks
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                HapticUtil.performVirtualKeyHaptic(view)
                                onToggle(bank, !checked)
                            }.padding(horizontal = 16.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_account_balance_24),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(bank.labelRes),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Checkbox(checked = checked, onCheckedChange = null)
                }
            }
        }
    }
}
