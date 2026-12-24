package com.sameerasw.balance.island

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import com.sameerasw.balance.MainActivity
import com.sameerasw.balance.data.repository.CategoryRepository
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.data.repository.TransactionRepository
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.data.GumroadException
import com.sameerasw.balance.gumroad.data.GumroadRepository
import com.sameerasw.balance.widget.BalanceWidget
import com.sameerasw.island.sdk.HostInfo
import com.sameerasw.island.sdk.IslandCardShape
import com.sameerasw.island.sdk.IslandHostHandle
import com.sameerasw.island.sdk.IslandSurfaceKey
import com.sameerasw.island.sdk.compose.ComposeIslandProviderService
import java.time.Instant
import java.time.YearMonth
import java.time.ZoneId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class BalanceIslandService : ComposeIslandProviderService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var publisher: Job? = null
    private val state = MutableStateFlow(BalanceIslandState())
    private val showCompact = MutableStateFlow(false)

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onAttached(
        host: IslandHostHandle,
        info: HostInfo,
    ) {
        publisher?.cancel()
        showCompact.value = SettingsRepository(applicationContext).isIslandCompactEnabled()
        val txRepo = TransactionRepository(applicationContext)
        val catRepo = CategoryRepository(applicationContext)
        val gumroadRepo = GumroadRepository.getInstance(applicationContext)

        publisher = scope.launch {
            launch {
                while (true) {
                    try {
                        gumroadRepo.sync()
                    } catch (_: GumroadException) {
                    }
                    delay(GumroadRepository.SYNC_INTERVAL_MS)
                }
            }
            combine(
                txRepo.observeTransactions(),
                catRepo.observeCategories(),
                showCompact,
                gumroadRepo.observePayouts(),
            ) { transactions, categories, compact, payouts ->
                val zone = ZoneId.systemDefault()
                val currentMonth = YearMonth.now(zone)
                var monthIn = 0L
                var monthOut = 0L
                var balance = 0L
                for (tx in transactions) {
                    balance += tx.signedAmountCents
                    val txMonth = YearMonth.from(Instant.ofEpochMilli(tx.timestamp).atZone(zone))
                    if (txMonth == currentMonth) {
                        if (tx.type == TransactionType.DEPOSIT) {
                            monthIn += tx.amountCents
                        } else {
                            monthOut += tx.amountCents
                        }
                    }
                }
                BalanceIslandState(
                    balanceCents = balance,
                    monthInCents = monthIn,
                    monthOutCents = monthOut,
                    recentTransactions = transactions.take(3),
                    categoriesById = categories.associateBy { it.id },
                    showCompact = compact,
                    payout = PayoutIslandState.from(payouts),
                )
            }.distinctUntilChanged().collect { next ->
                state.value = next
                val content = BalanceIslandPayload.build(applicationContext, next, info.supportsCardShapes)
                host.publish(content.payload, content.assets)
            }
        }
    }

    override fun onHostDetached() {
        publisher?.cancel()
        publisher = null
        super.onHostDetached()
    }

    override fun onOptionChanged(
        key: String,
        checked: Boolean,
    ) {
        if (key == BalanceIslandPayload.OPTION_COMPACT) {
            SettingsRepository(applicationContext).setIslandCompactEnabled(checked)
            showCompact.value = checked
        }
    }

    override fun hasExpandedContent(itemKey: String): Boolean =
        itemKey == BalanceIslandPayload.ITEM_KEY ||
            itemKey == IslandSurfaceKey.brief(BalanceIslandPayload.ITEM_KEY) ||
            itemKey == IslandSurfaceKey.brief(BalanceIslandPayload.PAYOUT_KEY) ||
            IslandSurfaceKey.isCard(itemKey)

    @Composable
    override fun ExpandedContent(itemKey: String) {
        val current by state.collectAsState()
        if (isPayout(itemKey)) {
            val payout = current.payout ?: return
            if (IslandSurfaceKey.isCard(itemKey)) {
                PayoutIslandCard(state = payout, host = hostInfoState.value, onSnapshot = { host?.snapshot(itemKey, it) })
            } else {
                PayoutIslandDetail(
                    state = payout,
                    host = hostInfoState.value,
                    onOpenApp = {
                        pendingOpenPayouts.value = true
                        host?.openApp(itemKey)
                    },
                    onHeight = { host?.resize(itemKey, it) },
                    onSnapshot = { host?.snapshot(itemKey, it) },
                )
            }
            return
        }
        if (IslandSurfaceKey.isCard(itemKey)) {
            BalanceIslandCard(
                state = current,
                host = hostInfoState.value,
                square = IslandSurfaceKey.cardShape(itemKey) == IslandCardShape.SQUARE,
                onSnapshot = { host?.snapshot(itemKey, it) },
            )
            return
        }
        BalanceIslandExpanded(
            state = current,
            host = hostInfoState.value,
            onOpenApp = { host?.openApp(itemKey) },
            onCreateTransaction = { type ->
                launchNewTransaction(type, itemKey)
            },
            onHeight = { host?.resize(itemKey, it) },
            onSnapshot = { host?.snapshot(itemKey, it) },
        )
    }

    private fun isPayout(itemKey: String): Boolean =
        itemKey == IslandSurfaceKey.brief(BalanceIslandPayload.PAYOUT_KEY) ||
            (IslandSurfaceKey.isCard(itemKey) && IslandSurfaceKey.cardKey(itemKey) == BalanceIslandPayload.PAYOUT_KEY)

    private fun launchNewTransaction(
        type: TransactionType,
        itemKey: String,
    ) {
        pendingNewTransactionType.value = type
        host?.openApp(itemKey)
    }

    companion object {
        val pendingNewTransactionType = mutableStateOf<TransactionType?>(null)
        val pendingOpenPayouts = mutableStateOf(false)
    }
}
