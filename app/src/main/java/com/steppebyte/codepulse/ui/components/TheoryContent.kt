package com.steppebyte.codepulse.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private enum class CalloutTone { INFO, TIP, WARNING }

private sealed interface TheoryBlock {
    data class Heading(val level: Int, val text: String) : TheoryBlock
    data class Paragraph(val text: String) : TheoryBlock
    data class BulletItem(val text: String) : TheoryBlock
    data class NumberedItem(val number: String, val text: String) : TheoryBlock
    data class CodeBlock(val language: String?, val code: String) : TheoryBlock
    data class Callout(val tone: CalloutTone, val title: String?, val body: String) : TheoryBlock
    data class TableBlock(val headers: List<String>, val rows: List<List<String>>) : TheoryBlock
}

private fun parseTheoryBlocks(raw: String): List<TheoryBlock> {
    val lines = raw.replace("\r\n", "\n").replace("\\n", "\n").lines()
    val blocks = mutableListOf<TheoryBlock>()
    var i = 0

    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()

        if (trimmed.isEmpty()) {
            i++
            continue
        }

        // Fenced code block
        if (trimmed.startsWith("```")) {
            val lang = trimmed.removePrefix("```").trim().ifEmpty { null }
            val codeLines = mutableListOf<String>()
            i++
            while (i < lines.size && !lines[i].trim().startsWith("```")) {
                codeLines.add(lines[i])
                i++
            }
            if (i < lines.size) i++
            blocks.add(TheoryBlock.CodeBlock(lang, codeLines.joinToString("\n")))
            continue
        }

        // Heading
        if (trimmed.startsWith("#")) {
            val hashes = trimmed.takeWhile { it == '#' }.length
            if (hashes in 1..3 && trimmed.getOrNull(hashes) == ' ') {
                blocks.add(TheoryBlock.Heading(hashes, trimmed.drop(hashes + 1).trim()))
                i++
                continue
            }
        }

        // Callout / blockquote
        if (trimmed.startsWith(">")) {
            val quoteLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith(">")) {
                quoteLines.add(lines[i].trim().removePrefix(">").trim())
                i++
            }
            val first = quoteLines.firstOrNull().orEmpty()
            val (tone, title, bodyLines) = when {
                first.startsWith("[!TIP]", ignoreCase = true) ->
                    Triple(CalloutTone.TIP, "Совет", quoteLines.drop(1))
                first.startsWith("[!WARNING]", ignoreCase = true) ->
                    Triple(CalloutTone.WARNING, "Важно не перепутать", quoteLines.drop(1))
                first.startsWith("[!NOTE]", ignoreCase = true) || first.startsWith("[!INFO]", ignoreCase = true) ->
                    Triple(CalloutTone.INFO, "На заметку", quoteLines.drop(1))
                else ->
                    Triple(CalloutTone.INFO, null, quoteLines)
            }
            val body = bodyLines.joinToString("\n").trim()
            if (body.isNotEmpty()) {
                blocks.add(TheoryBlock.Callout(tone, title, body))
            }
            continue
        }

        // Simple Markdown table
        if (trimmed.startsWith("|") && trimmed.endsWith("|") && trimmed.count { it == '|' } >= 3) {
            val tableLines = mutableListOf<String>()
            while (i < lines.size && lines[i].trim().startsWith("|") && lines[i].trim().endsWith("|")) {
                tableLines.add(lines[i].trim())
                i++
            }
            val parsedRows = tableLines
                .filterNot { row -> Regex("""^\|[\s:\-|]+\|$""").matches(row) }
                .map { row ->
                    row.trim('|').split('|').map { it.trim() }
                }
            if (parsedRows.size >= 2) {
                blocks.add(TheoryBlock.TableBlock(parsedRows.first(), parsedRows.drop(1)))
            } else {
                blocks.add(TheoryBlock.Paragraph(tableLines.joinToString("\n")))
            }
            continue
        }

        // Bullet list item
        if (trimmed.startsWith("- ") || trimmed.startsWith("* ") || trimmed.startsWith("• ")) {
            blocks.add(TheoryBlock.BulletItem(trimmed.drop(2).trim()))
            i++
            continue
        }

        // Numbered list item
        val numMatch = Regex("""^(\d+)\.\s+(.*)$""").find(trimmed)
        if (numMatch != null) {
            blocks.add(TheoryBlock.NumberedItem(numMatch.groupValues[1], numMatch.groupValues[2].trim()))
            i++
            continue
        }

        // Paragraph (group consecutive plain lines)
        val paraLines = mutableListOf<String>()
        while (i < lines.size) {
            val curr = lines[i].trim()
            if (curr.isEmpty() ||
                curr.startsWith("```") ||
                curr.startsWith("#") ||
                curr.startsWith(">") ||
                curr.startsWith("- ") ||
                curr.startsWith("* ") ||
                curr.startsWith("• ") ||
                (curr.startsWith("|") && curr.endsWith("|")) ||
                Regex("""^\d+\.\s+""").containsMatchIn(curr)
            ) {
                break
            }
            paraLines.add(curr)
            i++
        }
        blocks.add(TheoryBlock.Paragraph(paraLines.joinToString(" ")))
    }

    return blocks
}

