package com.sameerasw.balance.gumroad

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sameerasw.balance.data.repository.TransactionRepository
import com.sameerasw.balance.domain.model.Transaction
import com.sameerasw.balance.gumroad.data.GumroadException
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.gumroad.data.GumroadRepository
import com.sameerasw.balance.gumroad.data.PayoutMatcher
import com.sameerasw.balance.gumroad.data.api.ProductDto
import com.sameerasw.balance.gumroad.data.api.SaleDto
import com.sameerasw.balance.sponsors.data.SponsorPayouts
import com.sameerasw.balance.sponsors.data.SponsorsException
import com.sameerasw.balance.sponsors.data.SponsorsRepository
import com.sameerasw.balance.sponsors.notifications.SponsorChecks
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class RemoteList<T>(
    // Null until something has been loaded, now or on an earlier run
    val items: List<T>? = null,
    val hasMore: Boolean = false,
    val isRefreshing: Boolean = false,
    val isLoadingMore: Boolean = false,
    val refreshError: String? = null,
    val moreError: String? = null,
)

private data class PayoutInputs(
    val payouts: List<GumroadPayout>,
    val sponsorPayouts: List<GumroadPayout>,
    val transactions: List<Transaction>,
    val dismissed: Set<String>,
)

class GumroadViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GumroadRepository.getInstance(application)
    private val transactionRepository = TransactionRepository(application)
    private val sponsorsRepository = SponsorsRepository.getInstance(application)

    var isConnected by mutableStateOf(repository.isConnected)
        private set
    var isConnecting by mutableStateOf(false)
        private set
    var connectError by mutableStateOf<String?>(null)
        private set

    var payouts by mutableStateOf<List<GumroadPayout>>(emptyList())
        private set
    var sponsorPayouts by mutableStateOf<List<GumroadPayout>>(emptyList())
        private set

    // Gumroad's and GitHub's together
    var timelinePayouts by mutableStateOf<List<GumroadPayout>>(emptyList())
        private set

    var linkedDeposits by mutableStateOf<Map<String, Transaction>>(emptyMap())
        private set
    var isSyncing by mutableStateOf(false)
        private set
    var syncError by mutableStateOf<String?>(null)
        private set

    var sales by mutableStateOf(RemoteList<SaleDto>())
        private set
    var products by mutableStateOf(RemoteList<ProductDto>())
        private set

    val user = repository.user
    val isGroupedByMonth = repository.isGroupedByMonth

    init {
        viewModelScope.launch {
            repository.observeConnected().collect { connected ->
                isConnected = connected
                if (!connected) {
                    sales = RemoteList()
                    products = RemoteList()
                    syncError = null
                }
            }
        }
        viewModelScope.launch { repository.loadSaved() }
        viewModelScope.launch {
            repository.sales.collect { sales = sales.copy(items = it?.sales, hasMore = it?.nextPageKey != null) }
        }
        viewModelScope.launch {
            repository.products.collect { products = products.copy(items = it) }
        }
        viewModelScope.launch {
            transactionRepository.observeTransactions().collect { repository.linkMatches() }
        }
        viewModelScope.launch {
            combine(
                repository.observePayouts(),
                transactionRepository.observeTransactions(),
                repository.observeDismissed(),
                sponsorsRepository.payouts,
            ) { payouts, transactions, dismissed, sponsorPayouts -> PayoutInputs(payouts, sponsorPayouts, transactions, dismissed) }
                .collect { (latest, latestSponsors, transactions, dismissed) ->
                    payouts = latest
                    timelinePayouts =
                        PayoutMatcher.forTimeline(latest + latestSponsors, transactions, dismissed, System.currentTimeMillis())
                    linkedDeposits = transactions.filter { it.payoutKey != null }.associateBy { it.payoutKey.orEmpty() }
                    sponsorPayouts = SponsorPayouts.markLinked(latestSponsors, linkedDeposits.keys)
                }
        }
    }

    fun connect(token: String) {
        if (isConnecting || token.isBlank()) return
        isConnecting = true
        connectError = null
        viewModelScope.launch {
            try {
                repository.connect(token.trim())
                sync(full = true)
            } catch (e: GumroadException) {
                connectError = e.message
            } finally {
                isConnecting = false
            }
        }
    }

    fun sync(full: Boolean = false) {
        if (isSyncing || !repository.isConnected || (!full && !repository.isSyncDue)) return
        isSyncing = true
        viewModelScope.launch {
            try {
                repository.sync(full)
                if (full) repository.refreshUser()
                syncError = null
            } catch (e: GumroadException) {
                syncError = e.message
            } finally {
                isSyncing = false
            }
        }
    }

    fun syncSponsors() {
        if (!sponsorsRepository.isConnected || !sponsorsRepository.isRefreshDue) return
        viewModelScope.launch {
            try {
                SponsorChecks.refresh(getApplication())
            } catch (_: SponsorsException) {
                // The Sponsors page tries again when opened, and shows the error
            }
        }
    }

    // Unless forced, only when the saved sales are a few minutes old
    fun refreshSales(
        force: Boolean = false,
        recheckRecent: Boolean = false,
    ) {
        if (sales.isRefreshing || !repository.isConnected || (!force && !repository.isSalesRefreshDue)) return
        sales = sales.copy(isRefreshing = true, refreshError = null)
        viewModelScope.launch {
            val error = errorOf { repository.refreshSales(recheckRecent) }
            sales = sales.copy(isRefreshing = false, refreshError = error)
        }
    }

    fun loadOlderSales() {
        if (sales.isLoadingMore || !sales.hasMore) return
        sales = sales.copy(isLoadingMore = true, moreError = null)
        viewModelScope.launch {
            val error = errorOf { repository.loadOlderSales() }
            sales = sales.copy(isLoadingMore = false, moreError = error)
        }
    }

    fun refreshProducts(force: Boolean = false) {
        if (products.isRefreshing || !repository.isConnected || (!force && !repository.isProductsRefreshDue)) return
        products = products.copy(isRefreshing = true, refreshError = null)
        viewModelScope.launch {
            val error = errorOf { repository.refreshProducts() }
            products = products.copy(isRefreshing = false, refreshError = error)
        }
    }

    fun setProductPublished(
        product: ProductDto,
        published: Boolean,
        onError: (String?) -> Unit,
    ) {
        viewModelScope.launch { errorOf { repository.setProductPublished(product.id, published) }?.let(onError) }
    }

    fun deleteProduct(
        id: String,
        onError: (String?) -> Unit,
    ) {
        viewModelScope.launch { errorOf { repository.deleteProduct(id) }?.let(onError) }
    }

    private suspend fun errorOf(block: suspend () -> Unit): String? =
        try {
            block()
            null
        } catch (e: GumroadException) {
            e.message
        }

    fun link(
        payout: GumroadPayout,
        transaction: Transaction,
    ) {
        viewModelScope.launch { repository.link(payout.key, transaction.id) }
    }

    fun unlink(payout: GumroadPayout) {
        viewModelScope.launch { repository.unlink(payout.key) }
    }

    fun addDeposit(payout: GumroadPayout) {
        viewModelScope.launch { repository.addDeposit(payout) }
    }
}
