package com.sameerasw.balance.gumroad.ui

import androidx.annotation.StringRes
import androidx.compose.animation.core.Transition
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.GumroadViewModel
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.data.api.SaleDto
import com.sameerasw.balance.ui.core.pickers.SegmentedPicker
import com.sameerasw.balance.ui.sheets.TransactionSheetTarget
import java.time.YearMonth
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter

enum class GumroadSection(
    @param:StringRes val titleRes: Int,
) {
    PAYOUTS(R.string.gumroad_tab_payouts),
    SALES(R.string.gumroad_tab_sales),
}

@Composable
fun GumroadPage(
    viewModel: GumroadViewModel,
    section: GumroadSection,
    onSectionChange: (GumroadSection) -> Unit,
    isActive: Boolean,
    sheetTransition: Transition<TransactionSheetTarget?>,
    onPayoutClick: (GumroadPayout) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val payouts = viewModel.payouts
    val sales = viewModel.sales
    val user by viewModel.user.collectAsState()
    val isGroupedByMonth by viewModel.isGroupedByMonth.collectAsState()
    val upcoming = remember(payouts) { payouts.filter { it.isUpcoming }.sortedBy { it.createdAt } }
    val history = remember(payouts) { payouts.filterNot { it.isUpcoming } }
    var expandedMonth by rememberSaveable { mutableStateOf<YearMonth?>(null) }
    var shownSale by remember { mutableStateOf<SaleDto?>(null) }
    val listState = rememberLazyListState()
    val isShowingSales = section == GumroadSection.SALES

    LaunchedEffect(isActive, isShowingSales) {
        if (isActive && isShowingSales) viewModel.refreshSales()
    }
    LaunchedEffect(listState, isShowingSales) {
        if (!isShowingSales) return@LaunchedEffect
        snapshotFlow {
            // Emits the row count, so a short page that still leaves the end in sight loads another
            val count = listState.layoutInfo.totalItemsCount
            val lastVisible = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
            if (lastVisible >= count - LOAD_AHEAD) count else 0
        }.distinctUntilChanged()
            .filter { it > 0 }
            .collect { viewModel.loadOlderSales() }
    }

    GumroadRefreshBox(
        isRefreshing = if (isShowingSales) sales.isRefreshing && !sales.items.isNullOrEmpty() else viewModel.isSyncing && payouts.isNotEmpty(),
        onRefresh = {
            if (isShowingSales) viewModel.refreshSales(force = true, recheckRecent = true) else viewModel.sync(full = true)
        },
    ) {
        LazyColumn(
            state = listState,
            modifier = modifier.fillMaxSize(),
            contentPadding = gumroadContentPadding(),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item(key = "cards") {
                SummaryCards(upcoming = upcoming, history = history, user = user, onPayoutClick = onPayoutClick)
            }
            item(key = "section_picker") {
                SegmentedPicker(
                    items = GumroadSection.entries,
                    selectedItem = section,
                    onItemSelected = onSectionChange,
                    labelProvider = { context.getString(it.titleRes) },
                    cornerShape = CornerSize(24.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 14.dp),
                )
            }
            when (section) {
                GumroadSection.PAYOUTS ->
                    payoutHistory(
                        viewModel = viewModel,
                        history = history,
                        isGroupedByMonth = isGroupedByMonth,
                        expandedMonth = expandedMonth,
                        onExpandedMonthChange = { expandedMonth = it },
                        sheetTransition = sheetTransition,
                        onPayoutClick = onPayoutClick,
                    )
                GumroadSection.SALES -> saleHistory(viewModel, onSaleClick = { shownSale = it })
            }
        }
    }

    shownSale?.let { SaleSheet(sale = it, onDismiss = { shownSale = null }) }
}

fun LazyListScope.refreshError(message: String) {
    item(key = "refresh_error") {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.error,
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
        )
    }
}

private const val LOAD_AHEAD = 5
