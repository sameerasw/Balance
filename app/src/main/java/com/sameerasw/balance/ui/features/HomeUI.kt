package com.sameerasw.balance.ui.features

import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Category
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.PullTitleHeader
import com.sameerasw.balance.ui.components.rememberPullTitleHeaderState
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil

@Composable
fun ScreenColumn(
    modifier: Modifier = Modifier,
    nestedScrollConnection: NestedScrollConnection? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier =
            modifier
                .fillMaxSize()
                .then(if (nestedScrollConnection != null) Modifier.nestedScroll(nestedScrollConnection) else Modifier)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(
            modifier =
                Modifier.height(
                    WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 8.dp,
                ),
        )
        content()
        Spacer(
            modifier =
                Modifier.height(
                    WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() + 150.dp,
                ),
        )
    }
}

@Composable
fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp),
    )
}

@Composable
fun HomeScreen(
    balanceCents: Long,
    transactions: List<Transaction>,
    categories: List<Category>,
    onTransactionLongClick: (Transaction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val headerState = rememberPullTitleHeaderState()

    ScreenColumn(
        modifier = modifier,
        nestedScrollConnection = headerState.nestedScrollConnection,
    ) {
        PullTitleHeader(
            title = FormatUtil.formatAmount(balanceCents),
            caption = stringResource(R.string.home_header_caption),
            state = headerState,
        )

        if (transactions.isEmpty()) {
            RoundedCardContainer {
                IconToggleItem(
                    iconRes = R.drawable.rounded_history_24,
                    title = stringResource(R.string.home_empty_title),
                    description = stringResource(R.string.home_empty_desc),
                    showToggle = false,
                )
            }
        } else {
            val categoriesById = categories.associateBy { it.id }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                transactions.forEach { transaction ->
                    TransactionBubble(
                        transaction = transaction,
                        category = transaction.categoryId?.let { categoriesById[it] },
                        onLongClick = { onTransactionLongClick(transaction) },
                    )
                }
            }
        }
    }
}

// Deposits sit on the left and withdrawals on the right, like the two sides of a conversation.
@Composable
fun TransactionBubble(
    transaction: Transaction,
    category: Category?,
    onLongClick: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val editLabel = stringResource(R.string.action_edit)
    val isDeposit = transaction.type == TransactionType.DEPOSIT
    val accent = if (isDeposit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    val shape =
        if (isDeposit) {
            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 6.dp)
        } else {
            RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomEnd = 6.dp, bottomStart = 24.dp)
        }
    val textAlign = if (isDeposit) TextAlign.Start else TextAlign.End

    Row(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(
                    start = if (isDeposit) 0.dp else BUBBLE_OPPOSITE_INSET,
                    end = if (isDeposit) BUBBLE_OPPOSITE_INSET else 0.dp,
                ),
        horizontalArrangement = if (isDeposit) Arrangement.Start else Arrangement.End,
    ) {
        Surface(
            shape = shape,
            color = MaterialTheme.colorScheme.surfaceBright,
            modifier =
                Modifier
                    .clip(shape)
                    .combinedClickable(
                        onClickLabel = null,
                        onLongClickLabel = editLabel,
                        onLongClick = {
                            HapticUtil.performHeavyHaptic(view)
                            onLongClick()
                        },
                        hapticFeedbackEnabled = false,
                        onClick = {},
                    ),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                horizontalAlignment = if (isDeposit) Alignment.Start else Alignment.End,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                if (category != null) {
                    Text(
                        text = category.name,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
                Text(
                    text = (if (isDeposit) "+" else "−") + FormatUtil.formatAmount(transaction.amountCents),
                    style = MaterialTheme.typography.headlineSmall.copy(fontFamily = GoogleSansFlexRounded),
                    color = accent,
                    maxLines = 1,
                )
                if (transaction.note.isNotBlank()) {
                    Text(
                        text = transaction.note,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = textAlign,
                    )
                }
                Text(
                    text = FormatUtil.formatDateTime(context, transaction.timestamp),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private val BUBBLE_OPPOSITE_INSET = 56.dp
