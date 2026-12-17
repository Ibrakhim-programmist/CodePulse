package com.steppebyte.codepulse.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val CommentColor = Color(0xFF6B7280)
private val StringColor = Color(0xFF86EFAC)
private val AnnotationColor = Color(0xFFFCD34D)
private val KotlinKeywordColor = Color(0xFFC084FC)
private val SqlKeywordColor = Color(0xFF93C5FD)
private val CommandColor = Color(0xFF67E8F9)
private val NumberColor = Color(0xFFFB923C)
private val TypeColor = Color(0xFF67E8F9)
private val DefaultCodeColor = Color(0xFFF4F4F5)
private val LineNumberColor = Color(0xFF64748B)

private val kotlinRegex = Regex(
    """(//[^\n]*|/\*[\s\S]*?\*/)|("(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*')|(@[A-Za-z_]\w*)|(\b(?:fun|val|var|if|else|when|for|while|do|return|class|data|object|interface|suspend|try|catch|finally|throw|null|true|false|in|is|as|by|override|private|public|internal|protected|const|import|package|this|super|lateinit|sealed|enum)\b)|(\b\d+(?:\.\d+)?[fFLl]?\b)|(\b[A-Z][A-Za-z0-9_]*\b)"""
)

private val sqlRegex = Regex(
    """(--[^\n]*|/\*[\s\S]*?\*/)|('(?:''|[^'])*')|(\b(?:SELECT|FROM|WHERE|JOIN|INNER|LEFT|RIGHT|FULL|OUTER|ON|INSERT|INTO|VALUES|UPDATE|SET|DELETE|CREATE|TABLE|INDEX|ALTER|DROP|PRIMARY|KEY|FOREIGN|REFERENCES|UNIQUE|NOT|NULL|AND|OR|IN|AS|GROUP|BY|ORDER|HAVING|LIMIT|OFFSET|DISTINCT|EXPLAIN|ANALYZE|RETURNING|CONFLICT|DO|NOTHING|ASC|DESC|TRUE|FALSE|UUID|TEXT|INT|INTEGER|JSONB|TIMESTAMPTZ|BOOLEAN)\b)|(\b\d+(?:\.\d+)?\b)|(\b[A-Za-z_]\w*(?=\())""",
    RegexOption.IGNORE_CASE
)

private val shellRegex = Regex(
    """(#[^\n]*)|("(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*')|(\b(?:chmod|chown|sudo|grep|awk|sed|curl|ssh|ping|netstat|ss|iptables|nmap|systemctl|cat|ls|cd|rm|mkdir|cp|mv|ps|kill|git|docker|find|echo|GET|POST|PUT|DELETE|PATCH|HTTP|Bearer|Content-Type|Authorization|Location|Set-Cookie|Cookie|Host|Accept|User-Agent|Cache-Control|WWW-Authenticate)\b)|((?<=\s|^)-{1,2}[A-Za-z0-9-]+)|(\b\d+(?:\.\d+)?\b)"""
)

enum class CodeLanguage(val label: String) {
    KOTLIN("Kotlin"),
    SQL("SQL"),
    SHELL("Bash / HTTP"),
    PLAIN("Code")
}

fun parseLanguageHint(hint: String?): CodeLanguage? {
    return when (hint?.trim()?.lowercase()) {
        "kotlin", "kt" -> CodeLanguage.KOTLIN
        "sql", "postgres", "postgresql" -> CodeLanguage.SQL
        "bash", "sh", "shell", "http", "cli" -> CodeLanguage.SHELL
        "text", "plain" -> CodeLanguage.PLAIN
        else -> null
    }
}

fun detectCodeLanguage(code: String): CodeLanguage {
    if (Regex("""\b(fun|val|var|suspend|override|companion|when|println|launch|CoroutineScope|Dispatchers)\b|data\s+class|\?:|\?\.""").containsMatchIn(code)) {
        return CodeLanguage.KOTLIN
    }
    if (Regex("""\b(SELECT|INSERT\s+INTO|UPDATE\s+\w+\s+SET|DELETE\s+FROM|CREATE\s+TABLE|CREATE\s+INDEX|LEFT\s+JOIN|INNER\s+JOIN|GROUP\s+BY|ORDER\s+BY|WHERE)\b""", RegexOption.IGNORE_CASE).containsMatchIn(code)) {
        return CodeLanguage.SQL
    }
    if (Regex("""(^|\s)(chmod|chown|sudo|grep|curl|ssh|ping|iptables|nmap|cat|ls|git|GET\s+/|POST\s+/|PUT\s+/|DELETE\s+/|HTTP/1\.|HTTP/2)""").containsMatchIn(code)) {
        return CodeLanguage.SHELL
    }
    return CodeLanguage.PLAIN
}

