package com.sameerasw.balance.ui.components

import android.text.format.DateFormat
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.TimePickerDialogDefaults
import androidx.compose.material3.TimePickerDisplayMode
import androidx.compose.material3.TimeScroll
import androidx.compose.material3.isInputValid
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.ui.sheets.LocalSheetAnimatedVisibilityScope
import com.sameerasw.balance.ui.sheets.sheetSharedContainer
import com.sameerasw.balance.utils.HapticUtil
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

// In-window pickers that grow out of the chip or pill that opened them and shrink back into it.
// Material's picker dialogs open in their own window, where shared elements can't reach, so these
// draw the same pickers in a card inside the current window instead.

// The chip or pill a picker opens from. While the picker for [id] is open it hides here so its shape
// can morph into the picker card; an invisible copy keeps its space so nothing around it moves.
// [modifier] is applied outside, so shared elements it carries for other transitions keep working.
@Composable
fun <T> MorphSource(
    transition: Transition<T?>,
    id: T,
    sharedKey: String,
    shape: Shape,
    modifier: Modifier = Modifier,
    // Which open states this source is hidden for; by default only its own [id].
    isOpen: (T?) -> Boolean = { it == id },
    content: @Composable (Modifier) -> Unit,
) {
    // Clickable Material components pad themselves out to a 48dp touch target; the morph would
    // then target that invisible box instead of the visible chip and leave a gap before snapping.
    // Turning that padding off here makes the measured bounds match what's drawn.
    Box(modifier = modifier) {
        CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides Dp.Unspecified) {
            if (isOpen(transition.currentState) || isOpen(transition.targetState)) {
                CompositionLocalProvider(LocalSheetAnimatedVisibilityScope provides null) {
                    content(Modifier.alpha(0f))
                }
            }
            transition.AnimatedVisibility(visible = { !isOpen(it) }, enter = fadeIn(), exit = fadeOut()) {
                CompositionLocalProvider(LocalSheetAnimatedVisibilityScope provides this) {
                    content(Modifier.sheetSharedContainer(sharedKey, shape))
                }
            }
        }
    }
}

// Dimmed backdrop plus the picker card for whichever source is open. Place it in a Box over the
// area it should cover; tapping the backdrop calls [onDismiss].
@Composable
fun <T> BoxScope.MorphOverlay(
    transition: Transition<T?>,
    sharedKey: (T) -> String,
    shape: Shape,
    onDismiss: () -> Unit,
    content: @Composable (shown: T, cardModifier: Modifier) -> Unit,
) {
    // Back closes the open picker before anything behind it, with a predictive preview: the card
    // narrows and leans away from the swiped edge. It changes the card's real bounds, so on release the
    // morph back into the chip starts from where the card is.
    val backProgress = remember { Animatable(0f) }
    var backFromLeftEdge by remember { mutableStateOf(true) }
    val backScope = rememberCoroutineScope()
    val isFullyClosed = transition.currentState == null && transition.targetState == null
    LaunchedEffect(isFullyClosed) {
        if (isFullyClosed) backProgress.snapTo(0f)
    }
    PredictiveBackHandler(enabled = transition.targetState != null) { events ->
        try {
            events.collect { event ->
                backFromLeftEdge = event.swipeEdge == BackEventCompat.EDGE_LEFT
                backProgress.snapTo(event.progress)
            }
            onDismiss()
        } catch (e: CancellationException) {
            backScope.launch { backProgress.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
            throw e
        }
    }
    val backModifier =
        Modifier.layout { measurable, constraints ->
            val progress = backProgress.value
            val narrowPx = (constraints.maxWidth * BACK_WIDTH_DROP * progress).roundToInt()
            val placeable =
                measurable.measure(
                    constraints.copy(
                        minWidth = (constraints.minWidth - narrowPx).coerceAtLeast(0),
                        maxWidth = (constraints.maxWidth - narrowPx).coerceAtLeast(0),
                    ),
                )
            val leanPx = (if (backFromLeftEdge) 1f else -1f) * BACK_LEAN.toPx() * progress
            layout(placeable.width, placeable.height) {
                placeable.place(x = leanPx.roundToInt(), y = 0)
            }
        }

    transition.AnimatedVisibility(
        visible = { it != null },
        modifier = Modifier.matchParentSize(),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(BottomSheetDefaults.ScrimColor)
                    .clickable(interactionSource = null, indication = null, onClick = onDismiss),
        )
    }
    transition.AnimatedVisibility(
        visible = { it != null },
        modifier =
            Modifier
                .align(Alignment.Center)
                .padding(horizontal = 16.dp),
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        // While closing the target is already null; keep drawing what was open.
        val shown = transition.targetState ?: transition.currentState ?: return@AnimatedVisibility
        CompositionLocalProvider(LocalSheetAnimatedVisibilityScope provides this) {
            content(shown, backModifier.sheetSharedContainer(sharedKey(shown), shape))
        }
    }
}

