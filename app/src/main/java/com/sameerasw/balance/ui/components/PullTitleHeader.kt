package com.sameerasw.balance.ui.components

import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.utils.HapticUtil

@Stable
class PullTitleHeaderState(
    val minHeight: Dp,
    val maxHeight: Dp,
    private val density: Density,
    private val view: View,
    // For a header at the bottom of a bottom-up list: pulling up expands it, scrolling down collapses it.
    private val fromBottom: Boolean = false,
) {
    var height by mutableStateOf(minHeight)
        private set

    val fraction: Float
        get() = ((height - minHeight) / (maxHeight - minHeight)).coerceIn(0f, 1f)

    // Deltas are screen-space; flipping them for a bottom header lets one set of rules serve both.
    private val direction = if (fromBottom) -1f else 1f

    val nestedScrollConnection =
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val delta = available.y * direction
                if (delta < 0 && height > minHeight) {
                    val oldHeight = height
                    height = with(density) { (oldHeight.toPx() + delta).toDp() }.coerceAtLeast(minHeight)
                    val consumed = oldHeight - height
                    return Offset(0f, with(density) { -consumed.toPx() } * direction)
                }
                return Offset.Zero
            }

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource,
            ): Offset {
                val delta = available.y * direction
                if (delta > 0 && source == NestedScrollSource.UserInput) {
                    val oldHeight = height
                    height = with(density) { (oldHeight.toPx() + delta).toDp() }.coerceAtMost(maxHeight)
                    if (height == maxHeight && oldHeight < maxHeight) {
                        HapticUtil.performLightHaptic(view)
                    }
                    val produced = height - oldHeight
                    return Offset(0f, with(density) { produced.toPx() } * direction)
                }
                return Offset.Zero
            }
        }
}

@Composable
fun rememberPullTitleHeaderState(
    minHeight: Dp = 140.dp,
    maxHeight: Dp = 320.dp,
    fromBottom: Boolean = false,
): PullTitleHeaderState {
    val density = LocalDensity.current
    val view = LocalView.current
    return remember(minHeight, maxHeight, fromBottom) {
        PullTitleHeaderState(minHeight, maxHeight, density, view, fromBottom)
    }
}

@Composable
fun PullTitleHeader(
    title: String,
    state: PullTitleHeaderState,
    modifier: Modifier = Modifier,
    caption: String? = null,
    expandedContent: (@Composable () -> Unit)? = null,
) {
    PullTitleHeader(state = state, modifier = modifier, caption = caption, expandedContent = expandedContent) { style ->
        PullTitleText(text = title, style = style)
    }
}

@Composable
fun PullTitleHeader(
    state: PullTitleHeaderState,
    modifier: Modifier = Modifier,
    caption: String? = null,
    // Shown under the caption once the header is (nearly) fully pulled open.
    expandedContent: (@Composable () -> Unit)? = null,
    titleContent: @Composable ColumnScope.(style: TextStyle) -> Unit,
) {
    val fraction = state.fraction
    val fontFamily =
        remember(fraction) {
            FontFamily(
                Font(
                    R.font.google_sans_flex,
                    variationSettings =
                        FontVariation.Settings(
                            FontVariation.width(100f + fraction * 25f),
                            FontVariation.weight(500 + (fraction * 200).toInt()),
                            FontVariation.Setting("ROND", 100f),
                        ),
                ),
            )
        }

    val baseStyle = MaterialTheme.typography.displaySmall
    val titleStyle =
        baseStyle.copy(
            fontFamily = fontFamily,
            fontSize = baseStyle.fontSize * (1f + fraction * 0.25f),
            lineHeight = baseStyle.lineHeight * (1f + fraction * 0.25f),
        )

    Column(
        modifier =
            modifier
                .fillMaxWidth()
                .height(state.height)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        titleContent(titleStyle)
        if (caption != null) {
            Text(
                text = caption,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier =
                    Modifier
                        .basicMarquee()
                        .graphicsLayer { alpha = fraction },
            )
        }
        if (expandedContent != null) {
            AnimatedVisibility(
                visible = fraction >= EXPANDED_CONTENT_THRESHOLD,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Box(modifier = Modifier.padding(top = 12.dp)) {
                    expandedContent()
                }
            }
        }
    }
}

private const val EXPANDED_CONTENT_THRESHOLD = 0.9f

@Composable
fun PullTitleText(
    text: String,
    style: TextStyle,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    RollingText(
        text = text,
        style = style,
        color = color,
        modifier = Modifier.basicMarquee(),
    )
}
