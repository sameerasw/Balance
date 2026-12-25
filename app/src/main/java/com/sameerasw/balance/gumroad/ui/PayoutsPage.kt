package com.sameerasw.balance.gumroad.ui

import android.content.Intent
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import coil.compose.AsyncImage
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.GumroadViewModel
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.data.api.UserDto
import com.sameerasw.balance.ui.components.MorphSource
import com.sameerasw.balance.ui.sheets.TransactionSheetTarget
import com.sameerasw.balance.ui.sheets.payoutSurfaceKey
import com.sameerasw.balance.ui.sheets.payoutTarget
import com.sameerasw.balance.ui.theme.GoogleSansFlexRounded
import com.sameerasw.balance.utils.HapticUtil
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun PayoutsPage(
    viewModel: GumroadViewModel,
    sheetTransition: Transition<TransactionSheetTarget?>,
    onPayoutClick: (GumroadPayout) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val payouts = viewModel.payouts
    val user by viewModel.user.collectAsState()
    val isGroupedByMonth by viewModel.isGroupedByMonth.collectAsState()
    val linkedKeys = viewModel.linkedDeposits.keys
    val upcoming = remember(payouts) { payouts.filter { it.isUpcoming }.sortedBy { it.createdAt } }
    val history = remember(payouts) { payouts.filterNot { it.isUpcoming } }
    val byMonth =
        remember(history) {
            val zone = ZoneId.systemDefault()
            history.groupBy { YearMonth.from(Instant.ofEpochMilli(it.createdAt).atZone(zone)) }
        }
    var expandedMonth by rememberSaveable { mutableStateOf<YearMonth?>(null) }

    GumroadRefreshBox(isRefreshing = viewModel.isSyncing, onRefresh = { viewModel.sync(full = true) }) {
        if (payouts.isEmpty()) {
            GumroadPlaceholder(
                isLoading = viewModel.isSyncing,
                error = viewModel.syncError,
                emptyText = stringResource(R.string.gumroad_no_payouts),
                onRetry = { viewModel.sync(full = true) },
            )
            return@GumroadRefreshBox
        }
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = gumroadContentPadding(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item(key = "cards") {
                SummaryCards(upcoming = upcoming, history = history, user = user, onPayoutClick = onPayoutClick)
            }
            viewModel.syncError?.let { error ->
                item(key = "error") {
                    Text(
                        text = error,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                    )
                }
            }
            if (isGroupedByMonth) {
                val months = byMonth.keys.toList()
                val rowCount = months.size + byMonth[expandedMonth].orEmpty().size
                var row = 0
                months.forEach { month ->
                    val monthPayouts = byMonth.getValue(month)
                    val isExpanded = month == expandedMonth
                    val headerShape = segmentShape(row++, rowCount)
                    item(key = "month_$month", contentType = "month") {
                        MonthRow(
                            month = month,
                            payouts = monthPayouts,
                            isExpanded = isExpanded,
                            shape = headerShape,
                            onClick = { expandedMonth = if (isExpanded) null else month },
                            modifier =
                                Modifier
                                    .padding(horizontal = 16.dp)
                                    .animateItem(),
                        )
                    }
                    if (isExpanded) {
                        payoutRows(monthPayouts, row, rowCount, linkedKeys, sheetTransition, onPayoutClick)
                        row += monthPayouts.size
                    }
                }
            } else {
                payoutRows(history, 0, history.size, linkedKeys, sheetTransition, onPayoutClick)
            }
        }
    }
}

fun LazyListScope.payoutRows(
    payouts: List<GumroadPayout>,
    firstRow: Int,
    rowCount: Int,
    linkedKeys: Set<String>,
    sheetTransition: Transition<TransactionSheetTarget?>,
    onPayoutClick: (GumroadPayout) -> Unit,
) {
    itemsIndexed(payouts, key = { _, payout -> payout.key }, contentType = { _, _ -> "payout" }) { index, payout ->
        val shape = segmentShape(firstRow + index, rowCount)
        MorphSource(
            transition = sheetTransition,
            id = payoutTarget(payout.key, fromPayoutsPage = true),
            sharedKey = payoutSurfaceKey(payout.key, fromPayoutsPage = true),
            shape = shape,
            modifier =
                Modifier
                    .padding(horizontal = 16.dp)
                    .animateItem(),
        ) { morphModifier ->
            PayoutRow(
                payout = payout,
                isLinked = payout.key in linkedKeys,
                shape = shape,
                onClick = { onPayoutClick(payout) },
                modifier = morphModifier,
            )
        }
    }
}

