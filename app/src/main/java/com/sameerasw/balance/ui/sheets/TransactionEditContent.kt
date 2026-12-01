package com.sameerasw.balance.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.updateTransition
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.RepeatFrequency
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionDraft
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.CategoryCarousel
import com.sameerasw.balance.ui.components.DatePickerCard
import com.sameerasw.balance.ui.components.DigitKeypad
import com.sameerasw.balance.ui.components.MorphOverlay
import com.sameerasw.balance.ui.components.MorphSource
import com.sameerasw.balance.ui.components.RollingText
import com.sameerasw.balance.ui.components.TimePickerCard
import com.sameerasw.balance.ui.components.TransactionTypeToggle
import com.sameerasw.balance.ui.core.menus.SegmentedDropdownMenu
import com.sameerasw.balance.ui.core.menus.SegmentedDropdownMenuItem
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil
import com.sameerasw.balance.utils.rememberKeyboardVisible

// The add / edit layout of TransactionSheet. Shared-element keys match TransactionDetailsContent so
// the amount, date, time, note and balance move between the two layouts.
@Composable
fun TransactionEditContent(
    // timestamp is null for a new transaction left on "now", so it is stamped at save time.
    // repeat turns the save into a repeating rule that starts from this transaction.
    onSave: (
        type: TransactionType,
        amountCents: Long,
        note: String,
        categoryId: Long?,
        timestamp: Long?,
        repeat: RepeatFrequency?,
    ) -> Unit,
    onDraftChange: (TransactionDraft?) -> Unit = {},
    transaction: Transaction? = null,
    newTransactionType: TransactionType = TransactionType.WITHDRAWAL,
    categories: List<Category> = emptyList(),
    // Live balance including this draft; the header showing it is hidden behind the sheet.
    balanceCents: Long? = null,
    // Namespace for the shared amount digits; a schedule being edited uses its rule's.
    keyPrefix: String = sharedKeyPrefix(transaction?.id),
    initialRepeat: RepeatFrequency? = null,
) {
    val view = LocalView.current
    val context = LocalContext.current
    var type by remember { mutableStateOf(transaction?.type ?: newTransactionType) }
    var amountText by remember { mutableStateOf(transaction?.let { FormatUtil.amountToInput(it.amountCents) } ?: "") }
    var note by remember { mutableStateOf(transaction?.note ?: "") }
    // Kept per sheet rather than per type, so flipping + / − and back restores the pick.
    var pickedCategoryId by remember { mutableStateOf(transaction?.categoryId) }
    var timestamp by remember { mutableStateOf(transaction?.timestamp) }
    // Which pill's picker is open; the pill morphs into it and back.
    var openPicker by remember { mutableStateOf<EditPicker?>(null) }
    var repeat by remember { mutableStateOf(initialRepeat) }
    var showRepeatMenu by remember { mutableStateOf(false) }
    val pickerTransition = updateTransition(openPicker, label = "edit_picker")
    val typeCategories = categories.filter { it.type == type }
    val selectedCategoryId = pickedCategoryId?.takeIf { id -> typeCategories.any { it.id == id } }
    val amountCents = FormatUtil.parseAmountToCents(amountText)
    var isNoteVisible by remember { mutableStateOf(!transaction?.note.isNullOrBlank()) }
    // Custom (nameless) types take their title from the note, so it becomes required.
    val isNoteRequired = typeCategories.firstOrNull { it.id == selectedCategoryId }?.isCustom == true
    val canSave = amountCents != null && (!isNoteRequired || note.isNotBlank())
    LaunchedEffect(isNoteRequired) {
        if (isNoteRequired) isNoteVisible = true
    }

    val focusManager = LocalFocusManager.current

    val amountDescription = stringResource(R.string.transaction_amount) + " " + amountText.ifEmpty { "0" }

    val currentOnDraftChange by rememberUpdatedState(onDraftChange)
    LaunchedEffect(type, amountCents) {
        currentOnDraftChange(amountCents?.let { TransactionDraft(type, it) })
    }

    val updateAmount: (String) -> Unit = { next ->
        if (FormatUtil.isValidAmountInput(next)) amountText = next
    }

    val save = {
        if (canSave && amountCents != null) {
            HapticUtil.performVirtualKeyHaptic(view)
            focusManager.clearFocus()
            onSave(type, amountCents, note.trim(), selectedCategoryId, timestamp, repeat)
        }
    }

    // Read inside the sheet so it reflects the sheet's own window, where the keyboard opens.
    // The keypad follows the keyboard rather than the note's focus: closing the keyboard with back
    // or a swipe keeps the note focused, which used to leave the keypad hidden for good.
    val isKeyboardVisible by rememberKeyboardVisible()
    LaunchedEffect(isKeyboardVisible) {
        if (!isKeyboardVisible) focusManager.clearFocus()
    }

    Box {
        Column(
            modifier =
                Modifier
                    .onDragUp {
                        if (!isNoteVisible) {
                            HapticUtil.performLightHaptic(view)
                            isNoteVisible = true
                        }
                    }.padding(horizontal = 24.dp)
                    .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (balanceCents != null) {
                BalanceChip(
                    balanceCents = balanceCents,
                    modifier =
                        Modifier
                            .align(Alignment.CenterHorizontally)
                            .sheetSharedBounds(SHARED_BALANCE),
                )
            }

            val accent =
                if (type == TransactionType.DEPOSIT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error

            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = null,
                            indication = null,
                        ) { focusManager.clearFocus() }
                        .clearAndSetSemantics { contentDescription = amountDescription }
                        .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SharedAmount(
                    keyPrefix = keyPrefix,
                    sign = if (type == TransactionType.DEPOSIT) "+" else "−",
                    digits = FormatUtil.formatInputForDisplay(amountText),
                    signColor = accent,
                    digitsColor = if (amountText.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
            }

            // Date and time are separate pills since the date is what usually changes. Wraps when the
            // repeat pill makes the row too wide.
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MorphSource(
                    transition = pickerTransition,
                    id = EditPicker.DATE,
                    sharedKey = EditPicker.DATE.sharedKey,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.sheetSharedBounds(SHARED_DATE),
                ) { pillModifier ->
                    DateTimePill(
                        modifier = pillModifier,
                        iconRes = R.drawable.rounded_calendar_today_24,
                        text = timestamp?.let { FormatUtil.formatDate(it) } ?: stringResource(R.string.transaction_date_today),
                        onClick = {
                            HapticUtil.performUIHaptic(view)
                            focusManager.clearFocus()
                            openPicker = EditPicker.DATE
                        },
                    )
                }
                MorphSource(
                    transition = pickerTransition,
                    id = EditPicker.TIME,
                    sharedKey = EditPicker.TIME.sharedKey,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier = Modifier.sheetSharedBounds(SHARED_TIME),
                ) { pillModifier ->
                    DateTimePill(
                        modifier = pillModifier,
                        iconRes = R.drawable.rounded_schedule_24,
                        text = timestamp?.let { FormatUtil.formatTime(context, it) } ?: stringResource(R.string.transaction_time_now),
                        onClick = {
                            HapticUtil.performUIHaptic(view)
                            focusManager.clearFocus()
                            openPicker = EditPicker.TIME
                        },
                    )
                }
                Box {
                    DateTimePill(
                        iconRes = R.drawable.rounded_repeat_24,
                        text = stringResource(repeat.labelRes()),
                        onClick = {
                            HapticUtil.performUIHaptic(view)
                            focusManager.clearFocus()
                            showRepeatMenu = true
                        },
                    )
                    SegmentedDropdownMenu(
                        expanded = showRepeatMenu,
                        onDismissRequest = { showRepeatMenu = false },
                    ) {
                        (listOf<RepeatFrequency?>(null) + RepeatFrequency.entries).forEach { option ->
                            SegmentedDropdownMenuItem(
                                text = { Text(stringResource(option.labelRes())) },
                                onClick = { repeat = option },
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = isNoteVisible,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .sheetSharedBounds(SHARED_NOTE),
                    label = {
                        Text(stringResource(if (isNoteRequired) R.string.transaction_title else R.string.transaction_note))
                    },
                    isError = isNoteRequired && note.isBlank(),
                    supportingText =
                        if (isNoteRequired) {
                            { Text(stringResource(R.string.transaction_title_required)) }
                        } else {
                            null
                        },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    keyboardOptions =
                        KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done,
                        ),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                )
            }

            if (typeCategories.isNotEmpty()) {
                key(type) {
                    CategoryCarousel(
                        categories = typeCategories,
                        selectedCategoryId = selectedCategoryId,
                        onCategorySelected = { pickedCategoryId = it },
                    )
                }
            }

            AnimatedVisibility(
                visible = !isKeyboardVisible,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                DigitKeypad(
                    onDigit = { digit -> updateAmount(if (amountText == "0") digit.toString() else amountText + digit) },
                    onDecimal = { updateAmount(if (amountText.isEmpty()) "0." else "$amountText.") },
                    onBackspace = { amountText = amountText.dropLast(1) },
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TransactionTypeToggle(
                    type = type,
                    onTypeChange = { type = it },
                    height = BOTTOM_ROW_HEIGHT,
                )
                Button(
                    onClick = save,
                    enabled = canSave,
                    shape = MaterialTheme.shapes.extraLarge,
                    modifier =
                        Modifier
                            .weight(1f)
                            .height(BOTTOM_ROW_HEIGHT),
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.rounded_check_24),
                        contentDescription = stringResource(R.string.action_save),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        // Drawn by the sheet host over the whole screen, so the dim covers everything above the
        // sheet too; falls back to drawing over this layout if there's no host.
        val screenOverlay = LocalScreenOverlaySlot.current
        val pickerOverlay: @Composable BoxScope.() -> Unit = {
            MorphOverlay(
                transition = pickerTransition,
                sharedKey = { picker -> picker.sharedKey },
                shape = MaterialTheme.shapes.extraLarge,
                onDismiss = { openPicker = null },
            ) { picker, cardModifier ->
                val initialMillis = timestamp ?: System.currentTimeMillis()
                val onPicked: (Long) -> Unit = {
                    timestamp = it
                    openPicker = null
                }
                when (picker) {
                    EditPicker.DATE ->
                        DatePickerCard(
                            initialMillis = initialMillis,
                            onConfirm = onPicked,
                            onDismiss = { openPicker = null },
                            modifier = cardModifier,
                        )

                    EditPicker.TIME ->
                        TimePickerCard(
                            initialMillis = initialMillis,
                            onConfirm = onPicked,
                            onDismiss = { openPicker = null },
                            modifier = cardModifier,
                        )
                }
            }
        }
        if (screenOverlay == null) {
            pickerOverlay()
        } else {
            SideEffect { screenOverlay.value = pickerOverlay }
            DisposableEffect(screenOverlay) { onDispose { screenOverlay.value = null } }
        }
    }
}

@Composable
internal fun BalanceChip(
    balanceCents: Long,
    modifier: Modifier = Modifier,
) {
    val label = stringResource(R.string.home_header_caption)
    Surface(
        shape = MaterialTheme.shapes.extraLarge,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = modifier.semantics(mergeDescendants = true) {},
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.rounded_payments_24),
                contentDescription = label,
                modifier = Modifier.size(16.dp),
            )
            RollingText(
                text = FormatUtil.formatAmount(balanceCents),
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = GoogleSansFlexRounded),
            )
        }
    }
}

@Composable
private fun DateTimePill(
    iconRes: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilledTonalButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        modifier = modifier,
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = text, maxLines = 1)
    }
}