private const val BACK_WIDTH_DROP = 0.1f
private val BACK_LEAN = 16.dp

// Changes only the date of [initialMillis], keeping its time of day. With [confirmOnPick] there are no
// buttons: tapping a day confirms it straight away, and dismissing is left to the backdrop.
@Composable
fun DatePickerCard(
    initialMillis: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    confirmOnPick: Boolean = false,
) {
    val view = LocalView.current
    val zone = ZoneId.systemDefault()
    val initial = remember(initialMillis) { Instant.ofEpochMilli(initialMillis).atZone(zone) }
    // DatePicker works in UTC midnights, so the local date is shifted onto UTC before and after.
    val state =
        rememberDatePickerState(
            initialSelectedDateMillis = initial.toLocalDate().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        )

    val confirm: () -> Unit = {
        HapticUtil.performUIHaptic(view)
        state.selectedDateMillis?.let { utcMidnight ->
            val date = Instant.ofEpochMilli(utcMidnight).atZone(ZoneOffset.UTC).toLocalDate()
            onConfirm(initial.with(date).toInstant().toEpochMilli())
        }
    }
    if (confirmOnPick) {
        val initialSelection = remember { state.selectedDateMillis }
        LaunchedEffect(state.selectedDateMillis) {
            if (state.selectedDateMillis != initialSelection) confirm()
        }
    }

    PickerCard(
        modifier = modifier,
        confirmEnabled = state.selectedDateMillis != null,
        onConfirm = confirm,
        onDismiss = onDismiss,
        showActions = !confirmOnPick,
    ) {
        DatePicker(state = state, showModeToggle = false)
    }
}

// Changes only the time of day of [initialMillis], keeping its date. Opens on the scroll wheels.
@Composable
fun TimePickerCard(
    initialMillis: Long,
    onConfirm: (Long) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val zone = ZoneId.systemDefault()
    val initial = remember(initialMillis) { Instant.ofEpochMilli(initialMillis).atZone(zone) }
    val state =
        rememberTimePickerState(
            initialHour = initial.hour,
            initialMinute = initial.minute,
            is24Hour = DateFormat.is24HourFormat(context),
        )
    var isScrollMode by remember { mutableStateOf(true) }
    val displayMode = if (isScrollMode) TimePickerDisplayMode.Scroll else TimePickerDisplayMode.Input

    PickerCard(
        modifier = modifier,
        confirmEnabled = state.isInputValid,
        onConfirm = {
            HapticUtil.performUIHaptic(view)
            val picked = initial.withHour(state.hour).withMinute(state.minute).withSecond(0).withNano(0)
            onConfirm(picked.toInstant().toEpochMilli())
        },
        onDismiss = onDismiss,
        leadingAction = {
            TimePickerDialogDefaults.ScrollDisplayModeToggle(
                onDisplayModeChange = { isScrollMode = !isScrollMode },
                displayMode = displayMode,
            )
        },
    ) {
        Box(modifier = Modifier.padding(24.dp)) {
            if (displayMode == TimePickerDisplayMode.Input) {
                TimeInput(state = state, shapes = TimePickerDefaults.shapes())
            } else {
                TimeScroll(state = state, shapes = TimePickerDefaults.shapes())
            }
        }
    }
}

@Composable
private fun PickerCard(
    confirmEnabled: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    leadingAction: (@Composable () -> Unit)? = null,
    showActions: Boolean = true,
    picker: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = if (showActions) Modifier else Modifier.padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            picker()
            if (showActions) Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 12.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingAction != null) {
                    leadingAction()
                    Box(modifier = Modifier.weight(1f))
                }
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
                TextButton(onClick = onConfirm, enabled = confirmEnabled) { Text(stringResource(R.string.action_done)) }
            }
        }
    }
}
