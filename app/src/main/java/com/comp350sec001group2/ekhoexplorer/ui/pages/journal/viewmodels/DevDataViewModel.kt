package com.comp350sec001group2.ekhoexplorer.ui.pages.journal.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.comp350sec001group2.ekhoexplorer.Business.Dev.DevDataTools
import com.comp350sec001group2.ekhoexplorer.EkhoApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class DevDataUiState(
    val busy: Boolean = false,
    val status: String? = null,
    val message: String? = null,
)

class DevDataViewModel(private val tools: DevDataTools) : ViewModel() {

    private val _state = MutableStateFlow(DevDataUiState())
    val state: StateFlow<DevDataUiState> = _state.asStateFlow()

    fun onReset() = launchAction { tools.reset { line -> _state.update { it.copy(status = line) } }.summary }

    fun onClear() = launchAction { tools.clear().summary }

    fun onMessageShown() = _state.update { it.copy(message = null) }

    private fun launchAction(action: suspend () -> String) {
        if (_state.value.busy) return
        _state.value = DevDataUiState(busy = true, status = "Starting")
        viewModelScope.launch {
            val message = try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                "Failed: ${e.message ?: e.javaClass.simpleName}"
            }
            _state.value = DevDataUiState(message = message)
        }
    }
}

val devDataViewModelFactory = viewModelFactory {
    initializer {
        val app = this[APPLICATION_KEY] as EkhoApp
        DevDataViewModel(app.container.devDataTools)
    }
}
