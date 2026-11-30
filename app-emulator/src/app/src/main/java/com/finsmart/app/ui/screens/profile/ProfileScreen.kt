package com.finsmart.app.ui.screens.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.finsmart.app.core.AppContainer
import com.finsmart.app.core.vmFactory
import com.finsmart.app.data.ApiException
import com.finsmart.app.data.AuthRepository
import com.finsmart.app.ui.screens.dashboard.ProfileHeader
import com.finsmart.app.ui.screens.import.DarkButton
import com.finsmart.app.ui.screens.import.ImportColors
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repository: AuthRepository,
    private val container: com.finsmart.app.core.AppContainer,
) : ViewModel() {

    var state by mutableStateOf(
        com.finsmart.app.ui.screens.dashboard.HomeUiState(isLoading = true)
    )
        private set

    init {
        loadProfile()
    }

    fun loadProfile() {
        viewModelScope.launch {
            state = com.finsmart.app.ui.screens.dashboard.HomeUiState(isLoading = true)
            repository.me().fold(
                onSuccess = {
                    state = com.finsmart.app.ui.screens.dashboard.HomeUiState(isLoading = false, email = it.email)
                },
                onFailure = {
                    val message = (it as? ApiException)?.message ?: "Не удалось загрузить профиль"
                    state = com.finsmart.app.ui.screens.dashboard.HomeUiState(isLoading = false, errorMessage = message)
                },
            )
        }
    }

    fun logout(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            repository.logout()
            container.resetLocalData()
            onLoggedOut()
        }
    }
}

@Composable
fun ProfileScreen(
    onHistory: () -> Unit,
    onTransactions: () -> Unit,
    onLogout: () -> Unit,
    container: AppContainer,
) {
    val viewModel: ProfileViewModel = viewModel(factory = vmFactory { ProfileViewModel(container.authRepository, container) })
    val state = viewModel.state

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ImportColors.ScreenBg)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        ProfileHeader(
            email = state.email,
            isLoading = state.isLoading,
            errorMessage = state.errorMessage,
            onRetry = viewModel::loadProfile,
        )

        Spacer(modifier = Modifier.height(20.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(ImportColors.CardBgDark)
                .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Text(
                "Сквозная анонимизация",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFFA5B4FC),
            )
            HorizontalDivider(
                color = ImportColors.DashedBorder,
                thickness = (0.7).dp,
                modifier = Modifier.padding(vertical = 10.dp),
            )
            Text(
                "Мы генерируем анонимный токен сессии. Ваша личность и пароль " +
                    "не связываются с базой транзакций.",
                fontSize = 12.sp,
                color = ImportColors.TextSecondary,
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        DarkButton("История загрузок", onClick = onHistory, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(10.dp))
        DarkButton("Транзакции", onClick = onTransactions, modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(10.dp))
        DarkButton("Выйти из аккаунта", onClick = { viewModel.logout(onLogout) }, modifier = Modifier.fillMaxWidth())

        Spacer(modifier = Modifier.height(24.dp))
    }
}
