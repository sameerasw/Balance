package com.sameerasw.balance.ui.components

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.material3.SplitButtonLayout
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.utils.HapticUtil

// Split button for adding a transaction: + on the left opens a new deposit, − on the right a new
// withdrawal, so the sheet starts on the right side without touching its toggle.
@Composable
fun NewTransactionButtons(
    onAdd: (TransactionType) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val iconSize = SplitButtonDefaults.leadingButtonIconSizeFor(NewTransactionButtonsHeight)

    SplitButtonLayout(
        modifier = modifier,
        leadingButton = {
            SplitButtonDefaults.LeadingButton(
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onAdd(TransactionType.DEPOSIT)
                },
                shapes = SplitButtonDefaults.leadingButtonShapesFor(NewTransactionButtonsHeight),
                modifier = Modifier.size(width = NewTransactionButtonWidth, height = NewTransactionButtonsHeight),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_add_24),
                    contentDescription = stringResource(R.string.transaction_new_deposit),
                    modifier = Modifier.size(iconSize),
                )
            }
        },
        trailingButton = {
            SplitButtonDefaults.TrailingButton(
                onClick = {
                    HapticUtil.performUIHaptic(view)
                    onAdd(TransactionType.WITHDRAWAL)
                },
                shapes = SplitButtonDefaults.trailingButtonShapesFor(NewTransactionButtonsHeight),
                modifier = Modifier.size(width = NewTransactionButtonWidth, height = NewTransactionButtonsHeight),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_remove_24),
                    contentDescription = stringResource(R.string.transaction_new_withdrawal),
                    modifier = Modifier.size(iconSize),
                )
            }
        },
    )
}

val NewTransactionButtonsHeight = 56.dp

// Width of each half of the split button.
private val NewTransactionButtonWidth = 88.dp

// Gap between the buttons and the navigation bar. Home uses both values to keep its header clear of them.
val NewTransactionButtonsBottomMargin = 24.dp
