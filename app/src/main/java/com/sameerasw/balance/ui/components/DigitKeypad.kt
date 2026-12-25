package com.sameerasw.balance.ui.components

import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonGroup
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil
import kotlinx.coroutines.delay

private sealed interface KeypadKey {
    data class Digit(val value: Char) : KeypadKey

    data object Decimal : KeypadKey

    data object Backspace : KeypadKey
}

private val KEYPAD_ROWS =
    listOf(
        listOf(KeypadKey.Digit('1'), KeypadKey.Digit('2'), KeypadKey.Digit('3')),
        listOf(KeypadKey.Digit('4'), KeypadKey.Digit('5'), KeypadKey.Digit('6')),
        listOf(KeypadKey.Digit('7'), KeypadKey.Digit('8'), KeypadKey.Digit('9')),
        listOf(KeypadKey.Decimal, KeypadKey.Digit('0'), KeypadKey.Backspace),
    )

@Composable
fun DigitKeypad(
    onDigit: (Char) -> Unit,
    onDecimal: () -> Unit,
    onBackspace: () -> Unit,
    modifier: Modifier = Modifier,
    keyHeight: Dp = 64.dp,
    showDecimal: Boolean = true,
) {
    Column(
        modifier =
            modifier
                .fillMaxWidth()
                // Consume drags so swiping across the keys doesn't pull the parent sheet down.
                .pointerInput(Unit) { detectDragGestures { change, _ -> change.consume() } },
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        KEYPAD_ROWS.forEach { row ->
            ButtonGroup(
                overflowIndicator = {},
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(keyHeight),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                row.forEach { key ->
                    customItem(
                        buttonGroupContent = {
                            val interaction = remember { MutableInteractionSource() }
                            val keyModifier =
                                Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                                    .animateWidth(interaction)
                            when (key) {
                                is KeypadKey.Digit ->
                                    KeypadTextKey(
                                        label = FormatUtil.formatCount(key.value.digitToInt()),
                                        onClick = { onDigit(key.value) },
                                        interaction = interaction,
                                        modifier = keyModifier,
                                    )

                                KeypadKey.Decimal ->
                                    KeypadTextKey(
                                        label = FormatUtil.decimalSeparator.toString(),
                                        onClick = onDecimal,
                                        interaction = interaction,
                                        enabled = showDecimal,
                                        modifier = keyModifier,
                                    )

                                KeypadKey.Backspace ->
                                    KeypadBackspaceKey(
                                        onBackspace = onBackspace,
                                        interaction = interaction,
                                        modifier = keyModifier,
                                    )
                            }
                        },
                        menuContent = {},
                    )
                }
            }
        }
    }
}

@Composable
private fun KeypadTextKey(
    label: String,
    onClick: () -> Unit,
    interaction: MutableInteractionSource,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val view = LocalView.current
    FilledTonalIconButton(
        onClick = {
            HapticUtil.performUIHaptic(view)
            onClick()
        },
        shapes = keyShapes(),
        enabled = enabled,
        interactionSource = interaction,
        colors =
            IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
                disabledContainerColor = Color.Transparent,
                disabledContentColor = Color.Transparent,
            ),
        modifier = modifier,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.headlineSmall.copy(fontFamily = GoogleSansFlexRounded),
        )
    }
}

@Composable
private fun KeypadBackspaceKey(
    onBackspace: () -> Unit,
    interaction: MutableInteractionSource,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val isPressed by interaction.collectIsPressedAsState()
    val currentOnBackspace by rememberUpdatedState(onBackspace)
    val repeatState = remember { BackspaceRepeatState() }

    // Taps delete through onClick; holding past the start delay repeats here. The flag stops the
    // release click from deleting one extra character after a repeat run.
    LaunchedEffect(isPressed) {
        if (isPressed) {
            repeatState.repeated = false
            delay(BACKSPACE_REPEAT_START_MS)
            repeatState.repeated = true
            while (true) {
                HapticUtil.performLightHaptic(view)
                currentOnBackspace()
                delay(BACKSPACE_REPEAT_INTERVAL_MS)
            }
        }
    }

    FilledTonalIconButton(
        onClick = {
            if (!repeatState.repeated) {
                HapticUtil.performUIHaptic(view)
                currentOnBackspace()
            }
            repeatState.repeated = false
        },
        shapes = keyShapes(),
        interactionSource = interaction,
        colors =
            IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(id = R.drawable.rounded_backspace_24),
            contentDescription = stringResource(R.string.keypad_backspace),
            modifier = Modifier.size(26.dp),
        )
    }
}

private class BackspaceRepeatState {
    var repeated = false
}

@Composable
private fun keyShapes() =
    IconButtonDefaults.shapes(
        shape = IconButtonDefaults.largeRoundShape,
        pressedShape = IconButtonDefaults.largePressedShape,
    )

private const val BACKSPACE_REPEAT_START_MS = 450L
private const val BACKSPACE_REPEAT_INTERVAL_MS = 70L