// The sign and every amount character are separate shared elements, keyed by position from the left
// within one transaction (keyPrefix), so matching digits travel between the bubble, the details and
// the edit layouts, scaling between their sizes, instead of the whole number fading.
@Composable
fun SharedAmount(
    keyPrefix: String,
    sign: String,
    digits: String,
    signColor: Color,
    digitsColor: Color,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.displayMedium.copy(fontFamily = GoogleSansFlexRounded),
    // Off, it lays out exactly the same but shares nothing, so turning sharing on or off never moves a pixel.
    isShared: Boolean = true,
) {
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        RollingText(
            text = sign,
            style = style,
            color = signColor,
            slotModifier = { if (isShared) Modifier.sheetSharedText("amount_sign_$keyPrefix") else Modifier },
        )
        RollingText(
            text = digits,
            style = style,
            color = digitsColor,
            anchorEnd = false,
            slotModifier = { slotKey ->
                if (isShared) Modifier.sheetSharedText("amount_char_${keyPrefix}_$slotKey") else Modifier
            },
        )
    }
}
internal const val SHARED_BALANCE = "balance"
internal const val SHARED_DATE = "date"
internal const val SHARED_TIME = "time"
internal const val SHARED_NOTE = "note"

internal fun RepeatFrequency?.labelRes(): Int =
    when (this) {
        null -> R.string.repeat_never
        RepeatFrequency.DAILY -> R.string.repeat_daily
        RepeatFrequency.WEEKLY -> R.string.repeat_weekly
        RepeatFrequency.MONTHLY -> R.string.repeat_monthly
        RepeatFrequency.YEARLY -> R.string.repeat_yearly
    }

private enum class EditPicker(val sharedKey: String) {
    DATE("edit_picker_date"),
    TIME("edit_picker_time"),
}

internal val BOTTOM_ROW_HEIGHT = 56.dp

// Watches for an upward drag without consuming it, so the sheet's own drag-to-dismiss and the
// keypad keep working; the sheet is already fully expanded, so dragging up has no other effect.
// Fires on release rather than mid-drag: resizing the sheet while its own drag is in progress can
// leave it stuck between anchors and unresponsive.
private fun Modifier.onDragUp(onDragUp: () -> Unit): Modifier =
    pointerInput(Unit) {
        val threshold = DRAG_UP_THRESHOLD.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var totalDy = 0f
            var passedThreshold = false
            while (true) {
                val change =
                    awaitPointerEvent(PointerEventPass.Initial).changes.firstOrNull { it.id == down.id } ?: break
                totalDy += change.positionChange().y
                if (totalDy < -threshold) passedThreshold = true
                if (!change.pressed) {
                    if (passedThreshold) onDragUp()
                    break
                }
            }
        }
    }

private val DRAG_UP_THRESHOLD = 48.dp
