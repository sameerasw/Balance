package com.sameerasw.balance.sponsors.data

import android.content.Context
import androidx.core.content.edit
import com.google.gson.Gson
import com.sameerasw.balance.R
import com.sameerasw.balance.gumroad.data.GumroadPayout
import com.sameerasw.balance.sponsors.data.api.GitHubApi
import com.sameerasw.balance.sponsors.data.api.GraphQlRequest
import com.sameerasw.balance.sponsors.data.api.SavedSponsors
import com.sameerasw.balance.sponsors.data.api.SponsorActivityDto
import com.sameerasw.balance.sponsors.data.api.ViewerDto
import java.io.IOException
import java.time.LocalDate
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

class SponsorsException(message: String) : Exception(message)

class SponsorsRepository private constructor(private val context: Context) {
    private val api = GitHubApi.instance
    private val gson = Gson()

    // Kept out of backups by backup_rules.xml and data_extraction_rules.xml
    private val account = context.getSharedPreferences(ACCOUNT_PREFS, Context.MODE_PRIVATE)
    private val refreshLock = Mutex()

    private val token = MutableStateFlow(account.getString(KEY_TOKEN, null).orEmpty())
    private val _saved = MutableStateFlow(readSaved())

    val isConnected: Boolean
        get() = token.value.isNotEmpty()

    // Null while not connected
    val saved: StateFlow<SavedSponsors?> = _saved.asStateFlow()

    val payouts: Flow<List<GumroadPayout>> = _saved.map { SponsorPayouts.toPayouts(it?.payouts.orEmpty(), LocalDate.now()) }

    val isRefreshDue: Boolean
        get() =
            // Saved by a version that didn't load the picture yet
            _saved.value?.avatarUrl == null ||
                System.currentTimeMillis() - account.getLong(KEY_LAST_REFRESH, 0L) !in 0 until REFRESH_INTERVAL_MS

    suspend fun connect(newToken: String) {
        val viewer = fetch(newToken)
        refreshLock.withLock {
            account.edit {
                putString(KEY_TOKEN, newToken)
                putLong(KEY_SPONSORS_SINCE, System.currentTimeMillis())
            }
            token.value = newToken
            save(viewer)
        }
    }

    suspend fun disconnect() =
        refreshLock.withLock {
            account.edit { clear() }
            token.value = ""
            _saved.value = null
        }

    // Returns the sponsors that are new since the last refresh, oldest first.
    suspend fun refresh(): List<SponsorActivityDto> =
        refreshLock.withLock {
            val currentToken = token.value
            if (currentToken.isEmpty()) return@withLock emptyList()
            save(fetch(currentToken))
            val since = account.getLong(KEY_SPONSORS_SINCE, 0L)
            val newSponsors =
                _saved.value
                    ?.recent
                    .orEmpty()
                    .filter { (it.createdMillis ?: 0L) > since }
                    .sortedBy { it.createdMillis }
            newSponsors.lastOrNull()?.createdMillis?.let { newest -> account.edit { putLong(KEY_SPONSORS_SINCE, newest) } }
            newSponsors
        }

    private fun save(viewer: ViewerDto) {
        val updated =
            SavedSponsors(
                login = viewer.login,
                avatarUrl = viewer.avatarUrl,
                monthlyIncomeCents = viewer.monthlyEstimatedSponsorsIncomeInCents ?: 0L,
                sponsorCount = viewer.sponsorshipsAsMaintainer?.totalCount ?: 0,
                payouts =
                    SponsorPayouts.update(
                        saved = _saved.value?.payouts.orEmpty(),
                        nextDate = viewer.sponsorsListing?.nextPayoutDate?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                        nextCents = viewer.estimatedNextSponsorsPayoutInCents ?: 0L,
                        today = LocalDate.now(),
                    ),
                recent = viewer.sponsorsActivities?.nodes.orEmpty().filterNotNull(),
            )
        account.edit {
            putString(KEY_SAVED, gson.toJson(updated))
            putLong(KEY_LAST_REFRESH, System.currentTimeMillis())
        }
        _saved.value = updated
    }

    private suspend fun fetch(token: String): ViewerDto =
        withContext(Dispatchers.IO) {
            val response =
                try {
                    api.query("Bearer $token", GraphQlRequest(GitHubApi.SPONSORS_QUERY))
                } catch (e: CancellationException) {
                    throw e
                } catch (e: HttpException) {
                    throw SponsorsException(
                        context.getString(if (e.code() == 401) R.string.sponsors_error_token else R.string.sponsors_error_generic),
                    )
                } catch (_: IOException) {
                    throw SponsorsException(context.getString(R.string.sponsors_error_offline))
                } catch (_: Exception) {
                    throw SponsorsException(context.getString(R.string.sponsors_error_generic))
                }
            // Reported with a 200; for a missing permission the message names the one it needs
            response.errors?.firstOrNull()?.let {
                throw SponsorsException(it.message ?: context.getString(R.string.sponsors_error_generic))
            }
            val viewer = response.data?.viewer ?: throw SponsorsException(context.getString(R.string.sponsors_error_generic))
            if (viewer.sponsorsListing == null) throw SponsorsException(context.getString(R.string.sponsors_error_no_profile))
            viewer
        }

    private fun readSaved(): SavedSponsors? =
        account.getString(KEY_SAVED, null)?.let { json -> runCatching { gson.fromJson(json, SavedSponsors::class.java) }.getOrNull() }

    companion object {
        private const val ACCOUNT_PREFS = "github_account"
        private const val KEY_TOKEN = "access_token"
        private const val KEY_SAVED = "sponsors"
        private const val KEY_LAST_REFRESH = "last_refresh"
        private const val KEY_SPONSORS_SINCE = "sponsors_since"
        private const val REFRESH_INTERVAL_MS = 60 * 60 * 1000L

        @Volatile
        private var instance: SponsorsRepository? = null

        fun getInstance(context: Context): SponsorsRepository =
            instance ?: synchronized(this) {
                instance ?: SponsorsRepository(context.applicationContext).also { instance = it }
            }
    }
}
