package com.sameerasw.balance.sponsors.ui

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sameerasw.balance.R
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.gumroad.ui.ConfirmDialog
import com.sameerasw.balance.gumroad.ui.GumroadFormat
import com.sameerasw.balance.sponsors.SponsorsViewModel
import com.sameerasw.balance.sponsors.data.api.SponsorTierDto
import com.sameerasw.balance.sponsors.notifications.SponsorChecks
import com.sameerasw.balance.sponsors.notifications.SponsorNotifications
import com.sameerasw.balance.ui.components.NotificationToggle
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.features.SectionLabel
import kotlinx.coroutines.launch

@Composable
fun SponsorsSettings(
    isDeveloperModeEnabled: Boolean,
    viewModel: SponsorsViewModel = viewModel(),
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings = remember { SettingsRepository(context) }
    val saved by viewModel.saved.collectAsState()
    var showSignIn by remember { mutableStateOf(false) }
    var showDisconnect by remember { mutableStateOf(false) }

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

    SectionLabel(stringResource(R.string.gumroad_setting_notifications))
    NotificationToggle(
        titleRes = R.string.sponsors_channel,
        isInitiallyEnabled = settings.isSponsorNotificationsEnabled(),
        onEnabledChange = {
            settings.setSponsorNotificationsEnabled(it)
            SponsorChecks.schedule(context)
        },
    )

    SectionLabel(stringResource(R.string.gumroad_setting_account))
    RoundedCardContainer {
        IconToggleItem(
            iconRes = R.drawable.rounded_delete_24,
            title = stringResource(R.string.gumroad_disconnect),
            description = current.login?.let { "@$it" },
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

fun Context.tierLabel(tier: SponsorTierDto?): String =
    getString(
        if (tier?.isOneTime == true) R.string.sponsors_tier_once else R.string.sponsors_tier_monthly,
        GumroadFormat.money(tier?.monthlyPriceInCents ?: 0L, "USD"),
    )
