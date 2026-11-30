package com.finsmart.app.ui.screens.goals

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsmart.app.data.GoalsRepository
import com.finsmart.app.data.StatisticsRepository
import com.finsmart.app.data.local.Goal
import kotlinx.coroutines.launch

data class GoalsUiState(
    val isLoading: Boolean = true,
    val goals: List<Goal> = emptyList(),
    val errorMessage: String? = null,

    val availableRub: Long? = null,
)

class GoalsViewModel(
    private val repo: GoalsRepository,
    private val statistics: StatisticsRepository,
) : ViewModel() {

    var state by mutableStateOf(GoalsUiState())
        private set

    val goals: List<Goal> get() = state.goals

    init { reload() }

    fun reload() {
        viewModelScope.launch {
            state = state.copy(isLoading = state.goals.isEmpty(), errorMessage = null)
            repo.list().fold(
                onSuccess = { state = state.copy(isLoading = false, goals = it) },
                onFailure = { state = state.copy(isLoading = false, goals = state.goals, errorMessage = it.message) },
            )

            statistics.incomeExpense().onSuccess { stats ->
                state = state.copy(availableRub = com.finsmart.app.data.availableFrom(stats))
            }
        }
    }

    fun topUp(goalId: String, amountRub: Long) {
        if (amountRub <= 0) return
        viewModelScope.launch {
            val current = state.goals.firstOrNull { it.id == goalId } ?: return@launch
            val newCurrent = current.currentAmountRub + amountRub
            repo.topUp(goalId, newCurrent).fold(
                onSuccess = { updated ->
                    state = state.copy(goals = state.goals.map { if (it.id == goalId) updated else it })
                },
                onFailure = { error ->

                    state = state.copy(
                        goals = repo.topUpLocal(current.copy(currentAmountRub = newCurrent)),
                        errorMessage = error.message,
                    )
                },
            )
        }
    }

    fun remove(goalId: String) {
        viewModelScope.launch {
            repo.delete(goalId)
            state = state.copy(goals = state.goals.filter { it.id != goalId })
        }
    }
}
