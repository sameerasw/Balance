package com.sameerasw.balance.sponsors.data

import android.content.Context
import android.os.SystemClock
import com.sameerasw.balance.R
import com.sameerasw.balance.sponsors.data.api.DeviceTokenDto
import com.sameerasw.balance.sponsors.data.api.GitHubSignInApi
import java.io.IOException
import kotlinx.coroutines.delay
import retrofit2.HttpException

data class SignInCode(
    val userCode: String,
    val verificationUri: String,
    val deviceCode: String,
    val intervalSeconds: Long,
    val expiresInSeconds: Long,
)

class GitHubSignIn(private val context: Context) {
    private val api = GitHubSignInApi.instance

    suspend fun requestCode(): SignInCode {
        val code =
            try {
                api.requestCode(GitHubSignInApi.CLIENT_ID, GitHubSignInApi.SCOPES)
            } catch (_: IOException) {
                throw SponsorsException(context.getString(R.string.sponsors_error_offline))
            } catch (_: HttpException) {
                throw failure()
            }
        return SignInCode(
            userCode = code.userCode ?: throw failure(),
            verificationUri = code.verificationUri ?: throw failure(),
            deviceCode = code.deviceCode ?: throw failure(),
            intervalSeconds = code.interval ?: DEFAULT_INTERVAL_SECONDS,
            expiresInSeconds = code.expiresIn ?: DEFAULT_EXPIRY_SECONDS,
        )
    }

    // Waits until the code is approved in the browser.
    suspend fun awaitToken(code: SignInCode): String {
        val deadline = SystemClock.elapsedRealtime() + code.expiresInSeconds * 1000
        var intervalSeconds = code.intervalSeconds
        while (SystemClock.elapsedRealtime() < deadline) {
            delay(intervalSeconds * 1000)
            val response = poll(code) ?: continue
            response.accessToken?.let { return it }
            when (response.error) {
                "authorization_pending" -> Unit
                "slow_down" -> intervalSeconds += SLOW_DOWN_SECONDS
                "expired_token" -> break
                "access_denied" -> throw SponsorsException(context.getString(R.string.sponsors_error_denied))
                else -> throw failure()
            }
        }
        throw SponsorsException(context.getString(R.string.sponsors_error_expired))
    }

    // Null when GitHub can't be reached, which happens briefly while the browser is in front
    private suspend fun poll(code: SignInCode): DeviceTokenDto? =
        try {
            api.requestToken(GitHubSignInApi.CLIENT_ID, code.deviceCode, GitHubSignInApi.GRANT_TYPE)
        } catch (_: IOException) {
            null
        } catch (_: HttpException) {
            null
        }

    private fun failure() = SponsorsException(context.getString(R.string.sponsors_error_generic))

    private companion object {
        const val DEFAULT_INTERVAL_SECONDS = 5L
        const val DEFAULT_EXPIRY_SECONDS = 900L
        const val SLOW_DOWN_SECONDS = 5L
    }
}
