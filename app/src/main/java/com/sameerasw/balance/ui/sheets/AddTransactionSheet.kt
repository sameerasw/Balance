package com.sameerasw.balance.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionDraft
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.CategoryCarousel
import com.sameerasw.balance.ui.components.TransactionDatePickerDialog
import com.sameerasw.balance.ui.components.TransactionTimePickerDialog
import com.sameerasw.balance.ui.components.DigitKeypad
import com.sameerasw.balance.ui.components.RollingText
import com.sameerasw.balance.ui.components.TransactionTypeToggle
import com.sameerasw.balance.ui.core.sheets.BalanceBottomSheet
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil
import com.sameerasw.balance.utils.rememberKeyboardVisible
import kotlinx.coroutines.launch

@Composable
fun AddTransactionSheet(
    onDismissRequest: () -> Unit,
    // timestamp is null for a new transaction left on "now", so it is stamped at save time.
    onSave: (type: TransactionType, amountCents: Long, note: String, categoryId: Long?, timestamp: Long?) -> Unit,
    onDraftChange: (TransactionDraft?) -> Unit = {},
    transaction: Transaction? = null,
    categories: List<Category> = emptyList(),
    // Live balance including this draft; the header showing it is hidden behind the sheet.
    balanceCents: Long? = null,
) {
    val view = LocalView.current
    val context = LocalContext.current
    var type by remember { mutableStateOf(transaction?.type ?: TransactionType.WITHDRAWAL) }
    var amountText by remember { mutableStateOf(transaction?.let { FormatUtil.amountToInput(it.amountCents) } ?: "") }
    var note by remember { mutableStateOf(transaction?.note ?: "") }
    // Kept per sheet rather than per type, so flipping + / − and back restores the pick.
    var pickedCategoryId by remember { mutableStateOf(transaction?.categoryId) }
    var timestamp by remember { mutableStateOf(transaction?.timestamp) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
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

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    val amountDescription = stringResource(R.string.transaction_amount) + " " + amountText.ifEmpty { "0" }

    val currentOnDraftChange by rememberUpdatedState(onDraftChange)
    LaunchedEffect(type, amountCents) {
        currentOnDraftChange(amountCents?.let { TransactionDraft(type, it) })
    }

    val updateAmount: (String) -> Unit = { next ->
        if (FormatUtil.isValidAmountInput(next)) amountText = next
    }

    val close: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        scope
            .launch { sheetState.hide() }
            .invokeOnCompletion { if (!sheetState.isVisible) onDismissRequest() }
    }

    val save = {
        if (canSave && amountCents != null) {
            HapticUtil.performVirtualKeyHaptic(view)
            onSave(type, amountCents, note.trim(), selectedCategoryId, timestamp)
            close()
        }
    }

    // Scrollable so the note row can never push the keypad and save button off a short screen.
    BalanceBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        scrollState = rememberScrollState(),
    ) {
        // Read inside the sheet so it reflects the sheet's own window, where the keyboard opens.
        // The keypad follows the keyboard rather than the note's focus: closing the keyboard with back
        // or a swipe keeps the note focused, which used to leave the keypad hidden for good.
        val isKeyboardVisible by rememberKeyboardVisible()
        LaunchedEffect(isKeyboardVisible) {
            if (!isKeyboardVisible) focusManager.clearFocus()
        }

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
                    modifier = Modifier.align(Alignment.CenterHorizontally),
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
                RollingText(
                    text = if (type == TransactionType.DEPOSIT) "+" else "−",
                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = GoogleSansFlexRounded),
                    color = accent,
                )
                RollingText(
                    text = amountText.ifEmpty { "0" },
                    style = MaterialTheme.typography.displayMedium.copy(fontFamily = GoogleSansFlexRounded),
                    color = if (amountText.isEmpty()) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    anchorEnd = false,
                )
            }

            // Date and time are separate pills since the date is what usually changes.
            Row(
                modifier = Modifier.align(Alignment.CenterHorizontally),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DateTimePill(
                    iconRes = R.drawable.rounded_calendar_today_24,
                    text = timestamp?.let { FormatUtil.formatDate(it) } ?: stringResource(R.string.transaction_date_today),
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        focusManager.clearFocus()
                        showDatePicker = true
                    },
                )
                DateTimePill(
                    iconRes = R.drawable.rounded_schedule_24,
                    text = timestamp?.let { FormatUtil.formatTime(context, it) } ?: stringResource(R.string.transaction_time_now),
                    onClick = {
                        HapticUtil.performUIHaptic(view)
                        focusManager.clearFocus()
                        showTimePicker = true
                    },
                )
            }

            AnimatedVisibility(
                visible = isNoteVisible,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    modifier = Modifier.fillMaxWidth(),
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
    }

    if (showDatePicker) {
        TransactionDatePickerDialog(
            initialMillis = timestamp ?: System.currentTimeMillis(),
            onConfirm = {
                timestamp = it
                showDatePicker = false
            },
            onDismissRequest = { showDatePicker = false },
        )
    }

    if (showTimePicker) {
        TransactionTimePickerDialog(
            initialMillis = timestamp ?: System.currentTimeMillis(),
            onConfirm = {
                timestamp = it
                showTimePicker = false
            },
            onDismissRequest = { showTimePicker = false },
        )
    }
}

@Composable
private fun BalanceChip(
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
) {
    FilledTonalButton(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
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
