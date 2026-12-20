package com.sameerasw.balance.island

import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.sameerasw.balance.MainActivity
import com.sameerasw.balance.data.repository.CategoryRepository
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.data.repository.TransactionRepository
import com.sameerasw.balance.domain.model.TransactionType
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

        publisher = scope.launch {
            combine(
                txRepo.observeTransactions(),
                catRepo.observeCategories(),
                showCompact,
            ) { transactions, categories, compact ->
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
            IslandSurfaceKey.isCard(itemKey)

    @Composable
    override fun ExpandedContent(itemKey: String) {
        val current by state.collectAsState()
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
                launchNewTransaction(type)
                host?.collapse(itemKey)
            },
            onHeight = { host?.resize(itemKey, it) },
            onSnapshot = { host?.snapshot(itemKey, it) },
        )
    }

    private fun launchNewTransaction(type: TransactionType) {
        val intent = Intent(applicationContext, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(BalanceWidget.EXTRA_NEW_TRANSACTION_TYPE, type.name)
        try {
            startActivity(intent)
        } catch (_: Exception) {
            host?.openApp(BalanceIslandPayload.ITEM_KEY)
        }
    }
}
