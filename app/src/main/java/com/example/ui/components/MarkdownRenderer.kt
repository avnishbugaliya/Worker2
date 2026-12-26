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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.ChronoMint
import com.example.ui.theme.DisplayFontFamily
import com.example.ui.theme.ElectricIndigo
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.OutlineStrong
import com.example.ui.theme.OutlineSubtle
import com.example.ui.theme.SlateTextMuted
import com.example.ui.theme.SlateTextPrimary
import com.example.ui.theme.SlateTextSecondary
import com.example.ui.theme.SurfaceBase
import com.example.ui.theme.SurfaceElevated

private sealed interface MdBlock {
    data class Heading(val level: Int, val text: String) : MdBlock
    data class Paragraph(val text: String) : MdBlock
    data class BulletItem(val text: String, val indent: Int) : MdBlock
    data class NumberedItem(val index: String, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class CodeBlock(val language: String, val code: String) : MdBlock
    data object Divider : MdBlock
}

@Composable
fun MarkdownViewer(
    markdown: String,
    modifier: Modifier = Modifier,
    onCodeCopied: () -> Unit = {},
) {
    val blocks = remember(markdown) { parseMarkdown(markdown) }
    val context = LocalContext.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        blocks.forEach { block ->
            when (block) {
                is MdBlock.Heading -> {
                    val (size, weight, color) = when (block.level) {
                        1 -> Triple(22.sp, FontWeight.Bold, SlateTextPrimary)
                        2 -> Triple(18.sp, FontWeight.SemiBold, ChronoMint)
                        3 -> Triple(16.sp, FontWeight.SemiBold, SlateTextPrimary)
                        else -> Triple(14.sp, FontWeight.SemiBold, ElectricIndigo)
                    }
                    Text(
                        text = renderInline(block.text),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = DisplayFontFamily,
                            fontSize = size,
                            fontWeight = weight,
                            lineHeight = size * 1.3f,
                        ),
                        color = color,
                        modifier = Modifier.padding(top = if (block.level <= 2) 6.dp else 2.dp),
                    )
                }

                is MdBlock.Paragraph -> {
                    Text(
                        text = renderInline(block.text),
                        style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 23.sp),
                        color = SlateTextPrimary,
                    )
                }

                is MdBlock.BulletItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = (block.indent * 12 + 4).dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                            color = ChronoMint,
                        )
                        Text(
                            text = renderInline(block.text),
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
                            color = SlateTextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MdBlock.NumberedItem -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "${block.index}.",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                            color = ElectricIndigo,
                        )
                        Text(
                            text = renderInline(block.text),
                            style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 22.sp),
                            color = SlateTextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MdBlock.Quote -> {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(SurfaceBase, RoundedCornerShape(10.dp))
                            .padding(vertical = 8.dp, horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(22.dp)
                                .background(ChronoMint, RoundedCornerShape(2.dp))
                        )
                        Text(
                            text = renderInline(block.text),
                            style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                            color = SlateTextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                is MdBlock.CodeBlock -> {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceElevated,
                        border = BorderStroke(1.dp, OutlineStrong),
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(SurfaceBase)
                                    .padding(start = 12.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = block.language.ifBlank { "code" }.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SlateTextMuted,
                                )
                                IconButton(
                                    onClick = {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                        cm?.setPrimaryClip(ClipData.newPlainText("code", block.code))
                                        onCodeCopied()
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.ContentCopy,
                                        contentDescription = "Copy code block",
                                        tint = ChronoMint,
                                        modifier = Modifier.size(16.dp),
                                    )
                                }
                            }
                            Text(
                                text = block.code,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontFamily = MonoFontFamily,
                                    lineHeight = 18.sp,
                                ),
                                color = SlateTextPrimary,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(12.dp),
                            )
                        }
                    }
                }

                MdBlock.Divider -> {
                    HorizontalDivider(
                        color = OutlineSubtle,
                        thickness = 1.dp,
                        modifier = Modifier.padding(vertical = 4.dp),
                    )
                }
            }
        }
    }
}

