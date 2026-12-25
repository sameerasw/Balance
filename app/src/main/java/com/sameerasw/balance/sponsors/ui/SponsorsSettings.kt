package com.sameerasw.balance.sponsors.ui

import android.Manifest
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerasw.balance.R
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.gumroad.notifications.SaleNotifications
import com.sameerasw.balance.gumroad.ui.ConfirmDialog
import com.sameerasw.balance.gumroad.ui.DetailItem
import com.sameerasw.balance.gumroad.ui.GumroadFormat
import com.sameerasw.balance.sponsors.SponsorsViewModel
import com.sameerasw.balance.sponsors.data.SponsorPayouts
import com.sameerasw.balance.sponsors.data.api.SavedSponsors
import com.sameerasw.balance.sponsors.data.api.SponsorTierDto
import com.sameerasw.balance.sponsors.data.sponsorName
import com.sameerasw.balance.sponsors.notifications.SponsorChecks
import com.sameerasw.balance.sponsors.notifications.SponsorNotifications
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.features.SectionLabel
import java.time.LocalDate
import kotlinx.coroutines.launch

@Composable
fun SponsorsSettings(
    isDeveloperModeEnabled: Boolean,
    viewModel: SponsorsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved by viewModel.saved.collectAsState()
    var showSignIn by remember { mutableStateOf(false) }
    var showDisconnect by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.refresh() }

    LaunchedEffect(saved != null) { if (saved != null) showSignIn = false }

    val current = saved
    if (current == null) {
        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.brand_github,
                title = stringResource(R.string.sponsors_sign_in),
                showToggle = false,
                onClick = {
                    showSignIn = true
                    viewModel.startSignIn()
                },
            )
        }
        if (showSignIn) {
            GitHubSignInSheet(
                code = viewModel.signInCode,
                error = viewModel.error,
                onRetry = viewModel::startSignIn,
                onDismiss = {
                    showSignIn = false
                    viewModel.cancelSignIn()
                },
            )
        }
        return
    }

    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionLabel(current.login.orEmpty())
        if (viewModel.isLoading) LoadingIndicator(modifier = Modifier.size(24.dp))
    }
    viewModel.error?.let {
        Text(text = it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
    }
    SponsorsOverview(current)

    SectionLabel(stringResource(R.string.gumroad_setting_notifications))
    SponsorNotificationToggle()

    if (current.recent.isNotEmpty()) {
        SectionLabel(stringResource(R.string.sponsors_recent))
        RoundedCardContainer {
            current.recent.take(MAX_RECENT).forEach { sponsor ->
                DetailItem(
                    label = GumroadFormat.dateTime(sponsor.timestamp),
                    value =
                        listOf(sponsor.sponsorName ?: stringResource(R.string.sponsors_private), context.tierLabel(sponsor.sponsorsTier))
                            .joinToString(" · "),
                )
            }
        }
    }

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
                iconRes = R.drawable.rounded_heart_smile_24,
                title = stringResource(R.string.developer_test_sponsor_notification),
                showToggle = false,
                onClick = { scope.launch { SponsorNotifications.postTest(context) } },
            )
        }
    }

    if (showDisconnect) {
        ConfirmDialog(
            title = stringResource(R.string.sponsors_disconnect_title),
            text = stringResource(R.string.sponsors_disconnect_desc),
            confirmLabel = stringResource(R.string.gumroad_disconnect),
            onConfirm = {
                showDisconnect = false
                viewModel.disconnect()
            },
            onDismiss = { showDisconnect = false },
        )
    }
}

@Composable
private fun SponsorsOverview(saved: SavedSponsors) {
    val next = SponsorPayouts.toPayouts(saved.payouts, LocalDate.now()).firstOrNull { it.isUpcoming }
    RoundedCardContainer {
        next?.let {
            DetailItem(
                label = stringResource(R.string.sponsors_next_payout),
                value = "${GumroadFormat.money(it.amountCents, it.currency)} · ${GumroadFormat.date(it.createdAt)}",
                iconRes = R.drawable.rounded_calendar_today_24,
            )
        }
        DetailItem(
            label = stringResource(R.string.sponsors_monthly_income),
            value = GumroadFormat.money(saved.monthlyIncomeCents, "USD"),
            iconRes = R.drawable.rounded_attach_money_24,
        )
        DetailItem(
            label = stringResource(R.string.sponsors_active),
            value = saved.sponsorCount.toString(),
            iconRes = R.drawable.rounded_heart_smile_24,
        )
    }
}

@Composable
private fun SponsorNotificationToggle() {
    val context = LocalContext.current
    val settings = remember { SettingsRepository(context) }
    var hasPermission by remember { mutableStateOf(SaleNotifications.hasPermission(context)) }
    var isEnabled by remember { mutableStateOf(settings.isSponsorNotificationsEnabled()) }
    val setEnabled: (Boolean) -> Unit = { enabled ->
        settings.setSponsorNotificationsEnabled(enabled)
        isEnabled = enabled
        SponsorChecks.schedule(context)
    }
    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            hasPermission = granted
            if (granted) setEnabled(true)
        }
    LifecycleResumeEffect(Unit) {
        hasPermission = SaleNotifications.hasPermission(context)
        onPauseOrDispose {}
    }

    RoundedCardContainer {
        IconToggleItem(
            iconRes = R.drawable.rounded_notifications_24,
            title = stringResource(R.string.sponsors_channel),
            isChecked = isEnabled && hasPermission,
            onCheckedChange = { enabled ->
                if (enabled && !hasPermission) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else setEnabled(enabled)
            },
        )
    }
}

fun Context.tierLabel(tier: SponsorTierDto?): String =
    getString(
        if (tier?.isOneTime == true) R.string.sponsors_tier_once else R.string.sponsors_tier_monthly,
        GumroadFormat.money(tier?.monthlyPriceInCents ?: 0L, "USD"),
    )

private const val MAX_RECENT = 5
