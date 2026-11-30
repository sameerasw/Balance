package com.sameerasw.balance.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.utils.HapticUtil

/**
 * Pill-shaped FAB with a secondary long-press action. Material's FloatingActionButton only
 * exposes onClick, so this builds the same container on top of combinedClickable.
 */
@Composable
fun LongPressFab(
    iconRes: Int,
    contentDescription: String,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onLongClickLabel: String,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val interaction = remember { MutableInteractionSource() }
    val isPressed by interaction.collectIsPressedAsState()
    val cornerRadius by animateDpAsState(
        // Fully rounded pill at rest, squaring off while pressed.
        targetValue = if (isPressed) 16.dp else LongPressFabHeight / 2,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "fab_corner",
    )

    Surface(
        modifier = modifier.size(width = LongPressFabWidth, height = LongPressFabHeight),
        shape = RoundedCornerShape(cornerRadius),
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        shadowElevation = 3.dp,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .combinedClickable(
                        interactionSource = interaction,
                        indication = ripple(),
                        role = Role.Button,
                        onLongClickLabel = onLongClickLabel,
                        onLongClick = {
                            HapticUtil.performHeavyHaptic(view)
                            onLongClick()
                        },
                        hapticFeedbackEnabled = false,
                        onClick = {
                            HapticUtil.performUIHaptic(view)
                            onClick()
                        },
                    ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = contentDescription,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

val LongPressFabWidth = 96.dp
val LongPressFabHeight = 56.dp

// Gap between the FAB and the navigation bar. Home uses both values to keep its header clear of it.
val LongPressFabBottomMargin = 24.dp
