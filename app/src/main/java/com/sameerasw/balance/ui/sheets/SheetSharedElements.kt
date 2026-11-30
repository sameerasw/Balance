package com.sameerasw.balance.ui.sheets

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect

// Set by TransactionSheet so its details and edit layouts can share elements while switching.
// Outside that sheet both are null and the modifiers below do nothing.
val LocalSheetSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalSheetAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

private val SheetBoundsTransform =
    BoundsTransform { _: Rect, _: Rect ->
        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
    }

// Same thing in both layouts (one amount digit, the sign): it moves and resizes into place.
@Composable
fun Modifier.sheetSharedElement(key: String): Modifier {
    val shared = LocalSheetSharedTransitionScope.current ?: return this
    val animated = LocalSheetAnimatedVisibilityScope.current ?: return this
    return with(shared) {
        this@sheetSharedElement.sharedElement(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animated,
            boundsTransform = SheetBoundsTransform,
        )
    }
}

// Different content occupying the same role (a date row and the date pill): its bounds morph while
// the two contents crossfade.
@Composable
fun Modifier.sheetSharedBounds(key: String): Modifier {
    val shared = LocalSheetSharedTransitionScope.current ?: return this
    val animated = LocalSheetAnimatedVisibilityScope.current ?: return this
    return with(shared) {
        this@sheetSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animated,
            boundsTransform = SheetBoundsTransform,
        )
    }
}
