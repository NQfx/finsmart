package com.finsmart.app.ui.screens.dashboard

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsmart.app.data.StatisticsRepository
import com.finsmart.app.data.AuthRepository
import com.finsmart.app.data.remote.IncomeExpenseCategoryOut
import com.finsmart.app.data.remote.IncomeExpenseOut
import com.finsmart.app.data.remote.IncomeExpenseTimeseriesOut
import kotlinx.coroutines.launch

data class HomeUiState(
    val isLoading: Boolean = true,
    val email: String? = null,
    val errorMessage: String? = null,
    val stats: IncomeExpenseOut? = null,
    val categories: List<IncomeExpenseCategoryOut> = emptyList(),
    val timeseries: List<IncomeExpenseTimeseriesOut> = emptyList(),
)

class HomeViewModel(
    private val auth: AuthRepository,
    private val statistics: StatisticsRepository,
    private val container: com.finsmart.app.core.AppContainer,
) : ViewModel() {

    var state by mutableStateOf(HomeUiState())
        private set

    init { load() }

    fun load() {
        viewModelScope.launch {
            state = state.copy(isLoading = true, errorMessage = null)
            auth.me().fold(
                onSuccess = { user ->

                    container.tokenStore.saveUser(user.email)
                    state = state.copy(email = user.email, isLoading = false)
                },
                onFailure = { state = state.copy(errorMessage = it.message, isLoading = false) },
            )

            statistics.incomeExpense().onSuccess { state = state.copy(stats = it) }
            statistics.categories().onSuccess { state = state.copy(categories = it) }
            statistics.timeseries().onSuccess { state = state.copy(timeseries = it) }
        }
    }
}
