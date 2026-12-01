package com.sameerasw.balance.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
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
    onEdit: () -> Unit,
    onSkip: () -> Unit,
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
            SuggestionRow(R.drawable.rounded_calendar_today_24, dueDate, Modifier.sheetSharedBounds(SHARED_DATE))
            SuggestionRow(
                R.drawable.rounded_schedule_24,
                FormatUtil.formatTime(context, rule.nextDueAt),
                Modifier.sheetSharedBounds(SHARED_TIME),
            )
            if (rule.note.isNotBlank() && category?.isCustom != true) {
                SuggestionRow(R.drawable.rounded_description_24, rule.note, Modifier.sheetSharedBounds(SHARED_NOTE))
            }
        }

        // Stop and edit on the left, confirm taking the rest, joined like a split button.
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(SplitButtonDefaults.Spacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SplitButtonDefaults.LeadingButton(
                onClick = {
                    HapticUtil.performHeavyHaptic(view)
                    onStop()
                },
                shapes = SplitButtonDefaults.leadingButtonShapesFor(BOTTOM_ROW_HEIGHT),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                modifier = Modifier.size(width = 80.dp, height = BOTTOM_ROW_HEIGHT),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_stop_24),
                    contentDescription = stringResource(R.string.repeat_stop),
                    modifier = Modifier.size(20.dp),
                )
            }
            Button(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    onEdit()
                },
                shape = RoundedCornerShape(INNER_CORNER),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(width = 56.dp, height = BOTTOM_ROW_HEIGHT),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_edit_24),
                    contentDescription = stringResource(R.string.action_edit),
                    modifier = Modifier.size(20.dp),
                )
            }
            Button(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    onSkip()
                },
                shape = RoundedCornerShape(INNER_CORNER),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                contentPadding = PaddingValues(0.dp),
                modifier = Modifier.size(width = 56.dp, height = BOTTOM_ROW_HEIGHT),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_skip_next_24),
                    contentDescription = stringResource(R.string.action_skip),
                    modifier = Modifier.size(20.dp),
                )
            }
            SplitButtonDefaults.TrailingButton(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    onConfirm()
                },
                shapes = SplitButtonDefaults.trailingButtonShapesFor(BOTTOM_ROW_HEIGHT),
                modifier =
                    Modifier
                        .weight(1f)
                        .height(BOTTOM_ROW_HEIGHT),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_check_24),
                    contentDescription = stringResource(R.string.action_confirm),
                    modifier = Modifier.size(24.dp),
                )
            }
        }
    }
}

@Composable
private fun SuggestionRow(
    iconRes: Int,
    value: String,
    modifier: Modifier = Modifier,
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
        modifier = modifier.fillMaxWidth(),
    )
}

// Inner corners of the middle button, matching the split button halves beside it.
private val INNER_CORNER = 4.dp
