package com.sameerasw.balance.gumroad.data

import android.content.Context
import androidx.core.content.edit
import androidx.room.withTransaction
import com.google.gson.Gson
import com.sameerasw.balance.R
import com.sameerasw.balance.data.local.BalanceDatabase
import com.sameerasw.balance.data.local.DismissedPayoutEntity
import com.sameerasw.balance.data.local.TransactionEntity
import com.sameerasw.balance.data.local.toDomain
import com.sameerasw.balance.data.local.toEntity
import com.sameerasw.balance.data.repository.SettingsRepository
import com.sameerasw.balance.domain.model.TransactionType
import com.sameerasw.balance.gumroad.data.api.GumroadApi
import com.sameerasw.balance.gumroad.data.api.ProductDto
import com.sameerasw.balance.gumroad.data.api.SaleDto
import com.sameerasw.balance.gumroad.data.api.SalesResponse
import com.sameerasw.balance.gumroad.data.api.UserDto
import com.sameerasw.balance.gumroad.notifications.SaleChecks
import com.sameerasw.balance.gumroad.notifications.SaleFilter
import com.sameerasw.balance.gumroad.notifications.createdMillis
import com.sameerasw.balance.widget.Widgets
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class GumroadException(message: String) : Exception(message)

class GumroadRepository private constructor(private val context: Context) {
    private val api = GumroadApi.instance
    private val gson = Gson()

    // Kept out of backups by backup_rules.xml and data_extraction_rules.xml
    private val account = context.getSharedPreferences(ACCOUNT_PREFS, Context.MODE_PRIVATE)
    private val settings = SettingsRepository(context)
    private val database = BalanceDatabase.getInstance(context)
    private val dao = database.gumroadDao()
    private val transactionDao = database.transactionDao()
    private val syncLock = Mutex()
    private val salesLock = Mutex()

    private val token = MutableStateFlow(account.getString(KEY_TOKEN, null).orEmpty())
    private val _user = MutableStateFlow(readUser())
    private val _startDate = MutableStateFlow(settings.gumroadStartDate())
    private val _isGroupedByMonth = MutableStateFlow(settings.isGumroadGroupedByMonth())

    val isConnected: Boolean
        get() = token.value.isNotEmpty()

    val user: StateFlow<UserDto?> = _user.asStateFlow()
    val startDate: StateFlow<LocalDate?> = _startDate.asStateFlow()
    val isGroupedByMonth: StateFlow<Boolean> = _isGroupedByMonth.asStateFlow()

    fun observeConnected(): Flow<Boolean> = token.map { it.isNotEmpty() }

    fun observePayouts(): Flow<List<GumroadPayout>> = dao.observePayouts().map { rows -> rows.map { it.toDomain() } }

    fun observeDismissed(): Flow<Set<String>> = dao.observeDismissed().map { it.toSet() }

    suspend fun connect(newToken: String) {
        val user = request { api.user(bearer(newToken)).user }
        account.edit { putString(KEY_TOKEN, newToken) }
        saveUser(user)
        token.value = newToken
        SaleChecks.schedule(context, restart = true)
    }

    suspend fun disconnect() {
        syncLock.withLock {
            account.edit { clear() }
            token.value = ""
            _user.value = null
            dao.deletePayouts()
        }
        SaleChecks.cancel(context)
        Widgets.updateAll(context)
    }

    fun setGroupedByMonth(enabled: Boolean) {
        settings.setGumroadGroupedByMonth(enabled)
        _isGroupedByMonth.value = enabled
    }

    fun setStartDate(date: LocalDate?) {
        settings.setGumroadStartDate(date)
        _startDate.value = date
        // Makes the next sync a full one
        account.edit { remove(KEY_LAST_SYNC) }
    }

    val isSyncDue: Boolean
        get() = System.currentTimeMillis() - account.getLong(KEY_LAST_SYNC, 0L) !in 0 until SYNC_INTERVAL_MS

