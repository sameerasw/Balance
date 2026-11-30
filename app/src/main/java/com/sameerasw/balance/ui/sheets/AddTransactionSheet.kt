package com.sameerasw.balance.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.core.pickers.SegmentedPicker
import com.sameerasw.balance.ui.core.sheets.BalanceBottomSheet
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun AddTransactionSheet(
    onDismissRequest: () -> Unit,
    onSave: (type: TransactionType, amountCents: Long, note: String) -> Unit,
    initialType: TransactionType = TransactionType.DEPOSIT,
) {
    val view = LocalView.current
    var type by remember { mutableStateOf(initialType) }
    var amountText by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    val amountCents = FormatUtil.parseAmountToCents(amountText)
    val amountFocusRequester = remember { FocusRequester() }
    val typeLabels = TransactionType.entries.associateWith { stringResource(it.labelRes()) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Focusing before the sheet settles makes the keyboard race the slide-in animation.
    LaunchedEffect(sheetState) {
        snapshotFlow { sheetState.currentValue == SheetValue.Expanded && sheetState.targetValue == SheetValue.Expanded }
            .first { it }
        amountFocusRequester.requestFocus()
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
            Text(
                text = stringResource(R.string.transaction_new_title),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
            )

            SegmentedPicker(
                items = TransactionType.entries,
                selectedItem = type,
                onItemSelected = { type = it },
                labelProvider = { typeLabels.getValue(it) },
                iconProvider = {
                    Icon(
                        painter = painterResource(id = it.iconRes()),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                cornerShape = MaterialTheme.shapes.extraLarge.bottomEnd,
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { if (FormatUtil.isValidAmountInput(it)) amountText = it },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .focusRequester(amountFocusRequester),
                label = { Text(stringResource(R.string.transaction_amount)) },
                prefix = {
                    Text(
                        text = if (type == TransactionType.DEPOSIT) "+" else "−",
                        style = MaterialTheme.typography.displaySmall.copy(fontFamily = GoogleSansFlexRounded),
                        color =
                            if (type == TransactionType.DEPOSIT) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.error
                            },
                    )
                },
                textStyle =
                    MaterialTheme.typography.displaySmall.copy(
                        fontFamily = GoogleSansFlexRounded,
                        textAlign = TextAlign.End,
                    ),
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                keyboardOptions =
                    KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Next,
                    ),
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                modifier = Modifier.fillMaxWidth(),
                label = { Text(stringResource(R.string.transaction_note)) },
                singleLine = true,
                shape = MaterialTheme.shapes.large,
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done,
                    ),
                keyboardActions = KeyboardActions(onDone = { save() }),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(
                    onClick = {
                        HapticUtil.performVirtualKeyHaptic(view)
                        close()
                    },
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
                Button(
                    onClick = save,
                    enabled = amountCents != null,
                    shape = MaterialTheme.shapes.extraLarge,
                ) {
                    Text(stringResource(R.string.action_save))
                }
            }
        }
    }
}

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