fun highlightCode(code: String, language: CodeLanguage): AnnotatedString = buildAnnotatedString {
    append(code)
    val regex = when (language) {
        CodeLanguage.KOTLIN -> kotlinRegex
        CodeLanguage.SQL -> sqlRegex
        CodeLanguage.SHELL -> shellRegex
        CodeLanguage.PLAIN -> return@buildAnnotatedString
    }

    regex.findAll(code).forEach { match ->
        val style = when (language) {
            CodeLanguage.KOTLIN -> when {
                match.groups[1] != null -> SpanStyle(color = CommentColor, fontStyle = FontStyle.Italic)
                match.groups[2] != null -> SpanStyle(color = StringColor)
                match.groups[3] != null -> SpanStyle(color = AnnotationColor, fontWeight = FontWeight.Medium)
                match.groups[4] != null -> SpanStyle(color = KotlinKeywordColor, fontWeight = FontWeight.SemiBold)
                match.groups[5] != null -> SpanStyle(color = NumberColor)
                match.groups[6] != null -> SpanStyle(color = TypeColor)
                else -> null
            }

            CodeLanguage.SQL -> when {
                match.groups[1] != null -> SpanStyle(color = CommentColor, fontStyle = FontStyle.Italic)
                match.groups[2] != null -> SpanStyle(color = StringColor)
                match.groups[3] != null -> SpanStyle(color = SqlKeywordColor, fontWeight = FontWeight.SemiBold)
                match.groups[4] != null -> SpanStyle(color = NumberColor)
                match.groups[5] != null -> SpanStyle(color = AnnotationColor)
                else -> null
            }

            CodeLanguage.SHELL -> when {
                match.groups[1] != null -> SpanStyle(color = CommentColor, fontStyle = FontStyle.Italic)
                match.groups[2] != null -> SpanStyle(color = StringColor)
                match.groups[3] != null -> SpanStyle(color = CommandColor, fontWeight = FontWeight.SemiBold)
                match.groups[4] != null -> SpanStyle(color = AnnotationColor)
                match.groups[5] != null -> SpanStyle(color = NumberColor)
                else -> null
            }

            CodeLanguage.PLAIN -> null
        }

        if (style != null) {
            addStyle(style, match.range.first, match.range.last + 1)
        }
    }
}

private fun splitAnnotatedStringByNewline(source: AnnotatedString): List<AnnotatedString> {
    val result = mutableListOf<AnnotatedString>()
    val text = source.text
    var start = 0
    while (start <= text.length) {
        val end = text.indexOf('\n', start).let { if (it == -1) text.length else it }
        result.add(source.subSequence(start, end))
        if (end == text.length) break
        start = end + 1
    }
    return result
}

@Composable
fun CodeSnippetCard(
    code: String,
    modifier: Modifier = Modifier,
    languageOverride: CodeLanguage? = null,
    defaultWrapLines: Boolean = true
) {
    var wrapLines by remember(code) { mutableStateOf(defaultWrapLines) }

    val normalizedCode = remember(code, languageOverride) {
        val normalized = code.replace("\r\n", "\n")
        val detected = languageOverride ?: detectCodeLanguage(normalized)
        val shouldUnescape = !normalized.contains('\n') &&
                normalized.contains("\\n") &&
                (detected == CodeLanguage.SHELL || detected == CodeLanguage.SQL || normalized.startsWith("HTTP/"))
        (if (shouldUnescape) normalized.replace("\\n", "\n").replace("\\t", "    ") else normalized).trimEnd()
    }

    val language = remember(normalizedCode, languageOverride) {
        languageOverride ?: detectCodeLanguage(normalizedCode)
    }
    val highlighted = remember(normalizedCode, language) {
        highlightCode(normalizedCode, language)
    }
    val lines = remember(highlighted) {
        splitAnnotatedStringByNewline(highlighted)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFF14161B),
        tonalElevation = 0.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0D0F13))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFEF4444)))
                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(0xFFF59E0B)))
                    Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(Color(0xFF10B981)))
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF232730),
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .clickable { wrapLines = !wrapLines }
                    ) {
                        Text(
                            text = if (wrapLines) "↵" else "↔",
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color(0xFF232730)
                    ) {
                        Text(
                            text = language.label,
                            color = Color(0xFFCBD5E1),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            HorizontalDivider(color = Color(0xFF232730))

            if (wrapLines) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    lines.forEachIndexed { idx, lineText ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = (idx + 1).toString(),
                                color = LineNumberColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                lineHeight = 19.sp,
                                textAlign = TextAlign.End,
                                modifier = Modifier
                                    .widthIn(min = 18.dp)
                                    .padding(end = 10.dp)
                            )
                            Text(
                                text = lineText,
                                color = DefaultCodeColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 12.sp,
                                lineHeight = 19.sp,
                                softWrap = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(start = 10.dp, end = 10.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        lines.forEachIndexed { idx, _ ->
                            Text(
                                text = (idx + 1).toString(),
                                color = LineNumberColor,
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.5.sp,
                                lineHeight = 19.sp
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                            .padding(end = 12.dp)
                    ) {
                        Text(
                            text = highlighted,
                            color = DefaultCodeColor,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                            lineHeight = 19.sp,
                            softWrap = false
                        )
                    }
                }
            }
        }
    }
}