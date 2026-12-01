package com.sameerasw.balance.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.utils.HapticUtil
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// Shown after a delete. It goes away by itself after UNDO_TIMEOUT_MS, or when swiped down.
@Composable
fun UndoChip(
    message: String,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val dismissThreshold = with(LocalDensity.current) { 48.dp.toPx() }
    val offsetY = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(UNDO_TIMEOUT_MS)
        onDismiss()
    }

    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.inverseSurface,
        contentColor = MaterialTheme.colorScheme.inverseOnSurface,
        shadowElevation = 6.dp,
        modifier =
            modifier
                .graphicsLayer {
                    translationY = offsetY.value
                    alpha = 1f - (offsetY.value / (dismissThreshold * 2)).coerceIn(0f, 1f)
                }.draggable(
                    orientation = Orientation.Vertical,
                    state = rememberDraggableState { delta -> scope.launch { offsetY.snapTo((offsetY.value + delta).coerceAtLeast(0f)) } },
                    onDragStopped = {
                        if (offsetY.value > dismissThreshold) {
                            HapticUtil.performUIHaptic(view)
                            onDismiss()
                        } else {
                            offsetY.animateTo(0f)
                        }
                    },
                ),
    ) {
        Row(
            modifier = Modifier.padding(start = 20.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.rounded_delete_24),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Text(text = message, style = MaterialTheme.typography.labelLarge)
            TextButton(
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onUndo()
                },
            ) {
                Text(
                    text = stringResource(R.string.action_undo),
                    color = MaterialTheme.colorScheme.inversePrimary,
                )
            }
        }
    }
}

private const val UNDO_TIMEOUT_MS = 10_000L
