package com.finsmart.app.data

import com.finsmart.app.data.local.TokenStore
import com.finsmart.app.data.remote.ApiService
import com.finsmart.app.data.remote.LoginRequest
import com.finsmart.app.data.remote.RegisterRequest
import com.finsmart.app.data.remote.UserRead

class AuthRepository(
    private val api: ApiService,
    private val tokenStore: TokenStore,
) {

    suspend fun register(email: String, password: String): Result<UserRead> = runCatchingApi {
        val resp = api.register(RegisterRequest(email, password))
        requireBody(resp, "Не удалось зарегистрироваться")
    }

    suspend fun login(email: String, password: String): Result<UserRead> = runCatchingApi {
        val resp = api.login(LoginRequest(email, password))
        val token = requireBody(resp, "Неверный email или пароль").accessToken
        tokenStore.save(token)
        tokenStore.saveUser(email)

        val me = api.me()
        if (!me.isSuccessful) {
            tokenStore.clear()
            throw ApiException(parseError(me) ?: "Не удалось получить профиль")
        }
        me.body() ?: throw ApiException("Не удалось получить профиль")
    }

    suspend fun logout(): Result<Unit> = runCatchingApi {
        runCatching { api.logout() }
        tokenStore.clear()
    }

    suspend fun me(): Result<UserRead> = runCatchingApi {
        val resp = api.me()
        if (resp.code() == 401) {
            tokenStore.clear()
            throw ApiException("Сессия недействительна, войдите заново")
        }
        requireBody(resp, "Не удалось получить профиль")
    }

    fun isSignedIn(): Boolean = tokenStore.hasToken()
}
