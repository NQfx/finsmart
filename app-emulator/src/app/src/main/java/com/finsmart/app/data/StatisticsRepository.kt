package com.finsmart.app.data

import com.finsmart.app.data.remote.ApiService
import com.finsmart.app.data.remote.GoalPaymentStatOut
import com.finsmart.app.data.remote.GoalStatOut
import com.finsmart.app.data.remote.IncomeExpenseCategoryOut
import com.finsmart.app.data.remote.IncomeExpenseOut
import com.finsmart.app.data.remote.IncomeExpenseTimeseriesOut

class StatisticsRepository(private val api: ApiService) {

    suspend fun incomeExpense(): Result<IncomeExpenseOut> = runCatchingApi {
        requireBody(api.getIncomeExpense(), "Не удалось загрузить статистику")
    }

    suspend fun categories(): Result<List<IncomeExpenseCategoryOut>> = runCatchingApi {
        requireBody(api.getCategoryStats(), "Не удалось загрузить категории")
    }

    suspend fun timeseries(timeframe: String = "month"): Result<List<IncomeExpenseTimeseriesOut>> = runCatchingApi {
        requireBody(api.getTimeseries(timeframe = timeframe), "Не удалось загрузить динамику")
    }

    suspend fun goals(): Result<List<GoalStatOut>> = runCatchingApi {
        requireBody(api.getGoalsStats(), "Не удалось загрузить статистику целей")
    }

    suspend fun recommendedPayment(goalId: Long): Result<GoalPaymentStatOut> = runCatchingApi {
        requireBody(api.getGoalRecommendedPayment(goalId), "Не удалось получить платёж")
    }
    /** Ежедневный LLM-отчёт по финансам (советы). */
    suspend fun dailyReport(): Result<com.finsmart.app.data.remote.DailyReport> = runCatchingApi {
        requireBody(api.getDailyReport(), "Не удалось загрузить советы")
    }

    suspend fun monthlyReport(): Result<com.finsmart.app.data.remote.MonthlyReport> = runCatchingApi {
        requireBody(api.getMonthlyReport(), "Не удалось загрузить отчёт")
    }
}
