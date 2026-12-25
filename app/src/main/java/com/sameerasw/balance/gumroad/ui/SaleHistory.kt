package com.sameerasw.balance.gumroad.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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

fun LazyListScope.saleHistory(
    viewModel: GumroadViewModel,
    onSaleClick: (SaleDto) -> Unit,
) {
    val sales = viewModel.sales
    val items = sales.items.orEmpty()
    if (items.isEmpty()) {
        item(key = "placeholder") {
            GumroadPlaceholder(
                isLoading = sales.isRefreshing || (sales.items == null && sales.refreshError == null),
                error = sales.refreshError,
                emptyText = stringResource(R.string.gumroad_no_sales),
                onRetry = { viewModel.refreshSales(force = true, recheckRecent = true) },
            )
        }
        return
    }
    sales.refreshError?.let { refreshError(it) }
    itemsIndexed(items, key = { _, sale -> sale.id }, contentType = { _, _ -> "sale" }) { index, sale ->
        SaleRow(
            sale = sale,
            onClick = { onSaleClick(sale) },
            index = index,
            count = items.size,
            modifier = Modifier.animateItem(),
        )
    }
    if (sales.moreError != null) {
        item(key = "more_error") {
            GumroadError(message = sales.moreError, onRetry = viewModel::loadOlderSales)
        }
    } else if (sales.hasMore) {
        item(key = "loading") { LoadingRow() }
    }
}

@Composable
private fun SaleRow(
    sale: SaleDto,
    onClick: () -> Unit,
    index: Int,
    count: Int,
    modifier: Modifier = Modifier,
) {
    SegmentRow(shape = segmentShape(index, count), onClick = onClick, modifier = modifier.padding(horizontal = 16.dp)) {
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
fun SaleSheet(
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