private fun parseMarkdown(source: String): List<MdBlock> {
    val lines = source.replace("\r\n", "\n").split("\n")
    val result = mutableListOf<MdBlock>()
    var i = 0
    val paragraphBuffer = mutableListOf<String>()

    fun flushParagraph() {
        if (paragraphBuffer.isNotEmpty()) {
            result.add(MdBlock.Paragraph(paragraphBuffer.joinToString(" ")))
            paragraphBuffer.clear()
        }
    }

    while (i < lines.size) {
        val raw = lines[i]
        val trimmed = raw.trim()

        if (trimmed.startsWith("```")) {
            flushParagraph()
            val lang = trimmed.removePrefix("```").trim()
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            result.add(MdBlock.CodeBlock(lang, codeLines.joinToString("\n")))
            i++
            continue
        }

        if (trimmed.isEmpty()) {
            flushParagraph()
            i++
            continue
        }

        if (trimmed == "---" || trimmed == "***" || trimmed == "___") {
            flushParagraph()
            result.add(MdBlock.Divider)
            i++
            continue
        }

        val headingMatch = Regex("^(#{1,4})\\s+(.*)$").find(trimmed)
        if (headingMatch != null) {
            flushParagraph()
            result.add(
                MdBlock.Heading(
                    level = headingMatch.groupValues[1].length,
                    text = headingMatch.groupValues[2].trim(),
                )
            )
            i++
            continue
        }

        if (trimmed.startsWith("> ")) {
            flushParagraph()
            result.add(MdBlock.Quote(trimmed.removePrefix("> ").trim()))
            i++
            continue
        }

        val bulletMatch = Regex("^(\\s*)[-*+]\\s+(.*)$").find(raw)
        if (bulletMatch != null) {
            flushParagraph()
            val indent = (bulletMatch.groupValues[1].length / 2).coerceIn(0, 3)
            result.add(MdBlock.BulletItem(bulletMatch.groupValues[2].trim(), indent))
            i++
            continue
        }

        val numberedMatch = Regex("^(\\d+)\\.\\s+(.*)$").find(trimmed)
        if (numberedMatch != null) {
            flushParagraph()
            result.add(MdBlock.NumberedItem(numberedMatch.groupValues[1], numberedMatch.groupValues[2].trim()))
            i++
            continue
        }

        paragraphBuffer.add(trimmed)
        i++
    }
    flushParagraph()
    return result
}

private fun renderInline(input: String): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < input.length) {
        // Inline code `...`
        if (input[i] == '`') {
            val end = input.indexOf('`', startIndex = i + 1)
            if (end > i) {
                val start = length
                append(input.substring(i + 1, end))
                addStyle(
                    SpanStyle(
                        fontFamily = MonoFontFamily,
                        color = ChronoMint,
                        background = SurfaceElevated,
                        fontSize = 13.sp,
                    ),
                    start,
                    length,
                )
                i = end + 1
                continue
            }
        }
        // Bold **...**
        if (i + 1 < input.length && input[i] == '*' && input[i + 1] == '*') {
            val end = input.indexOf("**", startIndex = i + 2)
            if (end > i) {
                val start = length
                append(input.substring(i + 2, end))
                addStyle(SpanStyle(fontWeight = FontWeight.Bold, color = SlateTextPrimary), start, length)
                i = end + 2
                continue
            }
        }
        // Italic *...*
        if (input[i] == '*' && (i + 1 < input.length && input[i + 1] != ' ')) {
            val end = input.indexOf('*', startIndex = i + 1)
            if (end > i) {
                val start = length
                append(input.substring(i + 1, end))
                addStyle(SpanStyle(fontStyle = FontStyle.Italic), start, length)
                i = end + 1
                continue
            }
        }
        append(input[i])
        i++
    }
}
