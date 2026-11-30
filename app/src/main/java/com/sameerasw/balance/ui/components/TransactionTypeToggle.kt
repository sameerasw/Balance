package com.sameerasw.balance.ui.components

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.core.pickers.SegmentedPicker

// Icon-only + / − picker used at the bottom of the transaction and category sheets.
@Composable
fun TransactionTypeToggle(
    type: TransactionType,
    onTypeChange: (TransactionType) -> Unit,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val labels = TransactionType.entries.associateWith { stringResource(it.labelRes()) }

    SegmentedPicker(
        items = TransactionType.entries,
        selectedItem = type,
        onItemSelected = onTypeChange,
        labelProvider = { "" },
        iconProvider = {
            Icon(
                painter = painterResource(id = it.iconRes()),
                contentDescription = labels.getValue(it),
                modifier = Modifier.size(24.dp),
            )
        },
        modifier = modifier.width(132.dp),
        containerColor = Color.Transparent,
        contentPadding = PaddingValues(0.dp),
        buttonHeight = height,
    )
}

fun TransactionType.labelRes(): Int =
    when (this) {
        TransactionType.DEPOSIT -> R.string.transaction_type_deposit
        TransactionType.WITHDRAWAL -> R.string.transaction_type_withdraw
    }

fun TransactionType.iconRes(): Int =
    when (this) {
        TransactionType.DEPOSIT -> R.drawable.rounded_add_24
        TransactionType.WITHDRAWAL -> R.drawable.rounded_remove_24
    }
