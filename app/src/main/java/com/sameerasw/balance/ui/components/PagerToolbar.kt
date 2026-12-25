package com.sameerasw.balance.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.utils.HapticUtil
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

data class ToolbarTab(
    @param:StringRes val titleRes: Int,
    @param:DrawableRes val iconRes: Int,
)

val PagerToolbarHeight = 64.dp

val PagerToolbarBottomMargin = 24.dp

// Material lays the 64dp toolbar out centered in 80dp, the button's collapsed size
val PagerToolbarBottomInset = 8.dp

private const val HOLD_START_MS = 350L
private const val HOLD_ARM_MS = 650L
private const val SWIPE_HAPTIC_STEPS = 10

@Composable
fun PagerToolbar(
    tabs: List<ToolbarTab>,
    // In tabs, fractional while swiping between them
    position: () -> Float,
    onSelect: (Int) -> Unit,
    floatingActionButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    // Holding the tabs stretches the selected one into a settings button, then calls this on release
    onHold: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val holdScope = rememberCoroutineScope()
    val holdProgress = remember { Animatable(0f) }
    val currentOnHold by rememberUpdatedState(onHold)

    // Ticks along the way between two tabs, then a firmer one as the next tab takes over
    val currentPosition by rememberUpdatedState(position)
    LaunchedEffect(Unit) {
        var lastTab = currentPosition().roundToInt()
        var lastStep = 0
        snapshotFlow { currentPosition() }.collect { position ->
            val tab = position.roundToInt()
            val step = (abs(position - tab) * SWIPE_HAPTIC_STEPS).toInt()
            if (tab != lastTab) {
                HapticUtil.performHeavyHaptic(view)
            } else if (step != lastStep) {
                HapticUtil.performScrollTickHaptic(view)
            }
            lastTab = tab
            lastStep = step
        }
    }

    val holdModifier =
        if (onHold == null) {
            Modifier
        } else {
            Modifier.pointerInput(Unit) {
                val settle = {
                    holdScope.launch { holdProgress.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                }
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val endedEarly =
                        withTimeoutOrNull(HOLD_START_MS) {
                            waitForUpOrCancellation(PointerEventPass.Initial)
                            true
                        }
                    if (endedEarly != null) return@awaitEachGesture

                    HapticUtil.startTickRampHaptic(context, HOLD_ARM_MS)
                    val armJob =
                        holdScope.launch {
                            holdProgress.animateTo(1f, tween(HOLD_ARM_MS.toInt(), easing = FastOutSlowInEasing))
                        }
                    val released =
                        withTimeoutOrNull(HOLD_ARM_MS) {
                            do {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                            } while (event.changes.any { it.pressed })
                            true
                        }
                    if (released != null) {
                        armJob.cancel()
                        HapticUtil.stopHoldHaptic(context)
                        settle()
                        return@awaitEachGesture
                    }

                    HapticUtil.performOpenClickHaptic(context)
                    do {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        event.changes.forEach { it.consume() }
                    } while (event.changes.any { it.pressed })
                    currentOnHold?.invoke()
                    settle()
                }
            }
        }

    HorizontalFloatingToolbar(
        expanded = true,
        colors = FloatingToolbarDefaults.vibrantFloatingToolbarColors(),
        floatingActionButton = floatingActionButton,
        modifier = modifier,
    ) {
        Layout(
            modifier = holdModifier,
            content = {
                tabs.forEachIndexed { index, tab ->
                    TabButton(
                        tab = tab,
                        selection = { (1f - abs(position() - index)).coerceIn(0f, 1f) },
                        hold = { holdProgress.value },
                        onClick = {
                            HapticUtil.performUIHaptic(view)
                            onSelect(index)
                        },
                    )
                }
            },
        ) { measurables, constraints ->
            val hold = holdProgress.value
            val selected = position().roundToInt().coerceIn(measurables.indices)
            val widths = measurables.map { it.maxIntrinsicWidth(constraints.maxHeight) }
            val total = widths.sum()
            val shown = widths.map { (it * (1f - hold)).roundToInt().coerceAtLeast(0) }.toMutableList()
            shown[selected] = (total - (shown.sum() - shown[selected])).coerceAtLeast(0)
            val placeables =
                measurables.mapIndexed { index, measurable ->
                    measurable.measure(
                        Constraints(minWidth = shown[index], maxWidth = shown[index], maxHeight = constraints.maxHeight),
                    )
                }
            layout(total, placeables.maxOf { it.height }) {
                var x = 0
                placeables.forEach {
                    it.placeRelative(x, 0)
                    x += it.width
                }
            }
        }
    }
}

@Composable
fun PagerToolbarButton(
    @DrawableRes iconRes: Int,
    @StringRes labelRes: Int,
    onClick: () -> Unit,
) {
    val view = LocalView.current
    FloatingToolbarDefaults.VibrantFloatingActionButton(
        onClick = {
            HapticUtil.performUIHaptic(view)
            onClick()
        },
    ) {
        Icon(painter = painterResource(id = iconRes), contentDescription = stringResource(labelRes))
    }
}

@Composable
private fun TabButton(
    tab: ToolbarTab,
    selection: () -> Float,
    hold: () -> Float,
    onClick: () -> Unit,
) {
    val fraction = selection()
    val isSelected = fraction > 0.5f
    val isHeld by remember { derivedStateOf { hold() > 0.5f } }
    val settingsFraction by animateFloatAsState(
        targetValue = if (isSelected && isHeld) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "toolbar_hold_label",
    )
    Surface(
        selected = isSelected,
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surface.copy(alpha = fraction),
        contentColor = lerp(MaterialTheme.colorScheme.onPrimaryContainer, MaterialTheme.colorScheme.primary, fraction),
        modifier = Modifier.graphicsLayer { alpha = if (isSelected) 1f else (1f - hold()).coerceIn(0f, 1f) },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier =
                    Modifier
                        .graphicsLayer {
                            alpha = (1f - settingsFraction).coerceIn(0f, 1f)
                            translationY = -settingsFraction * size.height / 2
                        }.height(48.dp)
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
            if (settingsFraction > 0f) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    modifier =
                        Modifier
                            .matchParentSize()
                            .clearAndSetSemantics {}
                            .graphicsLayer {
                                alpha = settingsFraction.coerceIn(0f, 1f)
                                translationY = (1f - settingsFraction) * size.height / 2
                            },
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_settings_24),
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                    )
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        softWrap = false,
                    )
                }
            }
        }
    }
}
