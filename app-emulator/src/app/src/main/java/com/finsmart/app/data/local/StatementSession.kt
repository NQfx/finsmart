package com.finsmart.app.data.local

class StatementSession {

    var pending: ParsedStatement? = null

    fun consume(): ParsedStatement? {
        val value = pending
        pending = null
        return value
    }
}
