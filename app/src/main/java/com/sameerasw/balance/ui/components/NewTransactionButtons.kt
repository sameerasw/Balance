package com.sameerasw.balance.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.SplitButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.utils.HapticUtil

// The floating button group: + on the left opens a new deposit, − on the right a new withdrawal
// (so the sheet starts on that side), and the app logo between them opens Settings. Built from the
// split button's own leading and trailing buttons, since SplitButtonLayout only takes two.
@Composable
fun NewTransactionButtons(
    onAdd: (TransactionType) -> Unit,
    onSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val iconSize = SplitButtonDefaults.leadingButtonIconSizeFor(NewTransactionButtonsHeight)

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(SplitButtonDefaults.Spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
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

        Button(
            onClick = {
                HapticUtil.performUIHaptic(view)
                onSettings()
            },
            shape = RoundedCornerShape(MIDDLE_CORNER),
            contentPadding = PaddingValues(horizontal = 20.dp),
            modifier = Modifier.height(NewTransactionButtonsHeight),
        ) {
            Icon(
                // The single-colour logo, tinted like the + and − icons.
                painter = painterResource(id = R.drawable.ic_stat_name),
                contentDescription = stringResource(R.string.settings_title),
                modifier = Modifier.size(iconSize),
            )
        }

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
    }
}

val NewTransactionButtonsHeight = 56.dp

// Inner corners matching the split button's own leading and trailing buttons.
private val MIDDLE_CORNER = 4.dp

// Width of each half of the split button.
private val NewTransactionButtonWidth = 88.dp

// Gap between the buttons and the navigation bar. Home uses both values to keep its header clear of them.
val NewTransactionButtonsBottomMargin = 24.dp
