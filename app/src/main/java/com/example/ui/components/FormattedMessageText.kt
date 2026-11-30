package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.BengaliFontFamily
import com.example.ui.theme.ContentCopy
import com.example.ui.theme.CoralAccent
import com.example.ui.theme.CosmicObsidian
import com.example.ui.theme.MintSoft
import com.example.ui.theme.TextPrimary

private sealed interface MessageSegment {
    data class Prose(val text: String) : MessageSegment
    data class CodeBlock(val language: String, val code: String) : MessageSegment
}

@Composable
fun FormattedMessageText(
    text: String,
    textColor: Color = Color.Unspecified,
    onCodeCopied: ((String) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val resolvedTextColor = textColor.takeOrElse { TextPrimary }
    val clipboard = LocalClipboardManager.current
    val normalized = remember(text) { sanitizeDisplayText(text) }
    val segments = remember(normalized) { parseMessageSegments(normalized) }

    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        segments.forEach { segment ->
            when (segment) {
                is MessageSegment.Prose -> {
                    val codeTextCol = MintSoft
                    val codeBgCol = CosmicObsidian.copy(alpha = 0.6f)
                    val styled = remember(segment.text, codeTextCol, codeBgCol) {
                        formatInlineMarkdown(segment.text, codeTextCol, codeBgCol)
                    }
                    Text(
                        text = styled,
                        color = resolvedTextColor,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            lineHeight = 23.sp,
                            letterSpacing = 0.sp
                        ),
                        softWrap = true
                    )
                }
                is MessageSegment.CodeBlock -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CosmicObsidian.copy(alpha = 0.92f),
                        border = BorderStroke(1.dp, MintSoft.copy(alpha = 0.40f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = segment.language.ifBlank { "code" }.uppercase(),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = CoralAccent
                                )
                                IconButton(
                                    onClick = {
                                        clipboard.setText(AnnotatedString(segment.code))
                                        onCodeCopied?.invoke("Code copied to clipboard")
                                    },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ContentCopy,
                                        contentDescription = "Copy code block",
                                        tint = MintSoft,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.size(4.dp))
                            Text(
                                text = segment.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    lineHeight = 19.sp
                                ),
                                color = TextPrimary,
                                modifier = Modifier.horizontalScroll(rememberScrollState())
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun sanitizeDisplayText(raw: String): String {
    if (raw.isEmpty()) return ""
    return raw
        .replace("\u0000", "")
        .replace("\r\n", "\n")
        .replace('\r', '\n')
}

private fun parseMessageSegments(raw: String): List<MessageSegment> {
    if (!raw.contains("```")) return listOf(MessageSegment.Prose(raw))
    val result = mutableListOf<MessageSegment>()
    val regex = Regex("```([a-zA-Z0-9_+-]*)\\n?([\\s\\S]*?)```")
    var cursor = 0
    regex.findAll(raw).forEach { match ->
        if (match.range.first > cursor) {
            val before = raw.substring(cursor, match.range.first).trim()
            if (before.isNotEmpty()) result.add(MessageSegment.Prose(before))
        }
        val lang = match.groupValues[1].trim()
        val code = match.groupValues[2].trimEnd()
        result.add(MessageSegment.CodeBlock(lang, code))
        cursor = match.range.last + 1
    }
    if (cursor < raw.length) {
        val tail = raw.substring(cursor).trim()
        if (tail.isNotEmpty()) result.add(MessageSegment.Prose(tail))
    }
    return result.ifEmpty { listOf(MessageSegment.Prose(raw)) }
}

private fun isBengaliChar(ch: Char): Boolean {
    return ch in '\u0980'..'\u09FF'
}

private fun AnnotatedString.Builder.appendScriptAware(
    chunk: String,
    baseStyle: SpanStyle? = null
) {
    if (chunk.isEmpty()) return
    var runStart = 0
    var currentBengali = isBengaliChar(chunk[0])
    var i = 1
    while (i < chunk.length) {
        val ch = chunk[i]
        // Keep zero-width joiners inside whichever script run they follow
        val isJoiner = ch == '\u200C' || ch == '\u200D'
        val nextBengali = if (isJoiner) currentBengali else isBengaliChar(ch)
        if (nextBengali != currentBengali) {
            emitStyledRun(chunk.substring(runStart, i), currentBengali, baseStyle)
            runStart = i
            currentBengali = nextBengali
        }
        i++
    }
    emitStyledRun(chunk.substring(runStart), currentBengali, baseStyle)
}

private fun AnnotatedString.Builder.emitStyledRun(
    text: String,
    isBengali: Boolean,
    baseStyle: SpanStyle?
) {
    if (text.isEmpty()) return
    val style = when {
        isBengali && baseStyle != null -> baseStyle.copy(fontFamily = BengaliFontFamily)
        isBengali -> SpanStyle(fontFamily = BengaliFontFamily)
        else -> baseStyle
    }
    if (style != null) {
        withStyle(style) { append(text) }
    } else {
        append(text)
    }
}

private fun formatInlineMarkdown(
    input: String,
    inlineCodeColor: Color,
    inlineCodeBg: Color
): AnnotatedString {
    return buildAnnotatedString {
        val plainBuffer = StringBuilder()
        fun flushPlain() {
            if (plainBuffer.isNotEmpty()) {
                appendScriptAware(plainBuffer.toString(), null)
                plainBuffer.setLength(0)
            }
        }

        var i = 0
        while (i < input.length) {
            if (i + 1 < input.length && input[i] == '*' && input[i + 1] == '*') {
                val end = input.indexOf("**", i + 2)
                if (end > i + 2) {
                    flushPlain()
                    appendScriptAware(
                        input.substring(i + 2, end),
                        SpanStyle(fontWeight = FontWeight.Bold)
                    )
                    i = end + 2
                    continue
                }
            }
            if (input[i] == '*' && (i + 1 >= input.length || input[i + 1] != ' ')) {
                val end = input.indexOf('*', i + 1)
                if (end > i + 1 && !input.substring(i + 1, end).contains('\n')) {
                    flushPlain()
                    appendScriptAware(
                        input.substring(i + 1, end),
                        SpanStyle(fontStyle = FontStyle.Italic)
                    )
                    i = end + 1
                    continue
                }
            }
            if (input[i] == '`') {
                val end = input.indexOf('`', i + 1)
                if (end > i + 1) {
                    flushPlain()
                    withStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            color = inlineCodeColor,
                            background = inlineCodeBg
                        )
                    ) {
                        append(input.substring(i + 1, end))
                    }
                    i = end + 1
                    continue
                }
            }
            plainBuffer.append(input[i])
            i++
        }
        flushPlain()
    }
}
