package com.finsmart.app.data.local

import kotlinx.serialization.Serializable

@Serializable
data class ParsedStatement(

    val fileName: String,

    val sizeBytes: Long,

    val periodLabel: String,

    val transactionCount: Int,

    val netIncomeRub: Long,

    val goalName: String,

    val goalPercent: Int,

    val goalAmountRub: Long,
)

@Serializable
data class HistoryRecord(
    val fileName: String,
    val sizeBytes: Long,
    val periodLabel: String,
    val transactionCount: Int,
    val netIncomeRub: Long,

    val savedAtMillis: Long,

    val userKey: String = "",
) {
    companion object {

        fun fromParsed(parsed: ParsedStatement, savedAtMillis: Long, userKey: String): HistoryRecord =
            HistoryRecord(
                fileName = parsed.fileName,
                sizeBytes = parsed.sizeBytes,
                periodLabel = parsed.periodLabel,
                transactionCount = parsed.transactionCount,
                netIncomeRub = parsed.netIncomeRub,
                savedAtMillis = savedAtMillis,
                userKey = userKey,
            )
    }
}
