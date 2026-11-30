package com.finsmart.app.data

import com.finsmart.app.data.remote.ApiService
import com.finsmart.app.data.remote.TransactionCreate
import com.finsmart.app.data.remote.TransactionRead

class TransactionsRepository(private val api: ApiService) {

    suspend fun list(limit: Int = 50, offset: Int = 0): Result<List<TransactionRead>> = runCatchingApi {
        val resp = api.listTransactions(limit = limit, offset = offset)
        requireBody(resp, "Не удалось загрузить транзакции")
    }

    suspend fun create(body: TransactionCreate): Result<TransactionRead> = runCatchingApi {
        val resp = api.createTransaction(body)
        requireBody(resp, "Не удалось создать транзакцию")
    }

    suspend fun delete(txId: Long): Result<Unit> = runCatchingApi {
        val resp = api.deleteTransaction(txId)
        if (!resp.isSuccessful) {
            throw ApiException(parseError(resp) ?: "Не удалось удалить транзакцию")
        }
    }
}
