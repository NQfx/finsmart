package com.finsmart.app.data.local

import android.content.Context
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class GoalsStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }

    private val file: File
        get() = File(context.filesDir, FILE_NAME)

    @Synchronized
    fun load(): List<Goal> = try {
        json.decodeFromString(ListSerializer(Goal.serializer()), file.readText())
    } catch (_: Exception) {
        emptyList()
    }

    @Synchronized
    fun add(name: String, targetAmountRub: Long, targetDateMillis: Long?): List<Goal> {
        val goal = Goal(
            id = UUID.randomUUID().toString(),
            name = name,
            targetAmountRub = targetAmountRub,
            currentAmountRub = 0,
            targetDateMillis = targetDateMillis,
            createdAtMillis = System.currentTimeMillis(),
        )
        return save(load() + goal)
    }

    @Synchronized
    fun update(goal: Goal): List<Goal> =
        save(load().map { if (it.id == goal.id) goal else it })

    @Synchronized
    fun remove(goalId: String): List<Goal> =
        save(load().filter { it.id != goalId })

    @Synchronized
    fun replaceAll(goals: List<Goal>): List<Goal> = save(goals)

    @Synchronized
    fun upsert(goal: Goal): List<Goal> {
        val current = load()
        val exists = current.any { it.id == goal.id }
        return save(if (exists) current.map { if (it.id == goal.id) goal else it } else current + goal)
    }

    private fun save(goals: List<Goal>): List<Goal> {
        file.writeText(json.encodeToString(ListSerializer(Goal.serializer()), goals))
        return goals
    }

    private companion object {
        const val FILE_NAME = "goals.json"
    }
}
