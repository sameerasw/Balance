package com.sameerasw.balance.coffee

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.sameerasw.balance.coffee.data.CoffeeException
import com.sameerasw.balance.coffee.data.CoffeeRepository
import com.sameerasw.balance.coffee.notifications.CoffeeChecks
import com.sameerasw.balance.widget.SummaryWidget
import kotlinx.coroutines.launch

class CoffeeViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = CoffeeRepository.getInstance(application)

    val events = repository.events
    val past = repository.past

    var isConnected by mutableStateOf(repository.isConnected)
        private set
    var isLoading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var isImporting by mutableStateOf(false)
        private set
    var importError by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch { repository.loadSaved() }
        viewModelScope.launch { repository.observeConnected().collect { isConnected = it } }
    }

    fun connect(key: String) {
        if (key.isBlank()) return
        load {
            repository.connect(key.trim())
            CoffeeChecks.schedule(getApplication())
            SummaryWidget().updateAll(getApplication())
        }
    }

    fun refresh(force: Boolean = false) {
        if (!repository.isConnected || (!force && !repository.isRefreshDue)) return
        load { CoffeeChecks.refresh(getApplication()) }
    }

    fun importPast(
        token: String,
        onDone: () -> Unit,
    ) {
        if (isImporting || token.isBlank()) return
        isImporting = true
        importError = null
        viewModelScope.launch {
            try {
                repository.importPast(token)
                SummaryWidget().updateAll(getApplication())
                onDone()
            } catch (e: CoffeeException) {
                importError = e.message
            } finally {
                isImporting = false
            }
        }
    }

    fun disconnect() {
        viewModelScope.launch {
            repository.disconnect()
            CoffeeChecks.cancel(getApplication())
            SummaryWidget().updateAll(getApplication())
            error = null
        }
    }

    private fun load(block: suspend () -> Unit) {
        if (isLoading) return
        isLoading = true
        error = null
        viewModelScope.launch {
            try {
                block()
            } catch (e: CoffeeException) {
                error = e.message
            } finally {
                isLoading = false
            }
        }
    }
}
