package com.sameerasw.balance.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.utils.HapticUtil
import kotlin.math.abs
import kotlin.math.roundToInt

data class ToolbarTab(
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int,
)

// Material lays the 64dp toolbar out centered in 80dp, the button's collapsed size
val PagerToolbarBottomInset = 8.dp

@Composable
fun PagerToolbar(
    tabs: List<ToolbarTab>,
    // In tabs, fractional while swiping between them
    position: () -> Float,
    onSelect: (Int) -> Unit,
    @DrawableRes buttonIconRes: Int,
    @StringRes buttonLabelRes: Int,
    onButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    HorizontalFloatingToolbar(
        expanded = true,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        floatingActionButton = {
            FloatingToolbarDefaults.VibrantFloatingActionButton(
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onButtonClick()
                },
            ) {
                Icon(
                    painter = painterResource(id = buttonIconRes),
                    contentDescription = stringResource(buttonLabelRes),
                )
            }
        },
        modifier = modifier,
    ) {
        tabs.forEachIndexed { index, tab ->
            TabButton(
                tab = tab,
                selection = { (1f - abs(position() - index)).coerceIn(0f, 1f) },
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onSelect(index)
                },
            )
        }
    }
}

@Composable
private fun TabButton(
    tab: ToolbarTab,
    selection: () -> Float,
    onClick: () -> Unit,
) {
    val fraction = selection()
    Surface(
        selected = fraction > 0.5f,
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface.copy(alpha = fraction),
        contentColor = lerp(MaterialTheme.colorScheme.onPrimaryContainer, MaterialTheme.colorScheme.primary, fraction),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .height(48.dp)
                    .padding(horizontal = 12.dp),
        ) {
            Icon(
                painter = painterResource(id = tab.iconRes),
                contentDescription = stringResource(tab.titleRes),
                modifier = Modifier.size(24.dp),
            )
            Text(
                text = stringResource(tab.titleRes),
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                softWrap = false,
                modifier =
                    Modifier
                        .clearAndSetSemantics {}
                        .alpha(fraction)
                        .clipToBounds()
                        // Not AnimatedVisibility: the toolbar sizes itself by intrinsics, which ignore its animated width
                        .layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints.copy(minWidth = 0))
                            layout((placeable.width * fraction).roundToInt(), placeable.height) { placeable.place(0, 0) }
                        }.padding(start = 8.dp),
            )
        }
    }
}
