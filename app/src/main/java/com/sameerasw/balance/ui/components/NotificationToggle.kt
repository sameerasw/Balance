package com.sameerasw.balance.ui.components

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.notifications.SaleNotifications
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import kotlinx.coroutines.launch

// Asks for the notification permission first when turned on without it.
@Composable
fun NotificationToggle(
    @StringRes titleRes: Int,
    isInitiallyEnabled: Boolean,
    onEnabledChange: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var hasPermission by remember { mutableStateOf(SaleNotifications.hasPermission(context)) }
    var isEnabled by remember { mutableStateOf(isInitiallyEnabled) }
    val setEnabled: (Boolean) -> Unit = { enabled ->
        isEnabled = enabled
        onEnabledChange(enabled)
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
            title = stringResource(titleRes),
            isChecked = isEnabled && hasPermission,
            onCheckedChange = { enabled ->
                if (enabled && !hasPermission) permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) else setEnabled(enabled)
            },
        )
    }
}
