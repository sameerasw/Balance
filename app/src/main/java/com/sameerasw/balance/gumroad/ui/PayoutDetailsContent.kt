package com.sameerasw.balance.gumroad.ui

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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SplitButtonDefaults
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
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.ui.core.cards.IconToggleItem
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.sheets.BOTTOM_ROW_HEIGHT
import com.sameerasw.balance.ui.sheets.SharedAmount
import com.sameerasw.balance.ui.sheets.payoutKeyPrefix
import com.sameerasw.balance.ui.theme.amountColor
import com.sameerasw.balance.utils.FormatUtil
import com.sameerasw.balance.utils.HapticUtil

@Composable
fun PayoutDetailsContent(
    payout: GumroadPayout,
    category: Category?,
    fromPayoutsPage: Boolean,
    linkedDeposit: Transaction?,
    candidates: List<Transaction>,
    onShowDeposit: (Transaction) -> Unit,
    onLink: (Transaction) -> Unit,
    onUnlink: () -> Unit,
    onAddDeposit: () -> Unit,
) {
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
            GumroadIcon(category = category, size = 56.dp, source = payout.source)
            Column {
                Text(
                    text = stringResource(payout.source.titleRes),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = stringResource(payout.statusRes()),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SharedAmount(
            keyPrefix = payoutKeyPrefix(payout.key),
            sign = "+",
            digits = if (fromPayoutsPage) GumroadFormat.money(payout.amountCents, payout.currency) else GumroadFormat.timelineAmount(payout),
            signColor = amountColor(isDeposit = true),
            digitsColor = amountColor(isDeposit = true),
            style = MaterialTheme.typography.displaySmall,
            isShared = !fromPayoutsPage,
        )

        RoundedCardContainer {
            DetailItem(
                label = stringResource(if (payout.isUpcoming) R.string.gumroad_expected else R.string.gumroad_date),
                value = GumroadFormat.date(payout.createdAt),
                iconRes = R.drawable.rounded_calendar_today_24,
            )
            payout.destination?.let {
                DetailItem(
                    label = stringResource(R.string.gumroad_paid_to),
                    value = it,
                    iconRes = R.drawable.rounded_account_balance_24,
                )
            }
        }

        when {
            linkedDeposit != null -> LinkedDeposit(linkedDeposit, onShowDeposit, onUnlink)
            payout.isCompleted || payout.isInFlight ->
                UnlinkedPayout(
                    candidates = candidates,
                    canAddDeposit = payout.isInHomeCurrency,
                    onLink = onLink,
                    onDismiss = onUnlink,
                    onAddDeposit = onAddDeposit,
                )
        }
    }
}

@Composable
private fun LinkedDeposit(
    deposit: Transaction,
    onShowDeposit: (Transaction) -> Unit,
    onUnlink: () -> Unit,
) {
    SheetLabel(R.string.gumroad_linked)
    RoundedCardContainer {
        DepositItem(deposit = deposit, onClick = { onShowDeposit(deposit) }, trailingIconRes = R.drawable.rounded_arrow_forward_24)
        IconToggleItem(
            iconRes = R.drawable.rounded_close_24,
            title = stringResource(R.string.gumroad_unlink),
            showToggle = false,
            onClick = onUnlink,
        )
    }
}

@Composable
private fun UnlinkedPayout(
    candidates: List<Transaction>,
    canAddDeposit: Boolean,
    onLink: (Transaction) -> Unit,
    onDismiss: () -> Unit,
    onAddDeposit: () -> Unit,
) {
    val view = LocalView.current
    if (candidates.isNotEmpty()) {
        SheetLabel(R.string.gumroad_pick_deposit)
        RoundedCardContainer {
            candidates.forEach { deposit ->
                DepositItem(deposit = deposit, onClick = { onLink(deposit) }, trailingIconRes = R.drawable.rounded_add_24)
            }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(SplitButtonDefaults.Spacing),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val dismissColors =
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        val dismiss = {
            HapticUtil.performVirtualKeyHaptic(view)
            onDismiss()
        }
        if (!canAddDeposit) {
            Button(
                onClick = dismiss,
                colors = dismissColors,
                modifier =
                    Modifier
                        .weight(1f)
                        .height(BOTTOM_ROW_HEIGHT),
            ) {
                Text(stringResource(R.string.gumroad_dont_link))
            }
            return@Row
        }
        SplitButtonDefaults.LeadingButton(
            onClick = dismiss,
            shapes = SplitButtonDefaults.leadingButtonShapesFor(BOTTOM_ROW_HEIGHT),
            colors = dismissColors,
            modifier = Modifier.size(width = 80.dp, height = BOTTOM_ROW_HEIGHT),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.rounded_close_24),
                contentDescription = stringResource(R.string.gumroad_dont_link),
                modifier = Modifier.size(20.dp),
            )
        }
        SplitButtonDefaults.TrailingButton(
            onClick = {
                HapticUtil.performVirtualKeyHaptic(view)
                onAddDeposit()
            },
            shapes = SplitButtonDefaults.trailingButtonShapesFor(BOTTOM_ROW_HEIGHT),
            modifier =
                Modifier
                    .weight(1f)
                    .height(BOTTOM_ROW_HEIGHT),
        ) {
            Icon(
                painter = painterResource(id = R.drawable.rounded_add_24),
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(stringResource(R.string.gumroad_add_deposit))
        }
    }
}

@Composable
private fun DepositItem(
    deposit: Transaction,
    onClick: () -> Unit,
    trailingIconRes: Int,
) {
    IconToggleItem(
        iconRes = R.drawable.rounded_account_balance_24,
        title = "+${FormatUtil.formatAmount(deposit.amountCents)}",
        description = listOf(FormatUtil.formatDate(deposit.timestamp), deposit.note).filter { it.isNotBlank() }.joinToString(" · "),
        showToggle = false,
        onClick = onClick,
        trailingIcon = {
            Icon(
                painter = painterResource(id = trailingIconRes),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        },
    )
}

@Composable
private fun SheetLabel(textRes: Int) {
    Text(
        text = stringResource(textRes),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 8.dp),
    )
}
