package com.finsmart.app.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

class TokenStore(context: Context) {

    private val prefs: SharedPreferences by lazy {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()

        EncryptedSharedPreferences.create(
            context,
            FILE_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    val token: String?
        get() = prefs.getString(KEY_TOKEN, null)

    val userKey: String
        get() = prefs.getString(KEY_USER, "") ?: ""

    fun save(token: String) {
        prefs.edit().putString(KEY_TOKEN, token).apply()
    }

    fun saveUser(email: String) {
        prefs.edit().putString(KEY_USER, email).apply()
    }

    fun clear() {
        prefs.edit().remove(KEY_TOKEN).remove(KEY_USER).apply()
    }

    fun hasToken(): Boolean = !token.isNullOrEmpty()

    private companion object {
        const val FILE_NAME = "finsmart_secure_prefs"
        const val KEY_TOKEN = "session_token"
        const val KEY_USER = "session_user_email"
    }
}
