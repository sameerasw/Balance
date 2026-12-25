package com.sameerasw.balance.sponsors

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sameerasw.balance.sponsors.data.GitHubSignIn
import com.sameerasw.balance.sponsors.data.SignInCode
import com.sameerasw.balance.sponsors.data.SponsorsException
import com.sameerasw.balance.sponsors.data.SponsorsRepository
import com.sameerasw.balance.sponsors.notifications.SponsorChecks
import com.sameerasw.balance.widget.SummaryWidget
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class SponsorsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = SponsorsRepository.getInstance(application)
    private val signIn = GitHubSignIn(application)
    private var signInJob: Job? = null

    val saved = repository.saved

    var isLoading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    // Set while waiting for it to be approved on GitHub
    var signInCode by mutableStateOf<SignInCode?>(null)
        private set

    fun startSignIn() {
        signInJob =
            load {
                try {
                    val code = signIn.requestCode()
                    signInCode = code
                    repository.connect(signIn.awaitToken(code))
                    SponsorChecks.schedule(getApplication())
                    SummaryWidget().updateAll(getApplication())
                } finally {
                    signInCode = null
                }
            }
    }

    fun cancelSignIn() {
        signInJob?.cancel()
        error = null
    }

    fun refresh(force: Boolean = false) {
        if (!repository.isConnected || (!force && !repository.isRefreshDue)) return
        load { SponsorChecks.refresh(getApplication()) }
    }

    fun disconnect() {
        viewModelScope.launch {
            repository.disconnect()
            SponsorChecks.cancel(getApplication())
            SummaryWidget().updateAll(getApplication())
            error = null
        }
    }

    private fun load(block: suspend () -> Unit): Job? {
        if (isLoading) return null
        isLoading = true
        error = null
        return viewModelScope.launch {
            try {
                block()
            } catch (e: SponsorsException) {
                error = e.message
            } finally {
                isLoading = false
            }
        }
    }
}
