package com.sameerasw.balance.ui.sheets

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionDraft
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.DigitKeypad
import com.sameerasw.balance.ui.components.RollingText
import com.sameerasw.balance.ui.core.pickers.SegmentedPicker
import com.sameerasw.balance.ui.core.sheets.BalanceBottomSheet
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil
import kotlinx.coroutines.launch

@Composable
fun AddTransactionSheet(
    onDismissRequest: () -> Unit,
    onSave: (type: TransactionType, amountCents: Long, note: String) -> Unit,
    onDraftChange: (TransactionDraft?) -> Unit = {},
    transaction: Transaction? = null,
) {
    val view = LocalView.current
    var type by remember { mutableStateOf(transaction?.type ?: TransactionType.WITHDRAWAL) }
    var amountText by remember { mutableStateOf(transaction?.let { FormatUtil.amountToInput(it.amountCents) } ?: "") }
    var note by remember { mutableStateOf(transaction?.note ?: "") }
    val amountCents = FormatUtil.parseAmountToCents(amountText)
    var isNoteFocused by remember { mutableStateOf(false) }
    val typeLabels = TransactionType.entries.associateWith { stringResource(it.labelRes()) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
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
        if (amountCents != null) {
            HapticUtil.performVirtualKeyHaptic(view)
            onSave(type, amountCents, note.trim())
            close()
        }
    }

    BalanceBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
    ) {
        Column(
            modifier =
                Modifier
                    .padding(horizontal = 24.dp)
                    .padding(top = 8.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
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

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .onFocusChanged { isNoteFocused = it.isFocused },
                label = { Text(stringResource(R.string.transaction_note)) },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
            )

            AnimatedVisibility(
                visible = !isNoteFocused,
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
                SegmentedPicker(
                    items = TransactionType.entries,
                    selectedItem = type,
                    onItemSelected = { type = it },
                    labelProvider = { "" },
                    iconProvider = {
                        Icon(
                            painter = painterResource(id = it.iconRes()),
                            contentDescription = typeLabels.getValue(it),
                            modifier = Modifier.size(24.dp),
                        )
                    },
                    modifier = Modifier.width(132.dp),
                    containerColor = Color.Transparent,
                    contentPadding = PaddingValues(0.dp),
                    buttonHeight = BOTTOM_ROW_HEIGHT,
                )
                Button(
                    onClick = save,
                    enabled = amountCents != null,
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
}

private val BOTTOM_ROW_HEIGHT = 56.dp

private fun TransactionType.labelRes(): Int =
    when (this) {
        TransactionType.DEPOSIT -> R.string.transaction_type_deposit
        TransactionType.WITHDRAWAL -> R.string.transaction_type_withdraw
    }

private fun TransactionType.iconRes(): Int =
    when (this) {
        TransactionType.DEPOSIT -> R.drawable.rounded_add_24
        TransactionType.WITHDRAWAL -> R.drawable.rounded_remove_24
    }
