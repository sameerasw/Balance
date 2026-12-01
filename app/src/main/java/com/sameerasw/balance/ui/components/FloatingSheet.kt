package com.sameerasw.balance.ui.components

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Sheets that float inside the screen instead of touching its edges: a small gap on the sides and
// bottom, and corners following the display's own rounded corners.
object FloatingSheetDefaults {
    val Gap = 12.dp

    // Used when the display doesn't report rounded corners (before Android 12, or square screens).
    val FallbackCornerRadius = 28.dp
}

// The screen's bottom corner radius, as reported by the display.
@Composable
fun rememberDeviceCornerRadius(): Dp {
    val view = LocalView.current
    val density = LocalDensity.current
    return remember(view, density) {
        val radiusPx =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius ?: 0
            } else {
                0
            }
        if (radiusPx > 0) with(density) { radiusPx.toDp() } else FloatingSheetDefaults.FallbackCornerRadius
    }
}

// Halfway between the display's radius and a strictly concentric one (display radius minus the gap):
// concentric reads too tight next to the screen's squircle corners, the full radius a bit too round.
@Composable
fun rememberFloatingSheetShape(gap: Dp = FloatingSheetDefaults.Gap): RoundedCornerShape {
    val radius = rememberDeviceCornerRadius() - gap / 2
    return remember(radius) { RoundedCornerShape(radius) }
}

// The same gap from the screen's sides and bottom edge; the sheet floats over the gesture bar.
fun Modifier.floatingSheetPadding(gap: Dp = FloatingSheetDefaults.Gap): Modifier = padding(start = gap, end = gap, bottom = gap)
