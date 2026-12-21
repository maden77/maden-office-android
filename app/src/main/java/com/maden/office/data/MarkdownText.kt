package com.maden.office.data

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle

/** Render markdown ringan: # judul, ## subjudul, **tebal**, *miring*, __garis bawah__. */
object MarkdownText {

    fun render(text: String): AnnotatedString = buildAnnotatedString {
        val lines = text.lines()
        lines.forEachIndexed { index, raw ->
            val line = raw.trimEnd()
            val base = when {
                line.startsWith("## ") -> SpanStyle(fontWeight = FontWeight.SemiBold)
                line.startsWith("# ") -> SpanStyle(fontWeight = FontWeight.Bold)
                else -> SpanStyle()
            }
            val body = when {
                line.startsWith("## ") -> line.removePrefix("## ")
                line.startsWith("# ") -> line.removePrefix("# ")
                else -> line
            }
            appendInline(body, base)
            if (index < lines.lastIndex) append("\n")
        }
    }

    private fun AnnotatedString.Builder.appendInline(body: String, base: SpanStyle) {
        val regex = Regex("""(\*\*[^*]+\*\*|\*[^*\n]+\*|__[^_]+__)""")
        var last = 0
        regex.findAll(body).forEach { match ->
            withStyle(base) { append(body.substring(last, match.range.first)) }
            val token = match.value
            when {
                token.startsWith("**") -> withStyle(base.copy(fontWeight = FontWeight.Bold)) {
                    append(token.removeSurrounding("**"))
                }
                token.startsWith("__") -> withStyle(base.copy(textDecoration = TextDecoration.Underline)) {
                    append(token.removeSurrounding("__"))
                }
                else -> withStyle(base.copy(fontStyle = FontStyle.Italic)) {
                    append(token.removeSurrounding("*"))
                }
            }
            last = match.range.last + 1
        }
        withStyle(base) { append(body.substring(last)) }
    }

    fun toggleWrap(content: String, marker: String): String =
        if (content.startsWith(marker) && content.endsWith(marker))
            content.removePrefix(marker).removeSuffix(marker)
        else "$marker$content$marker"

    fun toggleHeading(content: String, prefix: String): String {
        val firstLineEnd = content.indexOf('\n').let { if (it == -1) content.length else it }
        val firstLine = content.substring(0, firstLineEnd)
        val rest = if (firstLineEnd < content.length) content.substring(firstLineEnd) else ""
        val changed = if (firstLine.startsWith(prefix)) firstLine.removePrefix(prefix) else "$prefix$firstLine"
        return changed + rest
    }
}
