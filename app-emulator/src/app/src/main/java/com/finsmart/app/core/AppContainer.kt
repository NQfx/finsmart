package com.finsmart.app.core

import android.content.Context
import com.finsmart.app.data.ArticlesRepository
import com.finsmart.app.data.AuthRepository
import com.finsmart.app.data.GoalsRepository
import com.finsmart.app.data.StatisticsRepository
import com.finsmart.app.data.StatementRepository
import com.finsmart.app.data.TransactionsRepository
import com.finsmart.app.data.local.ArticlesCache
import com.finsmart.app.data.local.GoalsStore
import com.finsmart.app.data.local.StatementHistoryStore
import com.finsmart.app.data.local.StatementSession
import com.finsmart.app.data.local.TokenStore
import com.finsmart.app.data.local.TransactionsStore
import com.finsmart.app.data.remote.Api
import com.finsmart.app.data.remote.ApiService

class AppContainer(preferencesOwner: Context) {

    val appContext: Context = preferencesOwner.applicationContext

    val tokenStore: TokenStore = TokenStore(preferencesOwner)

    val api: ApiService = Api.create(
        tokenStore = tokenStore,
        baseUrl = NetworkConfig.BASE_URL
    )

    val authRepository: AuthRepository = AuthRepository(api, tokenStore)

    val statementRepository: StatementRepository = StatementRepository(api)

    val statementHistory: StatementHistoryStore = StatementHistoryStore(preferencesOwner)

    val statementSession: StatementSession = StatementSession()

    val goalsStore: GoalsStore = GoalsStore(preferencesOwner)

    val transactionsStore: TransactionsStore = TransactionsStore(preferencesOwner)

    val articlesCache: ArticlesCache = ArticlesCache(preferencesOwner)

    val articlesRepository: ArticlesRepository = ArticlesRepository(api, articlesCache)

    val transactionsRepository: TransactionsRepository = TransactionsRepository(api)

    val goalsRepository: GoalsRepository = GoalsRepository(api, goalsStore)

    val statisticsRepository: StatisticsRepository = StatisticsRepository(api)

    fun resetLocalData() {
        statementRepository.resetAccountCache()
        statementHistory.clear()
        goalsStore.replaceAll(emptyList())
        transactionsStore.replace(com.finsmart.app.data.local.TransactionsData())
        statementSession.consume()
        articlesCache.clear()
    }
}
