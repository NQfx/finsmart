package com.finsmart.app.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.finsmart.app.core.AppContainer
import com.finsmart.app.ui.screens.import.DarkButton
import com.finsmart.app.ui.screens.import.ImportColors

@Composable
fun RegisterScreen(
    onSuccess: () -> Unit,
    onBackToLogin: () -> Unit,
    container: AppContainer,
) {
    val viewModel: AuthViewModel =
        viewModel(factory = AuthViewModelFactory.register(container))
    AuthForm(
        selectedTab = AuthTab.REGISTER,
        onTab = { if (it == AuthTab.LOGIN) onBackToLogin() },
        title = "Создать аккаунт",
        viewModel = viewModel,
        showPasswordRepeat = true,
        submitLabel = "Зарегистрироваться",
        onSuccess = onSuccess,
    )
}

@Composable
fun LoginScreen(
    onSuccess: () -> Unit,
    onBackToRegister: () -> Unit,
    container: AppContainer,
) {
    val viewModel: AuthViewModel =
        viewModel(factory = AuthViewModelFactory.login(container))
    AuthForm(
        selectedTab = AuthTab.LOGIN,
        onTab = { if (it == AuthTab.REGISTER) onBackToRegister() },
        title = "Вход",
        viewModel = viewModel,
        showPasswordRepeat = false,
        submitLabel = "Войти",
        onSuccess = onSuccess,
    )
}

enum class AuthTab { LOGIN, REGISTER }

@Composable
private fun AuthForm(
    selectedTab: AuthTab,
    onTab: (AuthTab) -> Unit,
    title: String,
    viewModel: AuthViewModel,
    showPasswordRepeat: Boolean,
    submitLabel: String,
    onSuccess: () -> Unit,
) {
    var passwordVisible by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(ImportColors.ScreenBg)
            .systemBarsPadding()
            .padding(horizontal = 16.dp),
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(ImportColors.CardBgDark)
                .padding(4.dp),
        ) {
            AuthTabCell(
                label = "Вход",
                active = selectedTab == AuthTab.LOGIN,
                modifier = Modifier.weight(1f),
                onClick = { onTab(AuthTab.LOGIN) },
            )
            AuthTabCell(
                label = "Регистрация",
                active = selectedTab == AuthTab.REGISTER,
                modifier = Modifier.weight(1f),
                onClick = { onTab(AuthTab.REGISTER) },
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        Text(
            "ФинСмарт",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = ImportColors.GreenText,
        )
        Text(
            "Умный помощник для управления финансами",
            fontSize = 12.sp,
            color = ImportColors.TextTertiary,
            modifier = Modifier.padding(top = 4.dp),
        )

        Spacer(modifier = Modifier.height(28.dp))
        Text(
            title,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = ImportColors.TextPrimary,
        )

        Spacer(modifier = Modifier.height(18.dp))
        DarkField(
            value = viewModel.email,
            onValueChange = viewModel::onEmailChange,
            placeholder = "name@example.com",
            keyboardType = KeyboardType.Email,
        )

        Spacer(modifier = Modifier.height(12.dp))
        DarkField(
            value = viewModel.password,
            onValueChange = viewModel::onPasswordChange,
            placeholder = "Пароль",
            keyboardType = KeyboardType.Password,
            passwordVisible = passwordVisible,
            onToggleVisibility = { passwordVisible = !passwordVisible },
        )

        if (showPasswordRepeat) {
            Spacer(modifier = Modifier.height(12.dp))
            DarkField(
                value = viewModel.passwordRepeat,
                onValueChange = viewModel::onPasswordRepeatChange,
                placeholder = "Повторите пароль",
                keyboardType = KeyboardType.Password,
                passwordVisible = passwordVisible,
                onToggleVisibility = { passwordVisible = !passwordVisible },
            )
        }

        viewModel.state.errorMessage?.let { message ->
            Spacer(modifier = Modifier.height(10.dp))
            Text(message, fontSize = 12.sp, color = ImportColors.RedText)
        }

        Spacer(modifier = Modifier.height(20.dp))
        DarkButton(
            submitLabel,
            onClick = { viewModel.submit(onSuccess) },
            modifier = Modifier.fillMaxWidth().height(52.dp),
        )

        Spacer(modifier = Modifier.height(14.dp))
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Text(
                "Пароль не хранится на устройстве, только сессионный токен",
                fontSize = 11.sp,
                color = ImportColors.TextTertiary,
            )
        }
    }
}

@Composable
private fun AuthTabCell(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) ImportColors.GreenButton else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = 13.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
            color = if (active) Color.White else ImportColors.TextSecondary,
        )
    }
}

@Composable
private fun DarkField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    keyboardType: KeyboardType = KeyboardType.Text,
    passwordVisible: Boolean = true,
    onToggleVisibility: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(ImportColors.CardBg)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        androidx.compose.material3.OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, fontSize = 14.sp, color = ImportColors.TextTertiary) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            visualTransformation = if (keyboardType == KeyboardType.Password && !passwordVisible) {
                PasswordVisualTransformation()
            } else {
                VisualTransformation.None
            },
            colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                focusedBorderColor = ImportColors.GreenButton,
                unfocusedBorderColor = Color.Transparent,
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                cursorColor = ImportColors.GreenButton,
            ),
            modifier = Modifier.weight(1f),
        )
        if (keyboardType == KeyboardType.Password) {
            IconButton(onClick = { onToggleVisibility?.invoke() }, modifier = Modifier.size(32.dp)) {
                Text(if (passwordVisible) "👁" else "👁️", fontSize = 14.sp)
            }
        }
    }
}