    suspend fun sync(
        full: Boolean = false,
        force: Boolean = false,
    ) =
        withContext(Dispatchers.IO) {
            syncLock.withLock {
                val currentToken = token.value
                if (currentToken.isEmpty()) return@withLock
                val lastSync = account.getLong(KEY_LAST_SYNC, 0L)
                val now = System.currentTimeMillis()
                if (!full && !force && !isSyncDue) return@withLock

                val replacesAll = full || lastSync == 0L
                val after = if (replacesAll) _startDate.value else recentStart(now)
                val payouts = mutableListOf<GumroadPayout>()
                var pageKey: String? = null
                do {
                    val page = request { api.payouts(bearer(currentToken), after?.toString(), pageKey) }
                    val pagePayouts = page.payouts ?: throw GumroadException(context.getString(R.string.gumroad_error_generic))
                    pagePayouts.mapNotNullTo(payouts) { it.toDomain() }
                    pageKey = page.nextPageKey
                } while (pageKey != null)

                database.withTransaction {
                    if (replacesAll) dao.deletePayouts() else dao.deleteUpcomingPayouts()
                    dao.insertPayouts(payouts.map { it.toEntity() })
                }
                account.edit { putLong(KEY_LAST_SYNC, now) }
                linkMatches()
                Widgets.updateAll(context)
            }
        }

    suspend fun refreshUser() = saveUser(request { api.user(bearer(token.value)).user })

    suspend fun sales(pageKey: String?): SalesResponse = request { api.sales(bearer(token.value), after = null, pageKey) }

    fun restartSaleChecks() {
        account.edit {
            remove(KEY_SALES_SINCE)
            remove(KEY_SEEN_SALES)
        }
        SaleChecks.schedule(context, restart = true)
    }

    // Sales not returned by an earlier call. The first call only marks where to start from.
    suspend fun newSales(): List<SaleDto> = salesLock.withLock { findNewSales() }

    private suspend fun findNewSales(): List<SaleDto> {
        val since = account.getLong(KEY_SALES_SINCE, 0L)
        if (since == 0L) {
            account.edit { putLong(KEY_SALES_SINCE, System.currentTimeMillis()) }
            return emptyList()
        }
        val after = Instant.ofEpochMilli(since).atOffset(ZoneOffset.UTC).toLocalDate().minusDays(1).toString()
        val sales = mutableListOf<SaleDto>()
        var pageKey: String? = null
        do {
            val page = request { api.sales(bearer(token.value), after, pageKey) }
            sales += page.sales.orEmpty()
            pageKey = page.nextPageKey
        } while (pageKey != null)

        val seen = account.getString(KEY_SEEN_SALES, null)?.split(',').orEmpty()
        val newest = sales.mapNotNull { it.createdMillis }.maxOrNull() ?: since
        account.edit {
            // Looks back an hour each time, as a payment can take a while to be confirmed
            putLong(KEY_SALES_SINCE, maxOf(since, newest - SALES_OVERLAP_MS))
            putString(KEY_SEEN_SALES, (sales.map { it.id } + seen).distinct().take(MAX_SEEN_SALES).joinToString(","))
        }
        return SaleFilter.newSales(sales, since, seen.toSet())
    }

    suspend fun products(): List<ProductDto> = request { api.products(bearer(token.value)).products.orEmpty() }

    suspend fun setProductPublished(
        id: String,
        published: Boolean,
    ): ProductDto? =
        request {
            if (published) api.enableProduct(bearer(token.value), id) else api.disableProduct(bearer(token.value), id)
        }.also { requireSuccess(it.success, it.message) }.product

    suspend fun deleteProduct(id: String) {
        val response = request { api.deleteProduct(bearer(token.value), id) }
        requireSuccess(response.success, response.message)
    }

    // Gumroad reports some failures with a 200
    private fun requireSuccess(
        success: Boolean?,
        message: String?,
    ) {
        if (success != true) throw GumroadException(message ?: context.getString(R.string.gumroad_error_generic))
    }

    suspend fun linkMatches() =
        database.withTransaction {
            val payouts = dao.payouts().map { it.toDomain() }
            if (payouts.isEmpty()) return@withTransaction
            val transactions = transactionDao.getAll().map { it.toDomain() }
            val links = PayoutMatcher.autoLinks(payouts, transactions, dao.dismissed().toSet())
            if (links.isEmpty()) return@withTransaction
            val categoryId = payoutCategoryId()
            links.forEach { (key, id) -> setPayout(id, key, categoryId) }
        }

