package com.sameerasw.balance.coffee.data

import android.content.Context
import android.util.Log
import androidx.annotation.StringRes
import androidx.core.content.edit
import com.google.gson.Gson
import com.google.gson.JsonElement
import com.sameerasw.balance.R
import com.sameerasw.balance.coffee.data.api.CoffeeApi
import com.sameerasw.balance.coffee.data.api.CoffeeEventDto
import com.sameerasw.balance.coffee.data.api.CoffeeEventsResponse
import com.sameerasw.balance.coffee.data.api.CoffeeHistoryApi
import com.sameerasw.balance.coffee.data.api.PastExtraDto
import com.sameerasw.balance.coffee.data.api.PastSubscriptionDto
import com.sameerasw.balance.coffee.data.api.PastSupportDto
import com.sameerasw.balance.gumroad.data.GumroadCache
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import retrofit2.HttpException

class CoffeeException(message: String) : Exception(message)

class CoffeeRepository private constructor(private val context: Context) {
    private val api = CoffeeApi.instance
    private val historyApi = CoffeeHistoryApi.instance

    // Kept out of backups by backup_rules.xml and data_extraction_rules.xml
    private val account = context.getSharedPreferences(ACCOUNT_PREFS, Context.MODE_PRIVATE)
    private val gson = Gson()
    private val cache = GumroadCache(context, gson)
    private val lock = Mutex()
    private var isCacheLoaded = false
    private var refreshedAt = 0L

    private val key = MutableStateFlow(account.getString(KEY_APP_KEY, null).orEmpty())
    private var webhookEvents: List<CoffeeEventDto>? = null
    private val _past = MutableStateFlow<List<CoffeeEventDto>>(emptyList())
    private val _events = MutableStateFlow<List<CoffeeEventDto>?>(null)

    val isConnected: Boolean
        get() = key.value.isNotEmpty()

    // Null until something has been loaded, now or on an earlier run
    val events: StateFlow<List<CoffeeEventDto>?> = _events.asStateFlow()

    // Imported from before the webhook was set up
    val past: StateFlow<List<CoffeeEventDto>> = _past.asStateFlow()

    fun observeConnected(): Flow<Boolean> = key.map { it.isNotEmpty() }

    val isRefreshDue: Boolean
        get() = System.currentTimeMillis() - refreshedAt !in 0 until REFRESH_INTERVAL_MS

    suspend fun connect(newKey: String) {
        val latest = fetch(newKey)
        lock.withLock {
            account.edit { putString(KEY_APP_KEY, newKey) }
            isCacheLoaded = true
            save(latest)
            key.value = newKey
        }
    }

    suspend fun disconnect() =
        lock.withLock {
            account.edit { clear() }
            key.value = ""
            webhookEvents = null
            _past.value = emptyList()
            _events.value = null
            refreshedAt = 0L
            withContext(Dispatchers.IO) {
                cache.delete(CACHE_FILE)
                cache.delete(PAST_FILE)
            }
        }

    suspend fun loadSaved() = lock.withLock { readSaved() }

    // Returns the support that is new since the last refresh, oldest first.
    suspend fun refresh(): List<CoffeeEventDto> =
        lock.withLock {
            if (!isConnected) return@withLock emptyList()
            readSaved()
            val latest = fetch(key.value)
            val saved = webhookEvents
            save(latest)
            if (saved == null) emptyList() else CoffeeEvents.newSupport(saved, latest)
        }

    // The token is only used for this and never saved. Keeps whatever could be loaded, then reports what couldn't.
    suspend fun importPast(token: String) {
        val bearer = "Bearer ${CoffeeHistory.cleanToken(token)}"
        val failures = mutableListOf<String>()
        val past =
            pastPart(R.string.coffee_import_support, failures) {
                CoffeeHistory.events(allRows { historyApi.supporters(bearer, it) }, PastSupportDto::class.java, gson) { CoffeeHistory.toEvent(it) }
            } +
                pastPart(R.string.coffee_import_members, failures) {
                    listOf("active", "inactive").flatMap { status ->
                        CoffeeHistory.events(
                            allRows { historyApi.subscriptions(bearer, status, it) },
                            PastSubscriptionDto::class.java,
                            gson,
                        ) { CoffeeHistory.toEvent(it, isActive = status == "active") }
                    }
                } +
                pastPart(R.string.coffee_import_shop, failures) {
                    CoffeeHistory.events(allRows { historyApi.extras(bearer, it) }, PastExtraDto::class.java, gson) { CoffeeHistory.toEvent(it) }
                }
        if (past.isNotEmpty() || failures.isEmpty()) {
            lock.withLock {
                if (!isConnected) return@withLock
                readSaved()
                withContext(Dispatchers.IO) { cache.write(PAST_FILE, CoffeeEventsResponse(past, cursor = null)) }
                _past.value = past
                show()
            }
        }
        if (failures.isNotEmpty()) throw CoffeeException(failures.joinToString("\n"))
    }

