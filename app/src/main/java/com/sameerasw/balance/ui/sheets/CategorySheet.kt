package com.sameerasw.balance.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.components.TransactionTypeToggle
import com.sameerasw.balance.ui.core.sheets.BalanceBottomSheet
import com.sameerasw.balance.utils.HapticUtil
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun CategorySheet(
    onDismissRequest: () -> Unit,
    onSave: (Category) -> Unit,
    onDelete: (Long) -> Unit,
    category: Category? = null,
    defaultType: TransactionType = TransactionType.WITHDRAWAL,
) {
    val view = LocalView.current
    var name by remember { mutableStateOf(category?.name ?: "") }
    var type by remember { mutableStateOf(category?.type ?: defaultType) }
    val trimmedName = name.trim()

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()
    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current
    val nameFocusRequester = remember { FocusRequester() }

    // Focusing before the sheet settles makes the keyboard race the slide-in animation.
    LaunchedEffect(sheetState) {
        snapshotFlow { sheetState.currentValue == SheetValue.Expanded && sheetState.targetValue == SheetValue.Expanded }
            .first { it }
        if (category == null) nameFocusRequester.requestFocus()
    }

    val close: () -> Unit = {
        focusManager.clearFocus()
        keyboardController?.hide()
        scope
            .launch { sheetState.hide() }
            .invokeOnCompletion { if (!sheetState.isVisible) onDismissRequest() }
    }

    val save = {
        if (trimmedName.isNotEmpty()) {
            HapticUtil.performVirtualKeyHaptic(view)
            onSave(Category(id = category?.id ?: 0, name = trimmedName, type = type, imageUri = category?.imageUri))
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CategoryIcon(
                    category = Category(id = 0, name = trimmedName, type = type),
                    size = 56.dp,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    modifier =
                        Modifier
                            .weight(1f)
                            .focusRequester(nameFocusRequester),
                    label = { Text(stringResource(R.string.category_name)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    keyboardOptions =
                        KeyboardOptions(
                            capitalization = KeyboardCapitalization.Words,
                            imeAction = ImeAction.Done,
                        ),
                    keyboardActions = KeyboardActions(onDone = { save() }),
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
                if (category != null) {
                    FilledTonalIconButton(
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            onDelete(category.id)
                            close()
                        },
                        shapes =
                            IconButtonDefaults.shapes(
                                shape = IconButtonDefaults.largeRoundShape,
                                pressedShape = IconButtonDefaults.largePressedShape,
                            ),
                        colors =
                            IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                        modifier = Modifier.size(BOTTOM_ROW_HEIGHT),
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.rounded_delete_24),
                            contentDescription = stringResource(R.string.action_delete),
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Button(
                    onClick = save,
                    enabled = trimmedName.isNotEmpty(),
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
