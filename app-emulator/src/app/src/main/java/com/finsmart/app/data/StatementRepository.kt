package com.finsmart.app.data

import com.finsmart.app.data.remote.AccountCreate
import com.finsmart.app.data.remote.AccountRead
import com.finsmart.app.data.remote.ApiService
import com.finsmart.app.data.remote.UploadedTransaction
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.File

class StatementRepository(private val api: ApiService) {

    @Volatile
    private var cachedAccountId: Long? = null

    suspend fun ensureDefaultAccount(): Result<Long> = runCatchingApi {
        cachedAccountId?.let { return@runCatchingApi it }
        val existing = requireBody(api.listAccounts(), "Не удалось загрузить счета")
        val id = if (existing.isNotEmpty()) {
            existing.first().id
        } else {
            val account: AccountRead = requireBody(
                api.createAccount(AccountCreate(name = "Основной счёт", type = "checking", balance = "0.00")),
                "Не удалось создать счёт",
            )
            account.id
        }
        cachedAccountId = id
        id
    }

    fun resetAccountCache() {
        cachedAccountId = null
    }

    suspend fun uploadStatement(file: File, accountId: Long): Result<List<UploadedTransaction>> = runCatchingApi {
        val body = MultipartBody.Part.createFormData(
            name = "file",
            filename = file.name,
            body = file.asRequestBody("application/pdf".toMediaTypeOrNull()),
        )
        val accountPart = accountId.toString().toRequestBody("text/plain".toMediaTypeOrNull())
        val parserPart = "sber".toRequestBody("text/plain".toMediaTypeOrNull())
        val resp = api.uploadFile(accountPart, parserPart, body)
        if (resp.code() == 409) {

            emptyList()
        } else {
            requireBody(resp, "Не удалось загрузить выписку")
        }
    }
}