@Composable
private fun PayoutRow(
    payout: GumroadPayout,
    isLinked: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SegmentRow(shape = shape, onClick = onClick, modifier = modifier) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = GumroadFormat.money(payout.amountCents, payout.currency),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = GumroadFormat.date(payout.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        if (isLinked) {
            Icon(
                painter = painterResource(id = R.drawable.rounded_account_balance_24),
                contentDescription = stringResource(R.string.gumroad_linked),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
        StatusIcon(payout)
    }
}

@Composable
private fun StatusIcon(payout: GumroadPayout) {
    val (iconRes, color) =
        when {
            payout.isCompleted -> R.drawable.rounded_check_24 to MaterialTheme.colorScheme.primary
            payout.isInFlight -> R.drawable.rounded_schedule_24 to MaterialTheme.colorScheme.tertiary
            else -> R.drawable.rounded_close_24 to MaterialTheme.colorScheme.error
        }
    Box(
        modifier =
            Modifier
                .size(36.dp)
                .background(color.copy(alpha = 0.12f), CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = stringResource(payout.statusRes()),
            tint = color,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun MonthRow(
    month: YearMonth,
    payouts: List<GumroadPayout>,
    isExpanded: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rotation by animateFloatAsState(targetValue = if (isExpanded) 180f else 0f, label = "month_arrow")
    SegmentRow(shape = shape, onClick = onClick, modifier = modifier) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text =
                    totalsByCurrency(payouts)
                        .map { (currency, total) -> GumroadFormat.money(total.cents, currency) }
                        .joinToString(" + ")
                        .ifEmpty { "–" },
                style = MaterialTheme.typography.titleLarge.copy(fontFamily = GoogleSansFlexRounded),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = month.format(DateTimeFormatter.ofPattern("LLLL yyyy", Locale.getDefault())),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            painter = painterResource(id = R.drawable.rounded_keyboard_arrow_down_24),
            contentDescription = stringResource(if (isExpanded) R.string.action_collapse else R.string.action_expand),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier =
                Modifier
                    .size(24.dp)
                    .rotate(rotation),
        )
    }
}

private data class CurrencyTotal(
    val cents: Long,
    val count: Int,
)

// Only money that actually arrived; failed and returned payouts come back in a later one.
private fun totalsByCurrency(payouts: List<GumroadPayout>): Map<String, CurrencyTotal> =
    payouts
        .filter { it.isCompleted }
        .groupBy { it.currency }
        .mapValues { (_, group) -> CurrencyTotal(group.sumOf { it.amountCents }, group.size) }

data class SummaryCard(
    val iconRes: Int,
    val label: String?,
    val value: String,
    val caption: String?,
    val containerColor: Color,
    val contentColor: Color,
    val onClick: (() -> Unit)? = null,
    // Shown in the top right corner
    val pictureUrl: String? = null,
)

@Composable
private fun SummaryCards(
    upcoming: List<GumroadPayout>,
    history: List<GumroadPayout>,
    user: UserDto?,
    onPayoutClick: (GumroadPayout) -> Unit,
) {
    val context = LocalContext.current
    val totals = remember(history) { totalsByCurrency(history) }
    val cards =
        buildList {
            upcoming.forEach { payout ->
                add(
                    SummaryCard(
                        iconRes = R.drawable.rounded_payments_24,
                        label = stringResource(payout.statusRes()),
                        value = GumroadFormat.money(payout.amountCents, payout.currency),
                        caption = GumroadFormat.date(payout.createdAt),
                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        onClick = { onPayoutClick(payout) },
                    ),
                )
            }
            totals.forEach { (currency, total) ->
                add(
                    SummaryCard(
                        iconRes = R.drawable.rounded_savings_24,
                        label = stringResource(R.string.gumroad_total_collected),
                        value = GumroadFormat.money(total.cents, currency),
                        caption = pluralStringResource(R.plurals.gumroad_payout_count, total.count, total.count),
                        containerColor = MaterialTheme.colorScheme.secondaryContainer,
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                )
            }
            user?.name?.let { name ->
                add(
                    SummaryCard(
                        iconRes = R.drawable.rounded_person_24,
                        label = user.twitterHandle?.takeIf { it.isNotBlank() }?.let { "@$it" },
                        value = name,
                        caption = user.bio,
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        onClick =
                            user.url?.let { url ->
                                { runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri())) } }
                            },
                    ),
                )
            }
        }
    SummaryCardPager(cards)
}

@Composable
fun SummaryCardPager(cards: List<SummaryCard>) {
    if (cards.isEmpty()) return

    HorizontalPager(
        state = rememberPagerState { cards.size },
        contentPadding = PaddingValues(horizontal = 16.dp),
        pageSpacing = 4.dp,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
    ) { page ->
        cards.getOrNull(page)?.let { SummaryCardView(it) }
    }
}

@Composable
private fun SummaryCardView(card: SummaryCard) {
    val view = LocalView.current
    Surface(
        onClick = {
            HapticUtil.performUIHaptic(view)
            card.onClick?.invoke()
        },
        enabled = card.onClick != null,
        shape = MaterialTheme.shapes.extraLarge,
        color = card.containerColor,
        contentColor = card.contentColor,
        modifier =
            Modifier
                .fillMaxWidth()
                .height(200.dp),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Icon(
                    painter = painterResource(id = card.iconRes),
                    contentDescription = null,
                    modifier = Modifier.size(32.dp),
                )
                card.pictureUrl?.let {
                    AsyncImage(
                        model = it,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier =
                            Modifier
                                .size(56.dp)
                                .clip(CircleShape),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                card.label?.let { Text(text = it, style = MaterialTheme.typography.labelLarge, maxLines = 1) }
                Text(
                    text = card.value,
                    style = MaterialTheme.typography.headlineLarge.copy(fontFamily = GoogleSansFlexRounded),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                card.caption?.takeIf { it.isNotBlank() }?.let {
                    Text(text = it, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
