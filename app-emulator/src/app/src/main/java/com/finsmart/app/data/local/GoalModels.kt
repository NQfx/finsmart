package com.finsmart.app.data.local

import kotlinx.serialization.Serializable

@Serializable
data class Goal(

    val id: String,

    val name: String,

    val targetAmountRub: Long,

    val currentAmountRub: Long = 0,

    val targetDateMillis: Long? = null,

    val createdAtMillis: Long,
) {

    fun progressPercent(): Int {
        if (targetAmountRub <= 0) return 0
        return (currentAmountRub * 100 / targetAmountRub).toInt().coerceIn(0, 100)
    }
}
