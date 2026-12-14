package com.finsmart.app

import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.math.ceil

/** Тесты расчётов, используемых в экране целей. */
class GoalMathTest {

    private fun monthlyPayment(remaining: Long, months: Int): Long =
        if (months <= 0) 0 else ceil(remaining.toDouble() / months.toDouble()).toLong()

    @Test
    fun monthlyPaymentRoundsUp() {
        assertEquals(17L, monthlyPayment(100, 6))
        assertEquals(33334L, monthlyPayment(200000, 6))
        assertEquals(0L, monthlyPayment(200000, 0))
    }

    @Test
    fun rubFormattingGroupsThousands() {
        fun format(value: Long) = value.toString().reversed().chunked(3).joinToString(" ").reversed()
        assertEquals("1 500", format(1500))
        assertEquals("200 000", format(200000))
        assertEquals("0", format(0))
    }
}
