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
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.components.labelRes
import com.sameerasw.balance.ui.components.pastelColor
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.core.sheets.BalanceBottomSheet
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.ui.theme.amountColor
import com.sameerasw.balance.ui.theme.readablePastel
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// Everything known about one transaction, with a shortcut into editing it.
@Composable
fun TransactionDetailsSheet(
    transaction: Transaction,
    category: Category?,
    balanceAfterCents: Long,
    onEdit: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val isDeposit = transaction.type == TransactionType.DEPOSIT
    val typeLabel = stringResource(transaction.type.labelRes())
    // Custom (nameless) types are titled by the note, matching the chat bubble.
    val title =
        when {
            category == null -> typeLabel
            category.isCustom -> transaction.note.ifBlank { stringResource(R.string.category_custom) }
            else -> category.name
        }
    val fullDate =
        Instant
            .ofEpochMilli(transaction.timestamp)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL))

    BalanceBottomSheet(onDismissRequest = onDismissRequest) {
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
                if (category != null) {
                    CategoryIcon(category = category, size = 56.dp)
                }
                Column {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        color = category?.let { readablePastel(it.pastelColor) } ?: MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                    )
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Text(
                text = (if (isDeposit) "+" else "−") + FormatUtil.formatAmount(transaction.amountCents),
                style = MaterialTheme.typography.displayMedium.copy(fontFamily = GoogleSansFlexRounded),
                color = amountColor(isDeposit),
                maxLines = 1,
            )

            RoundedCardContainer {
                DetailRow(iconRes = R.drawable.rounded_calendar_today_24) {
                    DetailValue(fullDate)
                }
                DetailRow(iconRes = R.drawable.rounded_schedule_24) {
                    DetailValue(FormatUtil.formatTime(context, transaction.timestamp))
                }
                if (transaction.note.isNotBlank()) {
                    DetailRow(
                        iconRes = R.drawable.rounded_description_24,
                        label = stringResource(R.string.transaction_note),
                    ) {
                        DetailValue(transaction.note)
                    }
                }
                // The balance just before this transaction, then right after it.
                DetailRow(iconRes = R.drawable.rounded_payments_24) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DetailValue(FormatUtil.formatAmount(balanceAfterCents - transaction.signedAmountCents))
                        Icon(
                            painter = painterResource(id = R.drawable.rounded_arrow_forward_24),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                        DetailValue(FormatUtil.formatAmount(balanceAfterCents))
                    }
                }
            }

            Button(
                onClick = {
                    HapticUtil.performVirtualKeyHaptic(view)
                    onEdit()
                },
                shape = MaterialTheme.shapes.extraLarge,
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(BOTTOM_ROW_HEIGHT),
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.rounded_edit_24),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.action_edit))
            }
        }
    }
}

@Composable
private fun DetailRow(
    iconRes: Int,
    label: String? = null,
    content: @Composable () -> Unit,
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
        overlineContent =
            label?.let {
                {
                    Text(
                        text = it,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            },
        headlineContent = content,
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceBright),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun DetailValue(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface,
    )
}
