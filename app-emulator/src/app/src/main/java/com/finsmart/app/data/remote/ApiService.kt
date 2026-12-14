package com.finsmart.app.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface ApiService {

    @POST("auth/register")
    suspend fun register(@Body body: RegisterRequest): Response<UserRead>

    @POST("auth/login")
    suspend fun login(@Body body: LoginRequest): Response<TokenResponse>

    @POST("auth/logout")
    suspend fun logout(): Response<Unit>

    @GET("users/me")
    suspend fun me(): Response<UserRead>

    @DELETE("users/me")
    suspend fun deleteMe(): Response<Unit>

    @GET("accounts/")
    suspend fun listAccounts(): Response<List<AccountRead>>

    @POST("accounts/")
    suspend fun createAccount(@Body body: AccountCreate): Response<AccountRead>

    @GET("accounts/{account_id}")
    suspend fun getAccount(@Path("account_id") accountId: Long): Response<AccountRead>

    @PATCH("accounts/{account_id}")
    suspend fun updateAccount(
        @Path("account_id") accountId: Long,
        @Body body: AccountUpdate,
    ): Response<AccountRead>

    @DELETE("accounts/{account_id}")
    suspend fun deleteAccount(@Path("account_id") accountId: Long): Response<Unit>

    @GET("transactions/")
    suspend fun listTransactions(
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
    ): Response<List<TransactionRead>>

    @POST("transactions/")
    suspend fun createTransaction(@Body body: TransactionCreate): Response<TransactionRead>

    @GET("transactions/{tx_id}")
    suspend fun getTransaction(@Path("tx_id") txId: Long): Response<TransactionRead>

    @PATCH("transactions/{tx_id}")
    suspend fun updateTransaction(
        @Path("tx_id") txId: Long,
        @Body body: TransactionUpdate,
    ): Response<TransactionRead>

    @DELETE("transactions/{tx_id}")
    suspend fun deleteTransaction(@Path("tx_id") txId: Long): Response<Unit>

    @POST("transactions/confirm")
    suspend fun confirmTransactions(@Body body: List<Long>): Response<List<TransactionRead>>

    @GET("goals/")
    suspend fun listGoals(
        @Query("limit") limit: Int = 50,
        @Query("offset") offset: Int = 0,
    ): Response<List<GoalRead>>

    @POST("goals/")
    suspend fun createGoal(@Body body: GoalCreate): Response<GoalRead>

    @GET("goals/{goal_id}")
    suspend fun getGoal(@Path("goal_id") goalId: Long): Response<GoalRead>

    @PATCH("goals/{goal_id}")
    suspend fun updateGoal(
        @Path("goal_id") goalId: Long,
        @Body body: Map<String, String>,
    ): Response<GoalRead>

    @DELETE("goals/{goal_id}")
    suspend fun deleteGoal(@Path("goal_id") goalId: Long): Response<Unit>

    @GET("articles/")
    suspend fun getArticles(
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = 20,
    ): Response<ArticleListResponse>

    @GET("articles/{article_id}")
    suspend fun getArticle(@Path("article_id") articleId: String): Response<ArticleDetail>

    @GET("statistics/income-expense")
    suspend fun getIncomeExpense(
        @Query("date_from") dateFrom: String? = null,
        @Query("date_to") dateTo: String? = null,
        @Query("account_id") accountId: Long? = null,
    ): Response<IncomeExpenseOut>

    @GET("statistics/income-expense/categories")
    suspend fun getCategoryStats(
        @Query("date_from") dateFrom: String? = null,
        @Query("date_to") dateTo: String? = null,
        @Query("account_id") accountId: Long? = null,
    ): Response<List<IncomeExpenseCategoryOut>>

    @GET("statistics/timeseries/")
    suspend fun getTimeseries(
        @Query("timeframe") timeframe: String,
        @Query("date_from") dateFrom: String? = null,
        @Query("date_to") dateTo: String? = null,
        @Query("account_id") accountId: Long? = null,
    ): Response<List<IncomeExpenseTimeseriesOut>>

    @GET("statistics/timeseries/categories/{category}")
    suspend fun getCategoryTimeseries(
        @Path("category") category: String,
        @Query("timeframe") timeframe: String,
    ): Response<List<IncomeExpenseTimeseriesOut>>

    @GET("statistics/goals")
    suspend fun getGoalsStats(
        @Query("account_id") accountId: Long? = null,
    ): Response<List<GoalStatOut>>

    @GET("statistics/goals/{goal_id}")
    suspend fun getGoalDetailStats(@Path("goal_id") goalId: Long): Response<GoalDetailStatOut>

    @GET("statistics/goals/{goal_id}/recommended-payment")
    suspend fun getGoalRecommendedPayment(@Path("goal_id") goalId: Long): Response<GoalPaymentStatOut>

    @GET("statistics/reports_daily")
    suspend fun getDailyReport(): Response<DailyReport>

    @GET("statistics/reports_monthly")
    suspend fun getMonthlyReport(): Response<MonthlyReport>

    @Multipart
    @POST("files/upload")
    suspend fun uploadFile(
        @Part("account_id") accountId: RequestBody,
        @Part("parser") parser: RequestBody,
        @Part file: MultipartBody.Part,
    ): Response<List<UploadedTransaction>>
}
