package com.finsmart.app.data

import com.finsmart.app.data.local.ArticlesCache
import com.finsmart.app.data.remote.ApiService
import com.finsmart.app.data.remote.ArticleDetail
import com.finsmart.app.data.remote.ArticleListItem

class ArticlesRepository(
    private val api: ApiService,
    private val cache: ArticlesCache,
) {

    fun cachedFeed(): List<ArticleListItem> = cache.loadFeed().items

    fun cacheUpdatedAt(): Long = cache.loadFeed().updatedAtMillis

    suspend fun refreshFeed(): Result<List<ArticleListItem>> = runCatchingApi {
        val resp = api.getArticles(cursor = null, limit = 20)
        val body = requireBody(resp, "Не удалось загрузить статьи")
        cache.saveFeed(body.articles)
        body.articles
    }

    suspend fun getDetail(articleId: String, forceRefresh: Boolean = false): Result<ArticleDetail> = runCatchingApi {
        if (!forceRefresh) {
            cache.loadDetail(articleId)?.let { return@runCatchingApi it }
        }
        val resp = api.getArticle(articleId)
        val detail = requireBody(resp, "Не удалось загрузить статью")
        cache.saveDetail(detail)
        detail
    }
}
