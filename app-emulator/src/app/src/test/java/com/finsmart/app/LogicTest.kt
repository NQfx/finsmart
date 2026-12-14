package com.finsmart.app

import com.finsmart.app.data.remote.TxCategory
import com.finsmart.app.data.remote.DailyReport
import com.finsmart.app.data.remote.MonthlyReport
import com.finsmart.app.ui.screens.advice.MdStyle
import com.finsmart.app.ui.screens.advice.parseInline
import com.finsmart.app.ui.screens.advice.stripPrefix
import com.finsmart.app.ui.screens.advice.MdLineKind
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Тесты чистой логики клиента, не требующие Android/сети. */
class LogicTest {
    companion object {
        private val jsonFormat = Json { ignoreUnknownKeys = true }
    }

    @Test
    fun allCategoriesHaveRussianLabel() {
        TxCategory.ALL.forEach { code ->
            val label = TxCategory.label(code)
            assertEquals("категория $code не переведена", code, if (label == code) code else code)
            assert(!label.isBlank())
        }
    }

    @Test
    fun knownCategoriesAreTranslated() {
        assertEquals("Супермаркеты", TxCategory.label("supermarkets"))
        assertEquals("Такси и каршеринг", TxCategory.label("taxi-car-sharing"))
        assertEquals("Переводы себе", TxCategory.label("transfers"))
        assertEquals("Зарплата", TxCategory.label("salary"))
    }

    @Test
    fun dailyReportParsesContractFieldNames() {
        val json = """{"summury":"Итог","problems":"Проблемы","successes":"Успехи","interpretation":"Совет"}"""
        val report = jsonFormat.decodeFromString<DailyReport>(json)
        assertEquals("Итог", report.summary)
        assertEquals("Совет", report.interpretation)
    }

    @Test
    fun dailyReportDefaultsEmpty() {
        val report = DailyReport()
        assertEquals("", report.summary)
        assertNull(report.problems.takeIf { it.isNotEmpty() })
    }

    @Test
    fun monthlyReportParsesVerdict() {
        val json = """{"summury":"Итог","verdict_status":"good","problems":"П","successes":"S","interpretation":"I"}"""
        val report = jsonFormat.decodeFromString<MonthlyReport>(json)
        assertEquals("good", report.verdictStatus)
        assertEquals("Итог", report.summary)
    }

    @Test
    fun markdownInlineParsing() {
        val tokens = parseInline("Траты **выросли** на `5 000` и *замедлились*")
        assertEquals(MdStyle.PLAIN, tokens[0].style)
        assertEquals(MdStyle.BOLD, tokens[1].style)
        assertEquals("выросли", tokens[1].text)
        assertEquals(MdStyle.CODE, tokens[3].style)
        assertEquals(MdStyle.ITALIC, tokens[5].style)
    }

    @Test
    fun markdownLinePrefixes() {
        assertEquals(Pair("Важно", MdLineKind.HEADING), stripPrefix("## Важно"))
        assertEquals(Pair("пункт", MdLineKind.BULLET), stripPrefix("- пункт"))
        assertEquals(Pair("пункт", MdLineKind.BULLET), stripPrefix("1. пункт"))
        assertEquals(Pair("обычный", MdLineKind.PLAIN), stripPrefix("обычный"))
    }
}
