package com.finsmart.app.data

import com.finsmart.app.data.remote.IncomeExpenseOut

fun availableFrom(stats: IncomeExpenseOut): Long? {
    val income = stats.totalIncome.toDoubleOrNull() ?: 0.0
    val expense = stats.totalExpense.toDoubleOrNull() ?: 0.0
    return if (income == 0.0 && expense == 0.0) {
        null
    } else {
        (stats.netCashFlow.toDoubleOrNull() ?: (income - expense)).toLong()
    }
}
