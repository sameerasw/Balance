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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

data class RemoteList<T>(
    // Null until the first page has loaded
    val items: List<T>? = null,
    val nextPageKey: String? = null,
    val isLoading: Boolean = false,
    val error: String? = null,
)

class GumroadViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = GumroadRepository.getInstance(application)
    private val transactionRepository = TransactionRepository(application)

    var isConnected by mutableStateOf(repository.isConnected)
        private set
    var isConnecting by mutableStateOf(false)
        private set
    var connectError by mutableStateOf<String?>(null)
        private set

    var payouts by mutableStateOf<List<GumroadPayout>>(emptyList())
        private set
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
        viewModelScope.launch {
            transactionRepository.observeTransactions().collect { repository.linkMatches() }
        }
        viewModelScope.launch {
            combine(
                repository.observePayouts(),
                transactionRepository.observeTransactions(),
                repository.observeDismissed(),
            ) { payouts, transactions, dismissed -> Triple(payouts, transactions, dismissed) }
                .collect { (latest, transactions, dismissed) ->
                    payouts = latest
                    timelinePayouts = PayoutMatcher.forTimeline(latest, transactions, dismissed, System.currentTimeMillis())
                    linkedDeposits = transactions.filter { it.payoutKey != null }.associateBy { it.payoutKey.orEmpty() }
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

    fun loadSales(refresh: Boolean = false) {
        val current = sales
        if (current.isLoading || !repository.isConnected) return
        if (!refresh && current.items != null && current.nextPageKey == null) return
        val pageKey = if (refresh) null else current.nextPageKey
        sales = current.copy(isLoading = true, error = null)
        viewModelScope.launch {
            sales =
                try {
                    val page = repository.sales(pageKey)
                    val earlier = if (pageKey == null) emptyList() else current.items.orEmpty()
                    RemoteList(items = (earlier + page.sales.orEmpty()).distinctBy { it.id }, nextPageKey = page.nextPageKey)
                } catch (e: GumroadException) {
                    current.copy(isLoading = false, error = e.message)
                }
        }
    }

    fun loadProducts(refresh: Boolean = false) {
        val current = products
        if (current.isLoading || !repository.isConnected || (!refresh && current.items != null)) return
        products = current.copy(isLoading = true, error = null)
        viewModelScope.launch {
            products =
                try {
                    RemoteList(items = repository.products())
                } catch (e: GumroadException) {
                    current.copy(isLoading = false, error = e.message)
                }
        }
    }

    fun setProductPublished(
        product: ProductDto,
        published: Boolean,
        onError: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            try {
                val updated = repository.setProductPublished(product.id, published) ?: product.copy(published = published)
                products = products.copy(items = products.items?.map { if (it.id == updated.id) updated else it })
            } catch (e: GumroadException) {
                onError(e.message)
            }
        }
    }

    fun deleteProduct(
        id: String,
        onError: (String?) -> Unit,
    ) {
        viewModelScope.launch {
            try {
                repository.deleteProduct(id)
                products = products.copy(items = products.items?.filterNot { it.id == id })
            } catch (e: GumroadException) {
                onError(e.message)
            }
        }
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
