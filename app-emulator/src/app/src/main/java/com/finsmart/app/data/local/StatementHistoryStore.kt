package com.finsmart.app.data.local

import android.content.Context
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File

class StatementHistoryStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private val file: File
        get() = File(context.filesDir, FILE_NAME)

    @Synchronized
    private fun all(): List<HistoryRecord> = try {
        json.decodeFromString(ListSerializer(HistoryRecord.serializer()), file.readText())
    } catch (_: Exception) {
        emptyList()
    }

    @Synchronized
    fun load(userKey: String): List<HistoryRecord> =
        all().filter { it.userKey == userKey }

    @Synchronized
    fun addForUser(record: HistoryRecord): List<HistoryRecord> {
        val updated = all().filter { it.userKey == record.userKey } + record
        file.writeText(encode(updated))
        return updated
    }

    @Synchronized
    fun clear() {
        if (file.exists()) file.delete()
    }

    private fun encode(records: List<HistoryRecord>): String =
        json.encodeToString(ListSerializer(HistoryRecord.serializer()), records)

    private companion object {
        const val FILE_NAME = "statement_history.json"
    }
}
