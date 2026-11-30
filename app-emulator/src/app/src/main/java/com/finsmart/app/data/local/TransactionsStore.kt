package com.finsmart.app.data.local

import android.content.Context
import kotlinx.serialization.json.Json
import java.io.File

class TransactionsStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private val file: File
        get() = File(context.filesDir, FILE_NAME)

    @Synchronized
    fun load(): TransactionsData = try {
        json.decodeFromString(TransactionsData.serializer(), file.readText())
    } catch (_: Exception) {
        TransactionsData()
    }

    @Synchronized
    fun replace(data: TransactionsData) {
        file.writeText(json.encodeToString(TransactionsData.serializer(), data))
    }

    private companion object {
        const val FILE_NAME = "transactions.json"
    }
}
