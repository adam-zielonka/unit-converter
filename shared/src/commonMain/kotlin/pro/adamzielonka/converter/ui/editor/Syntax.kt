package pro.adamzielonka.converter.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import pro.adamzielonka.converter.core.model.TextFormat

/** What a piece of JSON or YAML is, as far as its color is concerned. */
enum class Syntax { Key, Text, Number, Keyword, Comment, Punctuation }

/** The characters from [start] up to, not including, [end]. */
data class Token(val start: Int, val end: Int, val kind: Syntax)

/**
 * Colors of the [Syntax] kinds. They are fixed instead of taken from the palette of the app,
 * so that a key and a text differ with every palette, the grey one included.
 */
data class SyntaxColors(
    val key: Color,
    val text: Color,
    val number: Color,
    val keyword: Color,
    val comment: Color,
    val punctuation: Color,
) {
    fun of(kind: Syntax): Color = when (kind) {
        Syntax.Key -> key
        Syntax.Text -> text
        Syntax.Number -> number
        Syntax.Keyword -> keyword
        Syntax.Comment -> comment
        Syntax.Punctuation -> punctuation
    }

    companion object {
        val Light = SyntaxColors(
            key = Color(0xFF0B4FB3),
            text = Color(0xFF0F6B2B),
            number = Color(0xFF8F3F00),
            keyword = Color(0xFF7A2FC2),
            comment = Color(0xFF5B6166),
            punctuation = Color(0xFF4A4F55),
        )
        val Dark = SyntaxColors(
            key = Color(0xFF8CC4FF),
            text = Color(0xFF8FE3A0),
            number = Color(0xFFFFB070),
            keyword = Color(0xFFD9B3FF),
            comment = Color(0xFFA3AAB2),
            punctuation = Color(0xFFC3C8CE),
        )
    }
}

/** Colors text while it is typed. It never changes the text, and text it cannot make sense of is left plain. */
data class SyntaxHighlight(val format: TextFormat, val colors: SyntaxColors) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val colored = AnnotatedString.Builder(text.text)
        for (token in tokens(text.text, format)) {
            val style = if (token.kind == Syntax.Comment) FontStyle.Italic else null
            colored.addStyle(SpanStyle(color = colors.of(token.kind), fontStyle = style), token.start, token.end)
        }
        return TransformedText(colored.toAnnotatedString(), OffsetMapping.Identity)
    }
}

/** The tokens of [text] in the order they appear. They do not overlap; whitespace belongs to none. */
fun tokens(text: String, format: TextFormat): List<Token> = when (format) {
    TextFormat.Json -> JsonScanner(text).scan()
    TextFormat.Yaml -> YamlScanner(text).scan()
}

private fun Char.isSpace() = this == ' ' || this == '\t' || this == '\r'

private class JsonScanner(private val text: String) {
    private val tokens = mutableListOf<Token>()

    fun scan(): List<Token> {
        var index = 0
        while (index < text.length) {
            val char = text[index]
            index = when {
                char == '"' -> string(index)
                text.startsWith("//", index) -> add(index, lineEnd(index), Syntax.Comment)
                text.startsWith("/*", index) -> {
                    val close = text.indexOf("*/", index + 2)
                    add(index, if (close < 0) text.length else close + 2, Syntax.Comment)
                }
                char == '-' || char in '0'..'9' -> {
                    var end = index + 1
                    while (end < text.length && (text[end].isLetterOrDigit() || text[end] in ".+-")) end++
                    add(index, end, Syntax.Number)
                }
                char.isLetter() -> {
                    var end = index + 1
                    while (end < text.length && text[end].isLetterOrDigit()) end++
                    if (text.substring(index, end) in KEYWORDS) add(index, end, Syntax.Keyword) else end
                }
                char in "{}[],:" -> add(index, index + 1, Syntax.Punctuation)
                else -> index + 1
            }
        }
        return tokens
    }