private fun parseInlineMarkdown(
    text: String,
    inlineCodeBg: Color,
    inlineCodeColor: Color
): AnnotatedString = buildAnnotatedString {
    var i = 0
    while (i < text.length) {
        when {
            text.startsWith("**", i) -> {
                val end = text.indexOf("**", i + 2)
                if (end != -1) {
                    pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                    append(text.substring(i + 2, end))
                    pop()
                    i = end + 2
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '`' -> {
                val end = text.indexOf('`', i + 1)
                if (end != -1) {
                    pushStyle(
                        SpanStyle(
                            fontFamily = FontFamily.Monospace,
                            background = inlineCodeBg,
                            color = inlineCodeColor,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.5.sp
                        )
                    )
                    append(" ${text.substring(i + 1, end)} ")
                    pop()
                    i = end + 1
                } else {
                    append(text[i])
                    i++
                }
            }
            text[i] == '*' && !text.startsWith("**", i) -> {
                val end = text.indexOf('*', i + 1)
                if (end != -1) {
                    pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                    append(text.substring(i + 1, end))
                    pop()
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

@Composable
fun TheoryContent(
    markdown: String,
    modifier: Modifier = Modifier
) {
    val blocks = remember(markdown) { parseTheoryBlocks(markdown) }
    val inlineCodeBg = MaterialTheme.colorScheme.surfaceVariant
    val inlineCodeColor = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        blocks.forEach { block ->
            when (block) {
                is TheoryBlock.Heading -> {
                    Spacer(modifier = Modifier.height(if (block.level == 1) 4.dp else 2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(if (block.level == 1) 22.dp else 18.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = parseInlineMarkdown(block.text, inlineCodeBg, inlineCodeColor),
                            style = when (block.level) {
                                1 -> MaterialTheme.typography.titleLarge
                                2 -> MaterialTheme.typography.titleMedium
                                else -> MaterialTheme.typography.titleSmall
                            },
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                }

                is TheoryBlock.Paragraph -> {
                    Text(
                        text = parseInlineMarkdown(block.text, inlineCodeBg, inlineCodeColor),
                        style = MaterialTheme.typography.bodyMedium,
                        lineHeight = 23.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }

                is TheoryBlock.BulletItem -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 8.dp, end = 10.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary)
                        )
                        Text(
                            text = parseInlineMarkdown(block.text, inlineCodeBg, inlineCodeColor),
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is TheoryBlock.NumberedItem -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                            modifier = Modifier.padding(end = 10.dp, top = 1.dp)
                        ) {
                            Text(
                                text = block.number,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = parseInlineMarkdown(block.text, inlineCodeBg, inlineCodeColor),
                            style = MaterialTheme.typography.bodyMedium,
                            lineHeight = 22.sp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                is TheoryBlock.CodeBlock -> {
                    CodeSnippetCard(
                        code = block.code,
                        languageOverride = parseLanguageHint(block.language)
                    )
                }

                is TheoryBlock.Callout -> {
                    val (accent, icon) = when (block.tone) {
                        CalloutTone.TIP -> Color(0xFF16A34A) to Icons.Default.Lightbulb
                        CalloutTone.WARNING -> Color(0xFFD97706) to Icons.Default.Warning
                        CalloutTone.INFO -> Color(0xFF2563EB) to Icons.Default.Info
                    }
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.32f)),
                        colors = CardDefaults.cardColors(containerColor = accent.copy(alpha = 0.08f))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier
                                    .padding(top = 2.dp, end = 10.dp)
                                    .size(20.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                if (!block.title.isNullOrBlank()) {
                                    Text(
                                        text = block.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = accent
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                }
                                Text(
                                    text = parseInlineMarkdown(block.body, inlineCodeBg, inlineCodeColor),
                                    style = MaterialTheme.typography.bodyMedium,
                                    lineHeight = 21.sp,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                is TheoryBlock.TableBlock -> {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                                    .padding(horizontal = 12.dp, vertical = 9.dp)
                            ) {
                                block.headers.forEachIndexed { idx, header ->
                                    Text(
                                        text = header,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(if (idx == 0) 0.34f else 0.66f)
                                    )
                                }
                            }
                            block.rows.forEachIndexed { rowIdx, row ->
                                if (rowIdx > 0) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.Top
                                ) {
                                    row.forEachIndexed { idx, cell ->
                                        Text(
                                            text = parseInlineMarkdown(cell, inlineCodeBg, inlineCodeColor),
                                            style = MaterialTheme.typography.bodySmall,
                                            lineHeight = 19.sp,
                                            fontWeight = if (idx == 0) FontWeight.SemiBold else FontWeight.Normal,
                                            modifier = Modifier
                                                .weight(if (idx == 0) 0.34f else 0.66f)
                                                .padding(end = if (idx == 0) 8.dp else 0.dp)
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