    private suspend fun pastPart(
        @StringRes nameRes: Int,
        failures: MutableList<String>,
        load: suspend () -> List<CoffeeEventDto>,
    ): List<CoffeeEventDto> =
        withContext(Dispatchers.IO) {
            try {
                load()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val reason =
                    when (e) {
                        is HttpException ->
                            if (e.code() == 401) context.getString(R.string.coffee_import_error_token) else "HTTP ${e.code()}"
                        is IOException -> context.getString(R.string.coffee_error_offline)
                        else -> e.javaClass.simpleName
                    }
                // Not the exception itself, whose message can contain the token
                Log.w(TAG, "Import failed: $reason")
                failures += "${context.getString(nameRes)}: $reason"
                emptyList()
            }
        }

    private suspend fun allRows(load: suspend (Int) -> JsonElement): List<JsonElement> {
        val rows = mutableListOf<JsonElement>()
        var number = 1
        do {
            val page =
                try {
                    CoffeeHistory.page(withRetries { load(number) })
                } catch (e: HttpException) {
                    // Nothing of this kind
                    if (e.code() == 404) return rows else throw e
                }
            rows += page.rows
        } while (number++ < page.lastPage)
        return rows
    }

    // Pages only hold a few rows each, so a long history can run into the API's limit per minute.
    private suspend fun <T> withRetries(load: suspend () -> T): T {
        repeat(MAX_RETRIES) {
            try {
                return load()
            } catch (e: HttpException) {
                if (e.code() != 429) throw e
                val seconds = e.response()?.headers()?.get("Retry-After")?.toLongOrNull() ?: DEFAULT_RETRY_SECONDS
                delay(seconds.coerceIn(1, MAX_RETRY_SECONDS) * 1000)
            }
        }
        return load()
    }

    private suspend fun readSaved() {
        if (isCacheLoaded || !isConnected) return
        withContext(Dispatchers.IO) {
            webhookEvents = cache.read(CACHE_FILE, CoffeeEventsResponse::class.java)?.events
            _past.value = cache.read(PAST_FILE, CoffeeEventsResponse::class.java)?.events.orEmpty()
        }
        show()
        isCacheLoaded = true
    }

    private suspend fun save(latest: List<CoffeeEventDto>) {
        withContext(Dispatchers.IO) { cache.write(CACHE_FILE, CoffeeEventsResponse(latest, cursor = null)) }
        webhookEvents = latest
        show()
        refreshedAt = System.currentTimeMillis()
    }

    private suspend fun show() {
        val current = webhookEvents
        _events.value = if (current == null) null else withContext(Dispatchers.Default) { CoffeeHistory.merge(current, _past.value) }
    }

    private suspend fun fetch(key: String): List<CoffeeEventDto> =
        request {
            val events = mutableListOf<CoffeeEventDto>()
            var cursor: String? = null
            do {
                val page = api.events("Bearer $key", cursor)
                events += page.events ?: throw CoffeeException(context.getString(R.string.coffee_error_generic))
                cursor = page.cursor
            } while (cursor != null)
            events
        }

    private suspend fun <T> request(block: suspend () -> T): T =
        withContext(Dispatchers.IO) {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (e: CoffeeException) {
                throw e
            } catch (e: HttpException) {
                throw CoffeeException(
                    context.getString(
                        when (e.code()) {
                            401 -> R.string.coffee_error_key
                            503 -> R.string.coffee_error_setup
                            else -> R.string.coffee_error_generic
                        },
                    ),
                )
            } catch (_: IOException) {
                throw CoffeeException(context.getString(R.string.coffee_error_offline))
            } catch (_: Exception) {
                throw CoffeeException(context.getString(R.string.coffee_error_generic))
            }
        }

    companion object {
        private const val ACCOUNT_PREFS = "coffee_account"
        private const val KEY_APP_KEY = "app_key"
        private const val CACHE_FILE = "coffee_events.json"
        private const val PAST_FILE = "coffee_past.json"
        private const val TAG = "CoffeeRepository"
        private const val MAX_RETRIES = 5
        private const val DEFAULT_RETRY_SECONDS = 30L
        private const val MAX_RETRY_SECONDS = 90L
        private const val REFRESH_INTERVAL_MS = 5 * 60 * 1000L

        @Volatile
        private var instance: CoffeeRepository? = null

        fun getInstance(context: Context): CoffeeRepository =
            instance ?: synchronized(this) {
                instance ?: CoffeeRepository(context.applicationContext).also { instance = it }
            }
    }
}
