package com.sameerasw.balance.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

// Wavy divider. [bleed] extends it past the parent's horizontal padding so it can span the screen.
@Composable
fun SquiggleDivider(
    modifier: Modifier = Modifier,
    bleed: Dp = 0.dp,
    // Per-side overrides, for a divider that only reaches the screen edge on one side.
    bleedStart: Dp = bleed,
    bleedEnd: Dp = bleed,
    color: Color = MaterialTheme.colorScheme.outlineVariant,
    amplitude: Dp = 3.dp,
    wavelength: Dp = 20.dp,
    strokeWidth: Dp = 2.dp,
) {
    Canvas(
        modifier =
            modifier
                .layout { measurable, constraints ->
                    val extra = (bleedStart + bleedEnd).roundToPx()
                    val placeable =
                        measurable.measure(
                            constraints.copy(
                                minWidth = constraints.maxWidth + extra,
                                maxWidth = constraints.maxWidth + extra,
                            ),
                        )
                    layout(constraints.maxWidth, placeable.height) { placeable.place(-bleedStart.roundToPx(), 0) }
                }.fillMaxWidth()
                .height(amplitude * 2 + strokeWidth),
    ) {
        val amplitudePx = amplitude.toPx()
        val wavelengthPx = wavelength.toPx()
        val centerY = size.height / 2
        val step = 2f
        val path = Path()
        var x = 0f
        path.moveTo(0f, centerY)
        while (x <= size.width) {
            path.lineTo(x, centerY + amplitudePx * sin(2 * PI * x / wavelengthPx).toFloat())
            x += step
        }
        drawPath(path = path, color = color, style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round))
    }
}