    /** A string is a key when a colon follows it. One that is not closed ends with its line. */
    private fun string(start: Int): Int {
        var end = start + 1
        while (end < text.length && text[end] != '"' && text[end] !in LINE_BREAKS) {
            if (text[end] == '\\' && end + 1 < text.length && text[end + 1] !in LINE_BREAKS) end++
            end++
        }
        if (end < text.length && text[end] == '"') end++
        var next = end
        while (next < text.length && text[next].isWhitespace()) next++
        return add(start, end, if (next < text.length && text[next] == ':') Syntax.Key else Syntax.Text)
    }

    private fun lineEnd(from: Int): Int = text.indexOf('\n', from).let { if (it < 0) text.length else it }

    private fun add(start: Int, end: Int, kind: Syntax): Int {
        tokens += Token(start, end, kind)
        return end
    }

    private companion object {
        val KEYWORDS = setOf("true", "false", "null")
        const val LINE_BREAKS = "\r\n"
    }
}

/**
 * Reads YAML line by line, which is enough to color what people write in a converter:
 * mappings, lists, `[…]` and `{…}`, quoted and plain values, `|` and `>` blocks, comments.
 */
private class YamlScanner(private val text: String) {
    private val tokens = mutableListOf<Token>()

    /** How many `[` and `{` are open; they may stay open over several lines. */
    private var flowDepth = 0

    /** Indentation of the line a `|` or `>` block belongs to, while its lines are being read. */
    private var blockIndent: Int? = null

    fun scan(): List<Token> {
        var start = 0
        while (start <= text.length) {
            val newline = text.indexOf('\n', start).let { if (it < 0) text.length else it }
            line(start, newline)
            start = newline + 1
        }
        return tokens
    }

    private fun line(start: Int, lineEnd: Int) {
        var end = lineEnd
        while (end > start && text[end - 1].isSpace()) end--
        var index = skipSpaces(start, end)
        val indent = index - start

        blockIndent?.let { owner ->
            if (index == end) return
            if (indent > owner) {
                add(index, end, Syntax.Text)
                return
            }
            blockIndent = null
        }
        if (index == end) return

        if (flowDepth == 0) {
            if ((text.startsWith("---", index) || text.startsWith("...", index)) && (index + 3 == end || text[index + 3].isSpace())) {
                index = skipSpaces(add(index, index + 3, Syntax.Punctuation), end)
            }
            while (index < end && text[index] == '-' && (index + 1 == end || text[index + 1].isSpace())) {
                index = skipSpaces(add(index, index + 1, Syntax.Punctuation), end)
            }
            index = key(index, end)
        }
        values(index, end, start, indent)
    }

    /** Colors `key:` at [start] when there is one, and returns where the value begins. */
    private fun key(start: Int, end: Int): Int {
        if (start >= end) return start
        val first = text[start]
        if (first == '"' || first == '\'') {
            val close = quoted(start, end)
            val colon = skipSpaces(close, end)
            if (!isColon(colon, end)) return start
            add(start, close, Syntax.Key)
            return add(colon, colon + 1, Syntax.Punctuation)
        }
        if (first in "[{#&*!|>%@`") return start
        var index = start
        while (index < end) {
            if (isColon(index, end)) {
                var keyEnd = index
                while (keyEnd > start && text[keyEnd - 1].isSpace()) keyEnd--
                if (keyEnd > start) add(start, keyEnd, Syntax.Key)
                return add(index, index + 1, Syntax.Punctuation)
            }
            if (text[index] == '#' && text[index - 1].isSpace()) return start
            index++
        }
        return start
    }

