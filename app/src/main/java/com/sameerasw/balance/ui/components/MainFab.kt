package com.sameerasw.balance.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Transition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingActionButtonMenu
import androidx.compose.material3.FloatingActionButtonMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleFloatingActionButton
import androidx.compose.material3.ToggleFloatingActionButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.ui.sheets.SHEET_FAB_SURFACE_KEY
import com.sameerasw.balance.ui.sheets.SummarySheetTarget
import com.sameerasw.balance.ui.sheets.TransactionSheetTarget
import com.sameerasw.balance.ui.sheets.opensFromFab
import com.sameerasw.balance.utils.HapticUtil

data class FabMenuAction(
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int,
    val isPrimary: Boolean = false,
    val onClick: () -> Unit,
)

// Expands into [actions] on Balance and turns into the settings button on the Gumroad tabs.
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MainFab(
    actions: List<FabMenuAction>,
    isExpanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    // 0 on Balance, 1 on a Gumroad tab, in between while swiping
    settingsFraction: () -> Float,
    isSettings: Boolean,
    sheetTransition: Transition<TransactionSheetTarget?>,
) {
    val view = LocalView.current
    val colors = MaterialTheme.colorScheme
    val label = stringResource(if (isSettings) R.string.settings_title else R.string.menu_title)
    val maxMenuHeight = LocalConfiguration.current.screenHeightDp.dp - MENU_SCREEN_MARGIN

    FloatingActionButtonMenu(
        expanded = isExpanded,
        horizontalAlignment = Alignment.End,
        // The toolbar gives its button a fixed 56dp slot, so the menu is measured freely and hangs out of it
        modifier =
            Modifier.layout { measurable, constraints ->
                val placeable =
                    measurable.measure(
                        Constraints(maxWidth = MENU_MAX_WIDTH.roundToPx(), maxHeight = maxMenuHeight.roundToPx().coerceAtLeast(0)),
                    )
                val inset = MENU_BUTTON_INSET.roundToPx()
                layout(constraints.maxWidth, constraints.maxHeight) {
                    placeable.placeRelative(
                        x = constraints.maxWidth + inset - placeable.width,
                        y = constraints.maxHeight + inset - placeable.height,
                    )
                }
            },
        button = {
            MorphSource(
                transition = sheetTransition,
                id = SummarySheetTarget,
                sharedKey = SHEET_FAB_SURFACE_KEY,
                shape = RoundedCornerShape(16.dp),
                isOpen = { it.opensFromFab },
            ) { morphModifier ->
                ToggleFloatingActionButton(
                    checked = isExpanded,
                    onCheckedChange = {
                        HapticUtil.performUIHaptic(view)
                        if (isSettings) onOpenSettings() else onExpandedChange(!isExpanded)
                    },
                    containerColor =
                        ToggleFloatingActionButtonDefaults.containerColor(
                            initialColor = colors.tertiaryContainer,
                            finalColor = colors.tertiary,
                        ),
                    modifier = morphModifier.semantics { contentDescription = label },
                ) {
                    val iconModifier =
                        with(ToggleFloatingActionButtonDefaults) {
                            Modifier.animateIcon(
                                checkedProgress = { checkedProgress },
                                color = iconColor(initialColor = colors.onTertiaryContainer, finalColor = colors.onTertiary),
                            )
                        }
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(id = R.drawable.rounded_add_24),
                            contentDescription = null,
                            modifier =
                                Modifier
                                    .graphicsLayer {
                                        val settings = settingsFraction()
                                        alpha = 1f - settings
                                        rotationZ = checkedProgress * 45f + settings * 90f
                                    }.then(iconModifier),
                        )
                        Icon(
                            painter = painterResource(id = R.drawable.rounded_settings_24),
                            contentDescription = null,
                            modifier =
                                Modifier
                                    .graphicsLayer {
                                        val settings = settingsFraction()
                                        alpha = settings
                                        rotationZ = (settings - 1f) * 90f
                                    }.then(iconModifier),
                        )
                    }
                }
            }
        },
    ) {
        actions.forEach { action ->
            FloatingActionButtonMenuItem(
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onExpandedChange(false)
                    action.onClick()
                },
                text = { Text(stringResource(action.titleRes)) },
                icon = { Icon(painter = painterResource(id = action.iconRes), contentDescription = null) },
                containerColor = if (action.isPrimary) colors.primaryContainer else colors.secondaryContainer,
                contentColor = if (action.isPrimary) colors.onPrimaryContainer else colors.onSecondaryContainer,
            )
        }
    }
}

// Material's own padding between the menu's edges and its button.
private val MENU_BUTTON_INSET = 16.dp
private val MENU_MAX_WIDTH = 320.dp
private val MENU_SCREEN_MARGIN = 120.dp
