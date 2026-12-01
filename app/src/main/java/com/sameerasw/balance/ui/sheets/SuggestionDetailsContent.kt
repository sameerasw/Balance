package com.sameerasw.balance.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.RecurringTransaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.components.pastelColor
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.theme.amountColor
import com.sameerasw.balance.ui.theme.readablePastel
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// Details for a suggested repeat: Confirm records it as a transaction at its scheduled time, Stop
// ends the schedule so no further suggestions appear.
@Composable
fun SuggestionDetailsContent(
    rule: RecurringTransaction,
    category: Category?,
    onConfirm: () -> Unit,
    onStop: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDeposit = rule.type == TransactionType.DEPOSIT
    val frequencyLabel = stringResource(rule.frequency.labelRes())
    val title =
        when {
            category != null && !category.isCustom -> category.name
            rule.note.isNotBlank() -> rule.note
            else -> stringResource(if (isDeposit) R.string.transaction_type_deposit else R.string.transaction_type_withdraw)
        }
    val dueDate =
        Instant
            .ofEpochMilli(rule.nextDueAt)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))

    Column(
        modifier =
            Modifier
                .padding(horizontal = 24.dp)
                .padding(top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (category != null) CategoryIcon(category = category, size = 56.dp)
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = category?.let { readablePastel(it.pastelColor) } ?: MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                )
                Text(
                    text = stringResource(R.string.repeat_suggestion, frequencyLabel),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SharedAmount(
            keyPrefix = ruleKeyPrefix(rule.id),
            sign = if (isDeposit) "+" else "−",
            digits = FormatUtil.formatAmount(rule.amountCents),
            signColor = amountColor(isDeposit),
            digitsColor = amountColor(isDeposit),
        )

        RoundedCardContainer {
            SuggestionRow(R.drawable.rounded_calendar_today_24, dueDate)
            SuggestionRow(R.drawable.rounded_schedule_24, FormatUtil.formatTime(context, rule.nextDueAt))
            if (rule.note.isNotBlank() && category?.isCustom != true) {
                SuggestionRow(R.drawable.rounded_description_24, rule.note)
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilledTonalButton(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    onStop()
                },
                shape = MaterialTheme.shapes.extraLarge,
                colors =
                    ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                modifier = Modifier.height(BOTTOM_ROW_HEIGHT),
            ) {
                Text(stringResource(R.string.action_stop))
            }
            Button(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    onConfirm()
                },
                shape = MaterialTheme.shapes.extraLarge,
                modifier =
                    Modifier
                        .weight(1f)
                        .height(BOTTOM_ROW_HEIGHT),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_check_24),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_confirm))
            }
        }
    }
}

@Composable
private fun SuggestionRow(
    iconRes: Int,
    value: String,
) {
    ListItem(
        leadingContent = {
            Icon(
                painter = painterResource(id = iconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
        },
        headlineContent = {
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceBright),
        modifier = Modifier.fillMaxWidth(),
    )
}