    suspend fun link(
        payoutKey: String,
        transactionId: Long,
    ) = database.withTransaction {
        transactionDao.clearPayout(payoutKey)
        setPayout(transactionId, payoutKey, payoutCategoryId())
        dao.undismiss(payoutKey)
    }

    private suspend fun setPayout(
        transactionId: Long,
        payoutKey: String,
        categoryId: Long?,
    ) {
        transactionDao.setPayout(transactionId, payoutKey)
        if (categoryId != null) transactionDao.setCategoryIfMissing(transactionId, categoryId)
    }

    private suspend fun payoutCategoryId(): Long? =
        PayoutMatcher
            .categoryFor(
                categories = database.categoryDao().getAll().map { it.toDomain() },
                transactions = transactionDao.getAll().map { it.toDomain() },
            )?.id

    // Dismissed too, or linkMatches() would link it straight back
    suspend fun unlink(payoutKey: String) =
        database.withTransaction {
            dao.dismiss(DismissedPayoutEntity(payoutKey))
            transactionDao.clearPayout(payoutKey)
        }

    suspend fun addDeposit(payout: GumroadPayout) =
        database.withTransaction {
            if (transactionDao.countForPayout(payout.key) > 0) return@withTransaction
            transactionDao.insert(
                TransactionEntity(
                    type = TransactionType.DEPOSIT.name,
                    amountCents = payout.amountCents,
                    note = context.getString(R.string.gumroad_payout),
                    timestamp = payout.createdAt,
                    categoryId = payoutCategoryId(),
                    payoutKey = payout.key,
                ),
            )
            dao.undismiss(payout.key)
        }

    private fun recentStart(now: Long): LocalDate {
        val recent = Instant.ofEpochMilli(now - RECENT_WINDOW_MS).atOffset(ZoneOffset.UTC).toLocalDate()
        return _startDate.value?.let { maxOf(it, recent) } ?: recent
    }

    private fun bearer(token: String) = "Bearer $token"

    private fun saveUser(user: UserDto?) {
        account.edit { putString(KEY_USER, user?.let { gson.toJson(it) }) }
        _user.value = user
    }

    private fun readUser(): UserDto? =
        account.getString(KEY_USER, null)?.let { json -> runCatching { gson.fromJson(json, UserDto::class.java) }.getOrNull() }

    private suspend fun <T> request(block: suspend () -> T): T =
        withContext(Dispatchers.IO) {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: HttpException) {
                throw GumroadException(
                    context.getString(
                        when (e.code()) {
                            401 -> R.string.gumroad_error_token
                            403 -> R.string.gumroad_error_scope
                            else -> R.string.gumroad_error_generic
                        },
                    ),
                )
            } catch (_: IOException) {
                throw GumroadException(context.getString(R.string.gumroad_error_offline))
            } catch (_: Exception) {
                throw GumroadException(context.getString(R.string.gumroad_error_generic))
            }
        }

    companion object {
        private const val ACCOUNT_PREFS = "gumroad_account"
        private const val KEY_TOKEN = "access_token"
        private const val KEY_USER = "user"
        private const val KEY_LAST_SYNC = "last_sync"
        private const val KEY_SALES_SINCE = "sales_since"
        private const val KEY_SEEN_SALES = "seen_sales"
        private const val SALES_OVERLAP_MS = 60 * 60 * 1000L
        private const val MAX_SEEN_SALES = 500
        const val SYNC_INTERVAL_MS = 60 * 60 * 1000L

        // Payouts can still fail or be returned weeks after they were sent
        private const val RECENT_WINDOW_MS = 60L * 24 * 60 * 60 * 1000

        @Volatile
        private var instance: GumroadRepository? = null

        fun getInstance(context: Context): GumroadRepository =
            instance ?: synchronized(this) {
                instance ?: GumroadRepository(context.applicationContext).also { instance = it }
            }
    }
}
