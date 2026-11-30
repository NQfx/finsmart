package com.finsmart.app.data

import com.finsmart.app.data.local.Goal
import com.finsmart.app.data.local.GoalsStore
import com.finsmart.app.data.remote.ApiService
import com.finsmart.app.data.remote.GoalCreate
import com.finsmart.app.data.remote.GoalRead
import java.time.LocalDate
import java.time.ZoneId

class GoalsRepository(
    private val api: ApiService,
    private val store: GoalsStore,
) {

    suspend fun list(): Result<List<Goal>> = runCatchingApi {
        val resp = api.listGoals()
        val remote = requireBody(resp, "Не удалось загрузить цели").map { it.toLocal() }
        store.replaceAll(remote)
        remote
    }.recoverCatching { store.load() }

    suspend fun create(name: String, targetAmountRub: Long, targetDateMillis: Long?, accountId: Long?): Result<Goal> = runCatchingApi {
        val deadline = targetDateMillis?.let {
            java.time.Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        }
        val body = GoalCreate(
            name = name,
            targetAmount = targetAmountRub.toString(),
            deadline = deadline,
            accountId = accountId,
        )
        val resp = api.createGoal(body)
        val created = requireBody(resp, "Не удалось создать цель").toLocal()
        store.upsert(created)
        created
    }.recoverCatching {

        val list = store.add(name, targetAmountRub, targetDateMillis)
        list.last()
    }

    suspend fun delete(goalId: String): Result<Unit> = runCatchingApi {
        goalId.toLongOrNull()?.let { id ->
            val resp = api.deleteGoal(id)
            if (!resp.isSuccessful && resp.code() != 404) {
                throw ApiException(parseError(resp) ?: "Не удалось удалить цель")
            }
        }
        store.remove(goalId)
        Unit
    }.recoverCatching {
        store.remove(goalId)
    }

    suspend fun topUp(goalId: String, newCurrentRub: Long): Result<Goal> = runCatchingApi {
        val id = goalId.toLongOrNull() ?: throw ApiException("Некорректный id цели")
        val resp = api.updateGoal(
            id,
            mapOf("current_amount" to java.math.BigDecimal.valueOf(newCurrentRub).toPlainString()),
        )
        val updated = requireBody(resp, "Не удалось пополнить цель").toLocal()
        store.upsert(updated)
        updated
    }

    fun topUpLocal(goal: Goal): List<Goal> = store.update(goal)

    private fun GoalRead.toLocal(): Goal = Goal(
        id = id.toString(),
        name = name,
        targetAmountRub = targetAmount.toBigDecimalOrNull()?.toLong() ?: 0L,
        currentAmountRub = currentAmount.toBigDecimalOrNull()?.toLong() ?: 0L,
        targetDateMillis = deadline?.let {
            runCatching { LocalDate.parse(it).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli() }.getOrNull()
        },
        createdAtMillis = System.currentTimeMillis(),
    )
}
