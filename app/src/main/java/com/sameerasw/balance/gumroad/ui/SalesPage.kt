package com.sameerasw.balance.gumroad.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.GumroadViewModel
import com.sameerasw.balance.gumroad.data.api.SaleDto
import com.sameerasw.balance.ui.core.containers.RoundedCardContainer
import com.sameerasw.balance.ui.core.sheets.BalanceBottomSheet
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

@Composable
fun SalesPage(
    viewModel: GumroadViewModel,
    isActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val sales = viewModel.sales
    val items = sales.items.orEmpty()
    val listState = rememberLazyListState()
    var shownSale by remember { mutableStateOf<SaleDto?>(null) }

    LaunchedEffect(isActive) {
        if (isActive && viewModel.sales.items == null) viewModel.loadSales()
    }
    LaunchedEffect(listState) {
        snapshotFlow {
            // Emits the row count, so a short page that still leaves the end in sight loads another
            val count = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            if (lastVisible >= count - LOAD_AHEAD) count else 0
        }.distinctUntilChanged()
            .filter { it > 0 }
            .collect { if (viewModel.sales.nextPageKey != null) viewModel.loadSales() }
    }

    GumroadRefreshBox(
        isRefreshing = sales.isLoading && items.isNotEmpty() && !listState.canScrollBackward,
        onRefresh = { viewModel.loadSales(refresh = true) },
    ) {
        if (items.isEmpty()) {
            GumroadPlaceholder(
                isLoading = sales.isLoading || (sales.items == null && sales.error == null),
                error = sales.error,
                emptyText = stringResource(R.string.gumroad_no_sales),
                onRetry = { viewModel.loadSales(refresh = true) },
            )
            return@GumroadRefreshBox
        }
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            contentPadding = gumroadContentPadding(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            itemsIndexed(items, key = { _, sale -> sale.id }) { index, sale ->
                SaleRow(
                    sale = sale,
                    onClick = { shownSale = sale },
                    index = index,
                    count = items.size,
                )
            }
            if (sales.error != null) {
                item(key = "error") {
                    GumroadError(message = sales.error, onRetry = { viewModel.loadSales() })
                }
            } else if (sales.nextPageKey != null) {
                item(key = "loading") { LoadingRow() }
            }
        }
    }

    shownSale?.let { SaleSheet(sale = it, onDismiss = { shownSale = null }) }
}

@Composable
private fun SaleRow(
    sale: SaleDto,
    onClick: () -> Unit,
    index: Int,
    count: Int,
) {
    SegmentRow(shape = segmentShape(index, count), onClick = onClick, modifier = Modifier.padding(horizontal = 16.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = sale.productName.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = sale.email.orEmpty(),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                text = sale.formattedTotalPrice.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                color = if (sale.refunded == true) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
            )
            Text(
                text = GumroadFormat.dateTime(sale.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SaleSheet(
    sale: SaleDto,
    onDismiss: () -> Unit,
) {
    BalanceBottomSheet(onDismissRequest = onDismiss, scrollState = rememberScrollState()) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(text = sale.formattedTotalPrice.orEmpty(), style = MaterialTheme.typography.displaySmall)
            RoundedCardContainer {
                DetailItem(stringResource(R.string.gumroad_sale_product), sale.productName.orEmpty())
                DetailItem(stringResource(R.string.gumroad_sale_customer), sale.email.orEmpty())
                DetailItem(stringResource(R.string.gumroad_date), GumroadFormat.dateTime(sale.createdAt))
                sale.orderId?.let { DetailItem(stringResource(R.string.gumroad_sale_order), it.toString()) }
                sale.gumroadFee?.let { DetailItem(stringResource(R.string.gumroad_sale_fee), GumroadFormat.money(it, "USD")) }
                if (sale.refunded == true) {
                    DetailItem(
                        label = stringResource(R.string.gumroad_status),
                        value = stringResource(R.string.gumroad_sale_refunded),
                        valueColor = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}

private const val LOAD_AHEAD = 5
