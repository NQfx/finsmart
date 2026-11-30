package com.finsmart.app.data.local

import android.content.Context
import com.finsmart.app.data.remote.ArticleDetail
import com.finsmart.app.data.remote.ArticleListItem
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File

@Serializable
data class ArticlesCachePayload(

    val updatedAtMillis: Long = 0L,
    val items: List<ArticleListItem> = emptyList(),
)

class ArticlesCache(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private val feedFile: File
        get() = File(context.filesDir, FEED_FILE)

    private val detailsDir: File
        get() = File(context.filesDir, DETAILS_DIR).also { it.mkdirs() }

    @Synchronized
    fun loadFeed(): ArticlesCachePayload = try {
        json.decodeFromString(ArticlesCachePayload.serializer(), feedFile.readText())
    } catch (_: Exception) {
        ArticlesCachePayload()
    }

    @Synchronized
    fun saveFeed(items: List<ArticleListItem>) {
        val payload = ArticlesCachePayload(
            updatedAtMillis = System.currentTimeMillis(),
            items = items,
        )
        feedFile.writeText(json.encodeToString(ArticlesCachePayload.serializer(), payload))
    }

    @Synchronized
    fun clear() {
        if (feedFile.exists()) feedFile.delete()
        if (detailsDir.exists()) detailsDir.listFiles()?.forEach { it.delete() }
    }

    @Synchronized
    fun loadDetail(id: String): ArticleDetail? = try {
        val f = File(detailsDir, safeName(id))
        if (!f.exists()) null else json.decodeFromString(ArticleDetail.serializer(), f.readText())
    } catch (_: Exception) {
        null
    }

    @Synchronized
    fun saveDetail(detail: ArticleDetail) {
        File(detailsDir, safeName(detail.id))
            .writeText(json.encodeToString(ArticleDetail.serializer(), detail))
    }

    private fun safeName(id: String): String = id.replace(Regex("[^a-zA-Z0-9._-]"), "_") + ".json"

    private companion object {
        const val FEED_FILE = "articles_feed.json"
        const val DETAILS_DIR = "articles_detail"
    }
}