    private fun values(from: Int, end: Int, lineStart: Int, indent: Int) {
        var index = skipSpaces(from, end)
        var first = true
        while (index < end) {
            val char = text[index]
            index = when {
                char == '#' && (index == lineStart || text[index - 1].isSpace()) -> add(index, end, Syntax.Comment)
                char == '"' || char == '\'' -> {
                    val close = quoted(index, end)
                    add(index, close, if (flowDepth > 0 && isColon(skipSpaces(close, end), end)) Syntax.Key else Syntax.Text)
                }
                char == '[' || char == '{' -> {
                    flowDepth++
                    add(index, index + 1, Syntax.Punctuation)
                }
                flowDepth > 0 && (char == ']' || char == '}') -> {
                    flowDepth--
                    add(index, index + 1, Syntax.Punctuation)
                }
                flowDepth > 0 && (char == ',' || char == ':' && isColon(index, end)) -> add(index, index + 1, Syntax.Punctuation)
                char == '&' || char == '*' || char == '!' -> {
                    var stop = index + 1
                    while (stop < end && !text[stop].isSpace() && !(flowDepth > 0 && text[stop] in FLOW)) stop++
                    add(index, stop, Syntax.Keyword)
                }
                flowDepth == 0 && first && (char == '|' || char == '>') && BLOCK_HEADER.matches(text.substring(index, end)) -> {
                    blockIndent = indent
                    var stop = index + 1
                    while (stop < end && !text[stop].isSpace()) stop++
                    add(index, stop, Syntax.Punctuation)
                }
                else -> plain(index, end)
            }
            first = false
            index = skipSpaces(index, end)
        }
    }

    /** A value without quotes. Inside `[…]` and `{…}` it ends at the next comma, bracket or `: `. */
    private fun plain(start: Int, end: Int): Int {
        var stop = start
        while (stop < end) {
            val char = text[stop]
            if (char == '#' && stop > start && text[stop - 1].isSpace()) break
            if (flowDepth > 0 && (char in FLOW || stop > start && isColon(stop, end))) break
            stop++
        }
        var tokenEnd = stop
        while (tokenEnd > start && text[tokenEnd - 1].isSpace()) tokenEnd--
        if (tokenEnd == start) return stop.coerceAtLeast(start + 1)
        val word = text.substring(start, tokenEnd)
        val kind = when {
            flowDepth > 0 && isColon(stop, end) -> Syntax.Key
            word in KEYWORDS -> Syntax.Keyword
            NUMBER.matches(word) -> Syntax.Number
            else -> Syntax.Text
        }
        add(start, tokenEnd, kind)
        return stop
    }

    /** The end of the quoted text that starts at [start]. One that is not closed ends with its line. */
    private fun quoted(start: Int, end: Int): Int {
        val quote = text[start]
        var index = start + 1
        while (index < end) {
            when {
                quote == '"' && text[index] == '\\' -> index++
                quote == '\'' && text.startsWith("''", index) -> index++
                text[index] == quote -> return index + 1
            }
            index++
        }
        return end
    }

    /** A colon ends a key only when a space, the end of the line or, in `{…}`, a bracket or comma follows. */
    private fun isColon(index: Int, end: Int): Boolean =
        index < end && text[index] == ':' && (index + 1 == end || text[index + 1].isSpace() || flowDepth > 0 && text[index + 1] in FLOW)

    private fun skipSpaces(from: Int, end: Int): Int {
        var index = from
        while (index < end && text[index].isSpace()) index++
        return index
    }

    private fun add(start: Int, end: Int, kind: Syntax): Int {
        tokens += Token(start, end, kind)
        return end
    }

    private companion object {
        const val FLOW = ",[]{}"
        val KEYWORDS = setOf("null", "Null", "NULL", "~", "true", "True", "TRUE", "false", "False", "FALSE")
        val NUMBER = Regex("""[-+]?(\.[0-9]+|[0-9]+(\.[0-9]*)?)([eE][-+]?[0-9]+)?|0x[0-9a-fA-F]+|0o[0-7]+|[-+]?\.(inf|Inf|INF)|\.(nan|NaN|NAN)""")
        val BLOCK_HEADER = Regex("""[|>][-+0-9]{0,2}\s*(#.*)?""")
    }
}
