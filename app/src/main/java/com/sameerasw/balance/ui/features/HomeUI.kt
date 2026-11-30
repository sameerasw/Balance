package com.sameerasw.balance.ui.features

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.ui.components.PullTitleHeader
import com.sameerasw.balance.ui.components.PullTitleText
import com.sameerasw.balance.ui.components.rememberPullTitleHeaderState
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.FormatUtil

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
fun HomeScreen(balanceCents: Long) {
    val headerState = rememberPullTitleHeaderState()

    ScreenColumn(nestedScrollConnection = headerState.nestedScrollConnection) {
        PullTitleHeader(
            title = FormatUtil.formatAmount(balanceCents),
            caption = stringResource(R.string.home_header_caption),
            state = headerState,
        )

        SectionLabel(stringResource(R.string.home_section_accounts))

        RoundedCardContainer {
            IconToggleItem(
                iconRes = R.drawable.rounded_account_balance_24,
                title = stringResource(R.string.home_empty_accounts_title),
                description = stringResource(R.string.home_empty_accounts_desc),
                showToggle = false,
            )
        }
    }
}

@Composable
fun ActivityScreen(
    monthInCents: Long,
    monthOutCents: Long,
    transactions: List<Transaction>,
) {
    val headerState = rememberPullTitleHeaderState()

    ScreenColumn(nestedScrollConnection = headerState.nestedScrollConnection) {
        PullTitleHeader(
            caption = stringResource(R.string.nav_activity),
            state = headerState,
        ) { style ->
            PullTitleText(
                text = "+" + FormatUtil.formatAmount(monthInCents),
                style = style,
                color = MaterialTheme.colorScheme.primary,
            )
            PullTitleText(
                text = "−" + FormatUtil.formatAmount(monthOutCents),
                style = style,
                color = MaterialTheme.colorScheme.error,
            )
        }

        SectionLabel(stringResource(R.string.activity_section_recent))

        RoundedCardContainer {
            if (transactions.isEmpty()) {
                IconToggleItem(
                    iconRes = R.drawable.rounded_history_24,
                    title = stringResource(R.string.activity_empty_title),
                    description = stringResource(R.string.activity_empty_desc),
                    showToggle = false,
                )
            } else {
                transactions.forEach { transaction ->
                    TransactionItem(transaction)
                }
            }
        }
    }
}

@Composable
fun TransactionItem(transaction: Transaction) {
    val isDeposit = transaction.type == TransactionType.DEPOSIT
    val accent = if (isDeposit) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error

    ListItem(
        leadingContent = {
            Icon(
                painter = painterResource(id = if (isDeposit) R.drawable.rounded_add_24 else R.drawable.rounded_remove_24),
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(24.dp),
            )
        },
        headlineContent = {
            Text(
                text =
                    transaction.note.ifBlank {
                        stringResource(if (isDeposit) R.string.transaction_type_deposit else R.string.transaction_type_withdraw)
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        },
        supportingContent = {
            Text(
                text = FormatUtil.formatDateTime(transaction.timestamp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        trailingContent = {
            Text(
                text = (if (isDeposit) "+" else "−") + FormatUtil.formatAmount(transaction.amountCents),
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = GoogleSansFlexRounded),
                color = accent,
            )
        },
        colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceBright),
    )
}
