package com.sameerasw.balance.ui.features

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.RecurringTransaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.sheets.labelRes
import com.sameerasw.balance.ui.theme.amountColor
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil

// The repeating rules, each with when it next adds a transaction and a button to stop it.
@Composable
fun RecurringList(
    rules: List<RecurringTransaction>,
    categories: List<Category>,
    onStop: (Long) -> Unit,
) {
    val view = LocalView.current
    val categoriesById = categories.associateBy { it.id }
    RoundedCardContainer {
        rules.forEach { rule ->
            val category = rule.categoryId?.let { categoriesById[it] }
            val isDeposit = rule.type == TransactionType.DEPOSIT
            // What it is: the type's name, or the note for a custom type or no type.
            val title =
                when {
                    category != null && !category.isCustom -> category.name
                    rule.note.isNotBlank() -> rule.note
                    else -> stringResource(if (isDeposit) R.string.transaction_type_deposit else R.string.transaction_type_withdraw)
                }
            ListItem(
                modifier = Modifier.fillMaxWidth(),
                leadingContent = {
                    if (category != null) {
                        CategoryIcon(category = category)
                    } else {
                        Box(modifier = Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                            Icon(
                                painter = painterResource(id = R.drawable.rounded_repeat_24),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                },
                overlineContent = { Text(title, maxLines = 1) },
                headlineContent = {
                    Text(
                        text =
                            (if (isDeposit) "+" else "−") + FormatUtil.formatAmount(rule.amountCents) +
                                " · " + stringResource(rule.frequency.labelRes()),
                        color = amountColor(isDeposit),
                        style = MaterialTheme.typography.titleMedium,
                    )
                },
                supportingContent = {
                    Text(
                        text = stringResource(R.string.repeat_next, FormatUtil.formatDate(rule.nextDueAt)),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingContent = {
                    IconButton(
                        onClick = {
                            HapticUtil.performVirtualKeyHaptic(view)
                            onStop(rule.id)
                        },
                    ) {
                        Icon(
                            painter = painterResource(id = R.drawable.rounded_delete_24),
                            contentDescription = stringResource(R.string.repeat_stop),
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                },
                colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceBright),
            )
        }
    }
}
