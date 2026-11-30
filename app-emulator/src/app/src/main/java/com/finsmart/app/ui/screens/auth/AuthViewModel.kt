package com.finsmart.app.ui.screens.auth

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finsmart.app.core.AppContainer
import com.finsmart.app.core.vmFactory
import com.finsmart.app.data.ApiException
import com.finsmart.app.data.AuthRepository
import com.finsmart.app.util.Validator
import kotlinx.coroutines.launch

data class AuthUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
)

open class AuthViewModel(
    private val repository: AuthRepository,
    private val startInRegister: Boolean,
) : ViewModel() {

    var email by mutableStateOf("")
        private set
    var password by mutableStateOf("")
        private set
    var passwordRepeat by mutableStateOf("")
        private set

    var state by mutableStateOf(AuthUiState())
        private set

    val isRegisterMode: Boolean get() = startInRegister

    fun onEmailChange(value: String) { email = value }
    fun onPasswordChange(value: String) { password = value }
    fun onPasswordRepeatChange(value: String) { passwordRepeat = value }

    private fun validate(): String? {
        Validator.email(email)?.let { return it }
        Validator.password(password)?.let { return it }
        if (startInRegister && password != passwordRepeat) return "Пароли не совпадают"
        return null
    }

    fun submit(onSuccess: () -> Unit) {
        val validationMessage = validate()
        if (validationMessage != null) {
            state = state.copy(errorMessage = validationMessage)
            return
        }
        viewModelScope.launch {
            state = state.copy(isLoading = true, errorMessage = null)

            val result = runCatching {
                if (startInRegister) {
                    repository.register(email.trim(), password).getOrThrow()
                    repository.login(email.trim(), password).getOrThrow()
                } else {
                    repository.login(email.trim(), password).getOrThrow()
                }
            }
            state = result.fold(
                onSuccess = { AuthUiState(isLoading = false) },
                onFailure = {
                    val message = (it as? ApiException)?.message ?: "Что-то пошло не так"
                    AuthUiState(isLoading = false, errorMessage = message)
                },
            )
            if (state.errorMessage == null) onSuccess()
        }
    }
}

object AuthViewModelFactory {
    fun register(container: AppContainer) = vmFactory { AuthViewModel(container.authRepository, true) }
    fun login(container: AppContainer) = vmFactory { AuthViewModel(container.authRepository, false) }
}
