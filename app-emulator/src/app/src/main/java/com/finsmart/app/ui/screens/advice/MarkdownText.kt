package com.finsmart.app.ui.screens.advice

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Минимальный Markdown-рендер без внешних зависимостей.
 * Поддерживает: **жирный**, *курсив*, `код`, списки (- / • / 1.) и заголовки (#).
 * Используется для полей LLM-отчётов (советы), которые приходят в Markdown.
 */

/** Разбирает одну строку на токены с стилями. */
internal data class MdToken(val text: String, val style: MdStyle)
internal enum class MdStyle { PLAIN, BOLD, ITALIC, CODE }

internal fun parseInline(line: String): List<MdToken> {
    val tokens = mutableListOf<MdToken>()
    var i = 0
    var plain = StringBuilder()
    fun flush() {
        if (plain.isNotEmpty()) {
            tokens.add(MdToken(plain.toString(), MdStyle.PLAIN))
            plain = StringBuilder()
        }
    }
    while (i < line.length) {
        when {
            line.startsWith("**", i) -> {
                val end = line.indexOf("**", i + 2)
                if (end > i + 2) {
                    flush()
                    tokens.add(MdToken(line.substring(i + 2, end), MdStyle.BOLD))
                    i = end + 2
                } else {
                    plain.append(line[i]); i++
                }
            }
            line[i] == '`' -> {
                val end = line.indexOf('`', i + 1)
                if (end > i + 1) {
                    flush()
                    tokens.add(MdToken(line.substring(i + 1, end), MdStyle.CODE))
                    i = end + 1
                } else {
                    plain.append(line[i]); i++
                }
            }
            line[i] == '*' -> {
                val end = line.indexOf('*', i + 1)
                if (end > i + 1) {
                    flush()
                    tokens.add(MdToken(line.substring(i + 1, end), MdStyle.ITALIC))
                    i = end + 1
                } else {
                    plain.append(line[i]); i++
                }
            }
            else -> { plain.append(line[i]); i++ }
        }
    }
    flush()
    return tokens
}

/** Убирает маркер списка/заголовка в начале строки. */
internal fun stripPrefix(line: String): Pair<String, MdLineKind> = when {
    line.startsWith("# ") -> line.removePrefix("# ") to MdLineKind.HEADING
    line.startsWith("## ") -> line.removePrefix("## ") to MdLineKind.HEADING
    line.startsWith("### ") -> line.removePrefix("### ") to MdLineKind.HEADING
    line.startsWith("- ") -> line.removePrefix("- ") to MdLineKind.BULLET
    line.startsWith("• ") -> line.removePrefix("• ") to MdLineKind.BULLET
    Regex("^\\d+\\. ").containsMatchIn(line) -> line.replaceFirst(Regex("^\\d+\\. "), "") to MdLineKind.BULLET
    else -> line to MdLineKind.PLAIN
}

internal enum class MdLineKind { PLAIN, HEADING, BULLET }

@Composable
fun MarkdownText(text: String, color: Color, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        text.lines().filter { it.isNotBlank() }.forEach { raw ->
            val (line, kind) = stripPrefix(raw.trim())
            if (kind == MdLineKind.BULLET) {
                Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                    Text("•", fontSize = 13.sp, color = color)
                    Spacer(Modifier.width(6.dp))
                    InlineText(line, color, bold = false)
                }
            } else {
                InlineText(
                    line, color,
                    bold = kind == MdLineKind.HEADING,
                    fontSize = if (kind == MdLineKind.HEADING) 14.sp else 13.sp,
                )
                Spacer(Modifier.height(2.dp))
            }
        }
    }
}

@Composable
private fun InlineText(line: String, color: Color, bold: Boolean = false, fontSize: androidx.compose.ui.unit.TextUnit = 13.sp) {
    val tokens = parseInline(line)
    val annotated = buildAnnotatedString {
        tokens.forEach { token ->
            when (token.style) {
                MdStyle.PLAIN -> withStyle(SpanStyle(color = color, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal, fontSize = fontSize)) {
                    append(token.text)
                }
                MdStyle.BOLD -> withStyle(SpanStyle(color = color, fontWeight = FontWeight.Bold, fontSize = fontSize)) {
                    append(token.text)
                }
                MdStyle.ITALIC -> withStyle(SpanStyle(color = color, fontStyle = FontStyle.Italic, fontSize = fontSize)) {
                    append(token.text)
                }
                MdStyle.CODE -> withStyle(SpanStyle(color = color, fontFamily = FontFamily.Monospace, fontSize = fontSize)) {
                    append(token.text)
                }
            }
        }
    }
    Text(annotated, fontSize = fontSize)
}
