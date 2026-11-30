package com.sameerasw.balance.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.flow.first

/**
 * Per-character counter text: changed characters roll up when the number grows and down when it
 * shrinks. Added characters roll in and removed ones roll out while their width animates.
 * [anchorEnd] keys characters from the right so fixed-width tails (cents) stay put while leading
 * digits change; turn it off for typed input so only the typed or deleted digit animates.
 */
@Composable
fun RollingText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    color: Color = Color.Unspecified,
    anchorEnd: Boolean = true,
    // Extra modifier per character slot, keyed the same way as the slots (used for shared elements).
    slotModifier: @Composable (slotKey: Int) -> Modifier = { Modifier },
) {
    val tracker = remember { DirectionTracker() }
    val rollDown = tracker.update(text)
    val sign = if (rollDown) -1 else 1

    val current = LinkedHashMap<Int, Char>(text.length)
    text.forEachIndexed { index, char -> current[if (anchorEnd) text.length - index else index] = char }

    val hasComposed = remember { BooleanHolder() }
    val lastShown = remember { HashMap<Int, Char>() }
    val exiting = remember { mutableStateMapOf<Int, Char>() }

    // Removed slots are rendered under their old key in this same pass, so the node survives and
    // can play its exit; they move into `exiting` afterwards and stay until the exit finishes.
    val removedNow = lastShown.filterKeys { it !in current && it !in exiting }
    val ghosts = (exiting + removedNow).filterKeys { it !in current }

    SideEffect {
        hasComposed.value = true
        exiting.keys.removeAll { it in current }
        exiting.putAll(removedNow)
        lastShown.clear()
        lastShown.putAll(current)
    }

    val slotKeys = (current.keys + ghosts.keys).let { keys -> if (anchorEnd) keys.sortedDescending() else keys.sorted() }

    Row(
        modifier =
            modifier
                .clipToBounds()
                .clearAndSetSemantics { contentDescription = text },
    ) {
        slotKeys.forEach { slotKey ->
            key(slotKey) {
                val isVisible = slotKey in current
                val char = current[slotKey] ?: ghosts.getValue(slotKey)
                val visibility = remember { MutableTransitionState(!hasComposed.value) }
                visibility.targetState = isVisible

                if (!isVisible) {
                    LaunchedEffect(visibility) {
                        snapshotFlow { visibility.isIdle && !visibility.currentState }.first { it }
                        exiting.remove(slotKey)
                    }
                }

                AnimatedVisibility(
                    visibleState = visibility,
                    modifier = slotModifier(slotKey),
                    enter = expandHorizontally(sizeSpring()) + slideInVertically(rollSpring()) { sign * it } + fadeIn(),
                    exit = shrinkHorizontally(sizeSpring()) + slideOutVertically(rollSpring()) { -sign * it } + fadeOut(),
                ) {
                    AnimatedContent(
                        targetState = char,
                        transitionSpec = {
                            (slideInVertically(rollSpring()) { sign * it } + fadeIn())
                                .togetherWith(slideOutVertically(rollSpring()) { -sign * it } + fadeOut())
                                .using(SizeTransform(clip = true))
                        },
                        label = "roll",
                    ) { Text(text = it.toString(), style = style, color = color, maxLines = 1) }
                }
            }
        }
    }
}

private fun rollSpring() = spring<IntOffset>(dampingRatio = 0.8f, stiffness = 500f)

private fun sizeSpring() = spring<IntSize>(dampingRatio = 0.8f, stiffness = 500f)

private class BooleanHolder {
    var value = false
}

private class DirectionTracker {
    private var last: String? = null
    private var down = false

    fun update(text: String): Boolean {
        val previous = last
        if (previous != null && previous != text) {
            val old = previous.toSignedNumberOrNull()
            val new = text.toSignedNumberOrNull()
            if (old != null && new != null && old != new) down = new < old
        }
        last = text
        return down
    }

    private fun String.toSignedNumberOrNull(): Long? {
        val digits = filter(Char::isDigit).toLongOrNull() ?: return null
        return if (trimStart().startsWith("-") || trimStart().startsWith("−")) -digits else digits
    }
}
