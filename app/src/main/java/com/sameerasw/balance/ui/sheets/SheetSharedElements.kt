package com.sameerasw.balance.ui.sheets

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale

// Provided around Home and the transaction sheet so a bubble, its details and its edit layout can
// share elements. Outside that both are null and the modifiers below do nothing.
val LocalSheetSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }
val LocalSheetAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

// Lets content inside the sheet draw something over the whole screen, above the sheet: a picker
// opened from the sheet dims everything this way rather than only the sheet's own area.
val LocalScreenOverlaySlot = compositionLocalOf<MutableState<(@Composable BoxScope.() -> Unit)?>?> { null }

private val SheetBoundsTransform =
    BoundsTransform { _: Rect, _: Rect ->
        spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMediumLow)
    }

// No overshoot for the large container morph, so it lands exactly on the bubble or FAB.
private val ContainerBoundsTransform =
    BoundsTransform { _: Rect, _: Rect ->
        spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow)
    }

// Different content in the same role (a date row and the date pill): the bounds morph while the two
// contents crossfade. Remeasured to the moving bounds rather than sharedBounds' default
// scale-to-width, which stretches content of a different aspect ratio.
@Composable
fun Modifier.sheetSharedBounds(key: String): Modifier {
    val shared = LocalSheetSharedTransitionScope.current ?: return this
    val animated = LocalSheetAnimatedVisibilityScope.current ?: return this
    return with(shared) {
        this@sheetSharedBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animated,
            boundsTransform = SheetBoundsTransform,
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
        )
    }
}

// The bubble or FAB and the sheet itself. The default scale-to-width resize kept the tall sheet's
// proportions while shrinking it to the bubble's width, so it ended far taller than the bubble and
// collapsed in the wrong place; remeasuring makes it take the bubble's exact bounds, clipped to the
// rounded shape the whole way.
@Composable
fun Modifier.sheetSharedContainer(
    key: String,
    shape: Shape,
): Modifier {
    val shared = LocalSheetSharedTransitionScope.current ?: return this
    val animated = LocalSheetAnimatedVisibilityScope.current ?: return this
    return with(shared) {
        this@sheetSharedContainer.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animated,
            boundsTransform = ContainerBoundsTransform,
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(shape),
        )
    }
}

// A piece of text drawn at different sizes in each place (an amount digit in a bubble vs the sheet):
// it is scaled into the moving bounds, so it grows or shrinks smoothly instead of jumping size.
@Composable
fun Modifier.sheetSharedText(key: String): Modifier {
    val shared = LocalSheetSharedTransitionScope.current ?: return this
    val animated = LocalSheetAnimatedVisibilityScope.current ?: return this
    return with(shared) {
        this@sheetSharedText.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = animated,
            boundsTransform = SheetBoundsTransform,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Fit),
        )
    }
}

// Shared keys are namespaced per transaction since many bubbles are on screen at once.
// A new transaction uses its own namespace and morphs out of the FAB instead.
fun sharedKeyPrefix(transactionId: Long?): String = transactionId?.toString() ?: "new"

fun sheetSurfaceKey(transactionId: Long?): String = "surface_${sharedKeyPrefix(transactionId)}"

// A suggested repeat isn't a transaction yet, so it gets its own namespace.
fun ruleKeyPrefix(ruleId: Long): String = "rule_$ruleId"

fun sheetRuleSurfaceKey(ruleId: Long): String = "surface_${ruleKeyPrefix(ruleId)}"

fun payoutKeyPrefix(payoutKey: String): String = "payout_$payoutKey"

// The timeline and the payouts page can both show a payout at once, so each has its own surface.
fun payoutSurfaceKey(
    payoutKey: String,
    fromPayoutsPage: Boolean,
): String = "surface_${if (fromPayoutsPage) "page_" else ""}${payoutKeyPrefix(payoutKey)}"

const val SHEET_MENU_SURFACE_KEY = "surface_menu"

// A type's history sheet grows out of the avatar that was tapped, on one particular bubble.
fun avatarSurfaceKey(transactionId: Long?): String = "surface_avatar_$transactionId"
