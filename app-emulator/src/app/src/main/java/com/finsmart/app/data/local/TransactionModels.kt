package com.finsmart.app.data.local

import kotlinx.serialization.Serializable

@Serializable
data class TransactionRecord(
    val id: String,

    val dateMillis: Long,

    val description: String,

    val category: String,

    val amountRub: Long,
)

@Serializable
data class TransactionsData(

    val fileName: String? = null,
    val transactions: List<TransactionRecord> = emptyList(),
)
