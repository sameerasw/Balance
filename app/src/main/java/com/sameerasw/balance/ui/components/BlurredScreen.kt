package com.sameerasw.balance.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.ui.modifiers.BlurDirection
import com.sameerasw.balance.ui.modifiers.progressiveBlur

/**
 * Edge-to-edge screen with a progressive blur under the status bar. [content] receives the
 * modifier for the scrolling content, which adds the matching blur along the bottom edge.
 */
@Composable
fun BlurredScreen(
    isBlurEnabled: Boolean,
    // Overrides the bottom blur's height, e.g. to reach above an open sheet.
    bottomBlurHeight: Dp? = null,
    content: @Composable BoxScope.(scrollContentModifier: Modifier) -> Unit,
) {
    val density = LocalDensity.current
    val blurRadius = if (isBlurEnabled) 40f else 0f

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) { _ ->
        val statusBarHeightPx =
            with(density) { WindowInsets.statusBars.asPaddingValues().calculateTopPadding().toPx() }

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .progressiveBlur(
                        blurRadius = blurRadius,
                        height = statusBarHeightPx * 1.15f,
                        direction = BlurDirection.TOP,
                    ),
        ) {
            // Just enough to soften content under the navigation bar; there is no bottom toolbar to cover.
            val bottomBlurHeightPx =
                with(density) {
                    (bottomBlurHeight ?: (WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + BOTTOM_BLUR_EXTRA)).toPx()
                }
            content(
                Modifier.progressiveBlur(
                    blurRadius = blurRadius,
                    height = bottomBlurHeightPx,
                    direction = BlurDirection.BOTTOM,
                ),
            )
        }
    }
}

private val BOTTOM_BLUR_EXTRA = 96.dp
