package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.NuviaCardBorder
import com.example.ui.theme.NuviaTextMuted
import com.example.ui.theme.NuviaTextPrimary
import com.example.ui.theme.NuviaTextSecondary
import com.example.ui.theme.NuviaVioletGlow

private sealed class MarkdownSegment {
    data class TextBlock(val lines: List<String>) : MarkdownSegment()
    data class CodeBlock(val language: String, val code: String) : MarkdownSegment()
}

@Composable
fun FormattedAiMessage(
    content: String,
    modifier: Modifier = Modifier,
    onCodeCopied: () -> Unit = {}
) {
    val context = LocalContext.current
    val segments = remember(content) { parseMarkdownSegments(content) }

    SelectionContainer(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            segments.forEach { segment ->
                when (segment) {
                    is MarkdownSegment.CodeBlock -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFF0A0B10),
                            border = BorderStroke(1.dp, NuviaCardBorder)
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFF141620))
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = segment.language.ifBlank { "code" }.lowercase(),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            color = NuviaTextSecondary,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp
                                        )
                                    )
                                    IconButton(
                                        onClick = {
                                            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                            clipboard.setPrimaryClip(ClipData.newPlainText("Code", segment.code))
                                            onCodeCopied()
                                        },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentCopy,
                                            contentDescription = "Copy code",
                                            tint = NuviaTextSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState())
                                        .padding(12.dp)
                                ) {
                                    Text(
                                        text = segment.code,
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            color = Color(0xFFE2E8F0),
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.5.sp,
                                            lineHeight = 19.sp
                                        )
                                    )
                                }
                            }
                        }
                    }

                    is MarkdownSegment.TextBlock -> {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            segment.lines.forEach { rawLine ->
                                val line = rawLine.trimEnd()
                                when {
                                    line.isBlank() -> {
                                        Spacer(modifier = Modifier.height(2.dp))
                                    }
                                    line.startsWith("### ") -> {
                                        Text(
                                            text = formatInlineMarkdown(line.removePrefix("### ")),
                                            style = MaterialTheme.typography.titleSmall.copy(
                                                color = NuviaTextPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 15.sp,
                                                lineHeight = 22.sp
                                            )
                                        )
                                    }
                                    line.startsWith("## ") -> {
                                        Text(
                                            text = formatInlineMarkdown(line.removePrefix("## ")),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                color = NuviaTextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 16.5.sp,
                                                lineHeight = 24.sp
                                            )
                                        )
                                    }
                                    line.startsWith("# ") -> {
                                        Text(
                                            text = formatInlineMarkdown(line.removePrefix("# ")),
                                            style = MaterialTheme.typography.titleLarge.copy(
                                                color = NuviaTextPrimary,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 18.sp,
                                                lineHeight = 26.sp
                                            )
                                        )
                                    }
                                    line.trimStart().startsWith("- ") || line.trimStart().startsWith("* ") || line.trimStart().startsWith("• ") -> {
                                        val indent = line.takeWhile { it == ' ' }.length
                                        val bulletContent = line.trimStart()
                                            .removePrefix("- ")
                                            .removePrefix("* ")
                                            .removePrefix("• ")
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = ((indent / 2).coerceAtMost(3) * 10 + 4).dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(
                                                text = "•",
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = NuviaVioletGlow,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.sp
                                                )
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = formatInlineMarkdown(bulletContent),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = NuviaTextPrimary,
                                                    fontSize = 14.5.sp,
                                                    lineHeight = 22.sp
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    Regex("^\\d+\\.\\s+.*").matches(line.trimStart()) -> {
                                        val trimmed = line.trimStart()
                                        val dotIdx = trimmed.indexOf('.')
                                        val num = trimmed.substring(0, dotIdx + 1)
                                        val body = trimmed.substring(dotIdx + 1).trimStart()
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 4.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Text(
                                                text = num,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = NuviaVioletGlow,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 14.sp
                                                )
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = formatInlineMarkdown(body),
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    color = NuviaTextPrimary,
                                                    fontSize = 14.5.sp,
                                                    lineHeight = 22.sp
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                    line.trim() == "---" || line.trim() == "***" -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 4.dp)
                                                .height(1.dp)
                                                .background(NuviaCardBorder)
                                        )
                                    }
                                    else -> {
                                        Text(
                                            text = formatInlineMarkdown(line),
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = NuviaTextPrimary,
                                                fontSize = 14.5.sp,
                                                lineHeight = 22.5.sp
                                            )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun parseMarkdownSegments(input: String): List<MarkdownSegment> {
    val lines = input.lines()
    val result = mutableListOf<MarkdownSegment>()
    val currentTextLines = mutableListOf<String>()
    val currentCodeLines = mutableListOf<String>()
    var inCodeBlock = false
    var codeLang = ""

    for (line in lines) {
        val trimmed = line.trimStart()
        if (trimmed.startsWith("```")) {
            if (!inCodeBlock) {
                if (currentTextLines.isNotEmpty()) {
                    result.add(MarkdownSegment.TextBlock(currentTextLines.toList()))
                    currentTextLines.clear()
                }
                inCodeBlock = true
                codeLang = trimmed.removePrefix("```").trim()
            } else {
                result.add(MarkdownSegment.CodeBlock(codeLang, currentCodeLines.joinToString("\n")))
                currentCodeLines.clear()
                codeLang = ""
                inCodeBlock = false
            }
        } else if (inCodeBlock) {
            currentCodeLines.add(line)
        } else {
            currentTextLines.add(line)
        }
    }

    if (inCodeBlock && currentCodeLines.isNotEmpty()) {
        result.add(MarkdownSegment.CodeBlock(codeLang, currentCodeLines.joinToString("\n")))
    } else if (currentTextLines.isNotEmpty()) {
        result.add(MarkdownSegment.TextBlock(currentTextLines.toList()))
    }

    return result
}

private fun formatInlineMarkdown(text: String): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end != -1) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color.White)) {
                            append(text.substring(i + 2, end))
                        }
                        i = end + 2
                    } else {
                        append(text[i])
                        i++
                    }
                }
                text[i] == '`' -> {
                    val end = text.indexOf('`', i + 1)
                    if (end != -1) {
                        withStyle(
                            SpanStyle(
                                fontFamily = FontFamily.Monospace,
                                background = Color(0xFF1F2230),
                                color = NuviaVioletGlow,
                                fontSize = 13.sp
                            )
                        ) {
                            append(" ${text.substring(i + 1, end)} ")
                        }
                        i = end + 1
                    } else {
                        append(text[i])
                        i++
                    }
                }
                text[i] == '*' && (i + 1 < text.length && text[i + 1] != ' ') -> {
                    val end = text.indexOf('*', i + 1)
                    if (end != -1) {
                        withStyle(SpanStyle(fontStyle = FontStyle.Italic, color = Color(0xFFE2E8F0))) {
                            append(text.substring(i + 1, end))
                        }
                        i = end + 1
                    } else {
                        append(text[i])
                        i++
                    }
                }
                else -> {
                    append(text[i])
                    i++
                }
            }
        }
    }
}
