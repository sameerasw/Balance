package com.sameerasw.balance.coffee.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.coffee.CoffeeViewModel
import com.sameerasw.balance.coffee.data.CoffeeEvents
import com.sameerasw.balance.coffee.data.CoffeeTotals
import com.sameerasw.balance.coffee.data.api.CoffeeEventDto
import com.sameerasw.balance.coffee.data.atMillis
import com.sameerasw.balance.gumroad.ui.GumroadFormat
import com.sameerasw.balance.gumroad.ui.GumroadPlaceholder
import com.sameerasw.balance.gumroad.ui.GumroadRefreshBox
import com.sameerasw.balance.gumroad.ui.SegmentRow
import com.sameerasw.balance.gumroad.ui.SummaryCard
import com.sameerasw.balance.gumroad.ui.SummaryCardPager
import com.sameerasw.balance.gumroad.ui.gumroadContentPadding
import com.sameerasw.balance.gumroad.ui.refreshError
import com.sameerasw.balance.gumroad.ui.segmentShape
import com.sameerasw.balance.ui.components.StatTile
import com.sameerasw.balance.ui.features.SectionLabel
import com.sameerasw.balance.utils.FormatUtil
import java.time.YearMonth

@Composable
fun CoffeePage(
    viewModel: CoffeeViewModel,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val saved by viewModel.events.collectAsState()
    val events = saved.orEmpty()
    val month = YearMonth.now()
    val totals = remember(events, month) { CoffeeEvents.totals(events, month) }
    var expandedId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(isActive) {
        if (isActive) viewModel.refresh()
    }

    GumroadRefreshBox(isRefreshing = viewModel.isLoading && events.isNotEmpty(), onRefresh = { viewModel.refresh(force = true) }) {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            contentPadding = gumroadContentPadding(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item(key = "month") { MonthCard(totals, month) }
            item(key = "tiles") { CoffeeTiles(totals) }
            if (events.isEmpty()) {
                item(key = "placeholder") {
                    GumroadPlaceholder(
                        isLoading = viewModel.isLoading,
                        error = viewModel.error,
                        emptyText = stringResource(R.string.coffee_empty),
                        onRetry = { viewModel.refresh(force = true) },
                    )
                }
                return@LazyColumn
            }
            viewModel.error?.let { refreshError(it) }
            item(key = "label") {
                Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    SectionLabel(stringResource(R.string.coffee_recent))
                }
            }
            itemsIndexed(events, key = { _, event -> event.id }) { index, event ->
                val isExpanded = event.id == expandedId
                CoffeeRow(
                    event = event,
                    isExpanded = isExpanded,
                    onClick = { expandedId = if (isExpanded) null else event.id },
                    index = index,
                    count = events.size,
                    modifier =
                        Modifier
                            .animateItem()
                            .padding(horizontal = 16.dp),
                )
            }
        }
    }
}

@Composable
private fun MonthCard(
    totals: CoffeeTotals,
    month: YearMonth,
) {
    SummaryCardPager(
        listOf(
            SummaryCard(
                iconRes = R.drawable.rounded_local_cafe_24,
                label = stringResource(R.string.coffee_this_month),
                value = GumroadFormat.money(totals.monthCents, totals.currency),
                caption = FormatUtil.formatMonth(month),
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        ),
    )
}

@Composable
private fun CoffeeTiles(totals: CoffeeTotals) {
    val colors = MaterialTheme.colorScheme
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
    ) {
        StatTile(
            iconRes = R.drawable.rounded_repeat_24,
            value = GumroadFormat.money(totals.recurringCents, totals.currency),
            label = stringResource(R.string.coffee_recurring),
            containerColor = colors.secondaryContainer,
            contentColor = colors.onSecondaryContainer,
        )
        StatTile(
            iconRes = R.drawable.rounded_heart_smile_24,
            value = FormatUtil.formatCount(totals.activeMembers),
            label = stringResource(R.string.coffee_members),
            containerColor = colors.tertiaryContainer,
            contentColor = colors.onTertiaryContainer,
        )
    }
}

@Composable
private fun CoffeeRow(
    event: CoffeeEventDto,
    isExpanded: Boolean,
    onClick: () -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val statusRes =
        when (event.status) {
            "refunded" -> R.string.coffee_status_refunded
            "canceled" -> R.string.coffee_status_canceled
            "paused" -> R.string.coffee_status_paused
            else -> null
        }
    SegmentRow(shape = segmentShape(index, count), onClick = onClick, modifier = modifier) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = context.supporterName(event),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = context.supportLabel(event),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            event.note?.takeIf { it.isNotBlank() }?.let { note ->
                Text(
                    text = note,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = if (isExpanded) Int.MAX_VALUE else 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = context.amountLabel(event),
                style = MaterialTheme.typography.titleMedium,
                color = if (statusRes != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
            Text(
                text = statusRes?.let { stringResource(it) } ?: GumroadFormat.date(event.atMillis),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
