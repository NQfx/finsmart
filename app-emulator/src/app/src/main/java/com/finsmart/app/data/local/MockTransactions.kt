package com.finsmart.app.data.local

import java.time.LocalDate
import java.time.ZoneId
import java.util.UUID
import kotlin.random.Random

object MockTransactions {

    private val EXPENSE_CATEGORIES = listOf(
        "Продукты питания" to listOf("Пятёрочка", "ВкусВилл", "Магнит", "Перекрёсток"),
        "Транспорт и такси" to listOf("Яндекс.Такси", "Метро", "Лукойл АЗС", "СитиДрайв"),
        "ЖКХ и связь" to listOf("МТС связь", "ЖКУ Москва", "Интернет-провайдер"),
        "Кафе и доставка" to listOf("Кофейня на углу", "Яндекс.Еда", "Пиццерия", "Мак-Кафе"),
        "Прочее" to listOf("Ozon маркетплейс", "Аптека", "Кинотеатр", "Хозтовары"),
    )

    private val INCOME_CATEGORIES = listOf(
        "Заработная плата" to listOf("Заработная плата", "Аванс"),
        "Прочие поступления" to listOf("Возврат по кешбэку", "Перевод от знакомого", "Продажа на Авито"),
    )

    private const val INCOME_SHARE = 0.62

    fun generate(count: Int, netIncomeRub: Long): List<TransactionRecord> {
        val random = Random(seed = netIncomeRub.hashCode())
        val lastMonth = LocalDate.now().minusMonths(1)
        val zone = ZoneId.systemDefault()

        val incomeCount = (count * (1 - INCOME_SHARE)).toInt().coerceIn(2, 6)
        val expenseCount = count - incomeCount

        val expenses = (0 until expenseCount).map { index ->
            val (category, places) = EXPENSE_CATEGORIES[random.nextInt(EXPENSE_CATEGORIES.size)]
            val amount = -random.nextLong(from = 150, until = 3200)
            TransactionRecord(
                id = UUID.randomUUID().toString(),
                dateMillis = dayMillis(lastMonth, random, zone),
                description = places[random.nextInt(places.size)],
                category = category,
                amountRub = amount,
            )
        }

        val expensesTotal = expenses.sumOf { it.amountRub }
        val incomes = mutableListOf<TransactionRecord>()
        repeat(incomeCount) { index ->
            val last = index == incomeCount - 1
            val amount = if (last) {

                netIncomeRub - expensesTotal - incomes.sumOf { it.amountRub }
            } else {
                random.nextLong(from = 15_000, until = 45_000)
            }
            val (category, titles) = INCOME_CATEGORIES[index % INCOME_CATEGORIES.size]
            incomes += TransactionRecord(
                id = UUID.randomUUID().toString(),
                dateMillis = dayMillis(lastMonth, random, zone),
                description = titles[random.nextInt(titles.size)],
                category = category,
                amountRub = amount,
            )
        }

        return (incomes + expenses).sortedByDescending { it.dateMillis }
    }

    private fun dayMillis(month: LocalDate, random: Random, zone: ZoneId): Long {
        val day = month.withDayOfMonth(random.nextInt(1, month.lengthOfMonth() + 1))
        return day.atStartOfDay(zone).toInstant().toEpochMilli()
    }
}
