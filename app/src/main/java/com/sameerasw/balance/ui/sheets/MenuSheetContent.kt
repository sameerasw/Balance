package com.sameerasw.balance.ui.sheets

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.utils.HapticUtil

@Composable
fun MenuSheetContent(
    isSubscriptionsView: Boolean,
    onSubscriptionsViewChange: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSummary: () -> Unit,
) {
    val view = LocalView.current

    Column(
        modifier =
            Modifier
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.menu_view_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 8.dp),
        )
        RoundedCardContainer {
            MenuRow(
                iconRes = R.drawable.rounded_history_24,
                title = stringResource(R.string.menu_view_all),
                isSelected = !isSubscriptionsView,
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onSubscriptionsViewChange(false)
                },
            )
            MenuRow(
                iconRes = R.drawable.rounded_repeat_24,
                title = stringResource(R.string.menu_view_subscriptions),
                isSelected = isSubscriptionsView,
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onSubscriptionsViewChange(true)
                },
            )
        }
        RoundedCardContainer {
            MenuRow(
                iconRes = R.drawable.rounded_insights_24,
                title = stringResource(R.string.menu_summary),
                isSelected = false,
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onOpenSummary()
                },
            )
            MenuRow(
                iconRes = R.drawable.rounded_search_24,
                title = stringResource(R.string.menu_search),
                isSelected = false,
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onOpenSearch()
                },
            )
            MenuRow(
                iconRes = R.drawable.rounded_settings_24,
                title = stringResource(R.string.settings_title),
                isSelected = false,
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onOpenSettings()
                },
            )
        }
    }
}

@Composable
private fun MenuRow(
    iconRes: Int,
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val contentColor =
        if (isSelected) MaterialTheme.colorScheme.onSecondaryContainer else MaterialTheme.colorScheme.onSurface
    ListItem(
        leadingContent = {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = if (isSelected) contentColor else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        },
        headlineContent = { Text(text = title, style = MaterialTheme.typography.bodyLarge, color = contentColor) },
        trailingContent =
            if (isSelected) {
                {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_check_24),
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
            } else {
                null
            },
        colors =
            ListItemDefaults.colors(
                containerColor =
                    if (isSelected) MaterialTheme.colorScheme.secondaryContainer else MaterialTheme.colorScheme.surfaceBright,
            ),
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick),
    )
}
