package com.finsmart.app.ui.screens.import

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsmart.app.core.AppContainer
import com.finsmart.app.data.local.HistoryRecord
import kotlinx.coroutines.launch

data class HistoryUiState(
    val isLoading: Boolean = true,
    val records: List<HistoryRecord> = emptyList(),
)

class HistoryViewModel(
    private val container: AppContainer,
) : ViewModel() {

    var state by mutableStateOf(HistoryUiState())
        private set

    init {
        viewModelScope.launch {
            val records = container.statementHistory.load(container.tokenStore.userKey)
            state = HistoryUiState(isLoading = false, records = records.reversed())
        }
    }

    fun clear() {
        container.statementHistory.clear()
        state = HistoryUiState(isLoading = false, records = emptyList())
    }
}
