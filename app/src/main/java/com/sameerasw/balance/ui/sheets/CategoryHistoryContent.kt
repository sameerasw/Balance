package com.sameerasw.balance.ui.sheets

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.CategoryIcon
import com.sameerasw.balance.ui.components.pastelColor
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.ui.theme.amountColor
import com.sameerasw.balance.ui.theme.readablePastel
import com.sameerasw.balance.utils.FormatUtil
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

// Every transaction of one type, newest first. Each row shares its surface with the transaction's chat
// bubble, so bubbles on screen fly into their rows as the sheet opens and back as it closes.
@Composable
fun CategoryHistoryContent(
    category: Category,
    transactions: List<Transaction>,
) {
    val sorted = remember(transactions) { transactions.sortedByDescending { it.timestamp } }
    val inCents = sorted.filter { it.type == TransactionType.DEPOSIT }.sumOf { it.amountCents }
    val outCents = sorted.filter { it.type == TransactionType.WITHDRAWAL }.sumOf { it.amountCents }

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
            CategoryIcon(category = category, size = 56.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = category.name.ifBlank { stringResource(R.string.category_custom) },
                    style = MaterialTheme.typography.titleLarge,
                    color = readablePastel(category.pastelColor),
                    maxLines = 1,
                )
                Text(
                    text = pluralStringResource(R.plurals.history_count, sorted.size, sorted.size),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            val style = MaterialTheme.typography.titleMedium.copy(fontFamily = GoogleSansFlexRounded)
            Text(text = "+" + FormatUtil.formatAmount(inCents), style = style, color = amountColor(isDeposit = true))
            Text(text = "−" + FormatUtil.formatAmount(outCents), style = style, color = amountColor(isDeposit = false))
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            sorted.forEach { transaction -> HistoryRow(transaction) }
        }
    }
}

@Composable
private fun HistoryRow(transaction: Transaction) {
    val context = LocalContext.current
    val isDeposit = transaction.type == TransactionType.DEPOSIT
    // Same corners as the chat bubble it morphs from.
    val shape =
        if (isDeposit) {
            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 6.dp)
        } else {
            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 6.dp, bottomStart = 24.dp)
        }
    val date =
        Instant
            .ofEpochMilli(transaction.timestamp)
            .atZone(ZoneId.systemDefault())
            .format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))

    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceBright,
        modifier =
            Modifier
                .fillMaxWidth()
                .sheetSharedContainer(sheetSurfaceKey(transaction.id), shape),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$date · ${FormatUtil.formatTime(context, transaction.timestamp)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                if (transaction.note.isNotBlank()) {
                    Text(
                        text = transaction.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                    )
                }
            }
            Text(
                text = (if (isDeposit) "+" else "−") + FormatUtil.formatAmount(transaction.amountCents),
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = GoogleSansFlexRounded),
                color = amountColor(isDeposit),
                maxLines = 1,
            )
        }
    }
}
