package pro.adamzielonka.converter

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.AnnotatedString
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import pro.adamzielonka.converter.core.catalog.Catalog
import pro.adamzielonka.converter.core.library.Palette
import pro.adamzielonka.converter.core.model.ConverterJson
import pro.adamzielonka.converter.core.model.ConverterText
import pro.adamzielonka.converter.core.model.TextFormat
import pro.adamzielonka.converter.ui.editor.Syntax
import pro.adamzielonka.converter.ui.editor.Syntax.Comment
import pro.adamzielonka.converter.ui.editor.Syntax.Key
import pro.adamzielonka.converter.ui.editor.Syntax.Keyword
import pro.adamzielonka.converter.ui.editor.Syntax.Number
import pro.adamzielonka.converter.ui.editor.Syntax.Punctuation
import pro.adamzielonka.converter.ui.editor.Syntax.Text
import pro.adamzielonka.converter.ui.editor.SyntaxColors
import pro.adamzielonka.converter.ui.editor.SyntaxHighlight
import pro.adamzielonka.converter.ui.editor.tokens
import pro.adamzielonka.converter.ui.theme.fixedColorScheme
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** The editor colors JSON and YAML by what each piece is, and copes with text that is half typed. */
class SyntaxTest {

    private fun colored(text: String, format: TextFormat): List<Pair<String, Syntax>> =
        tokens(text, format).map { text.substring(it.start, it.end) to it.kind }

    private fun json(text: String) = colored(text, TextFormat.Json)
    private fun yaml(text: String) = colored(text, TextFormat.Yaml)

    @Test
    fun jsonIsColoredByWhatEachPieceIs() {
        val text = """
            // A comment.
            {
              "name": {"en": "Typography"}, /* inline */
              "factor": -12.5e3,
              "ok": [true, false, null],
              "quote": "say \"hi\": now",
            }
        """.trimIndent()
        assertEquals(
            listOf(
                "// A comment." to Comment, "{" to Punctuation,
                "\"name\"" to Key, ":" to Punctuation, "{" to Punctuation, "\"en\"" to Key, ":" to Punctuation,
                "\"Typography\"" to Text, "}" to Punctuation, "," to Punctuation, "/* inline */" to Comment,
                "\"factor\"" to Key, ":" to Punctuation, "-12.5e3" to Number, "," to Punctuation,
                "\"ok\"" to Key, ":" to Punctuation, "[" to Punctuation, "true" to Keyword, "," to Punctuation,
                "false" to Keyword, "," to Punctuation, "null" to Keyword, "]" to Punctuation, "," to Punctuation,
                "\"quote\"" to Key, ":" to Punctuation, "\"say \\\"hi\\\": now\"" to Text, "," to Punctuation,
                "}" to Punctuation,
            ),
            json(text),
        )
    }

    @Test
    fun halfTypedJsonIsColoredAsFarAsItGoes() {
        assertEquals(listOf("{" to Punctuation, "\"na" to Text), json("{ \"na"))
        assertEquals(listOf("{" to Punctuation, "\"a\"" to Key, ":" to Punctuation, "\"open" to Text, "\"b\"" to Key, ":" to Punctuation, "1" to Number), json("{ \"a\": \"open\n\"b\": 1"))
        assertEquals(listOf("/* never closed" to Comment), json("/* never closed"))
        assertEquals(listOf("[" to Punctuation, "-" to Number, "," to Punctuation, "]" to Punctuation), json("[-, nul]"))
        assertEquals(listOf("\"a\\" to Text), json("\"a\\"))
    }

    @Test
    fun yamlIsColoredByWhatEachPieceIs() {
        val text = """
            # A comment.
            ---
            format: 2   # the format
            name: { en: "Typography", pl: 'Typo''grafia' }
            "quoted key": it's: fine
            url: http://example.com/a#b
            defaults: [pt, pc,
              12, true]
            nothing: ~
            units:
              - symbol: pt
                name: point
              - symbol: '%'
                factor: 1/100
                prefixes:
                  - k
                  - &anchor { symbol: µ, factor: -1.5e-6 }
                  - *anchor
        """.trimIndent()
        assertEquals(
            listOf(
                "# A comment." to Comment, "---" to Punctuation,
                "format" to Key, ":" to Punctuation, "2" to Number, "# the format" to Comment,
                "name" to Key, ":" to Punctuation, "{" to Punctuation, "en" to Key, ":" to Punctuation, "\"Typography\"" to Text, "," to Punctuation,
                "pl" to Key, ":" to Punctuation, "'Typo''grafia'" to Text, "}" to Punctuation,
                "\"quoted key\"" to Key, ":" to Punctuation, "it's: fine" to Text,
                "url" to Key, ":" to Punctuation, "http://example.com/a#b" to Text,
                "defaults" to Key, ":" to Punctuation, "[" to Punctuation, "pt" to Text, "," to Punctuation, "pc" to Text, "," to Punctuation,
                "12" to Number, "," to Punctuation, "true" to Keyword, "]" to Punctuation,
                "nothing" to Key, ":" to Punctuation, "~" to Keyword,
                "units" to Key, ":" to Punctuation,
                "-" to Punctuation, "symbol" to Key, ":" to Punctuation, "pt" to Text,
                "name" to Key, ":" to Punctuation, "point" to Text,
                "-" to Punctuation, "symbol" to Key, ":" to Punctuation, "'%'" to Text,
                "factor" to Key, ":" to Punctuation, "1/100" to Text,
                "prefixes" to Key, ":" to Punctuation,
                "-" to Punctuation, "k" to Text,
                "-" to Punctuation, "&anchor" to Keyword, "{" to Punctuation, "symbol" to Key, ":" to Punctuation, "µ" to Text, "," to Punctuation,
                "factor" to Key, ":" to Punctuation, "-1.5e-6" to Number, "}" to Punctuation,
                "-" to Punctuation, "*anchor" to Keyword,
            ),
            yaml(text),
        )
    }

    @Test
    fun blocksOfTextInYamlAreColoredAsText() {
        val text = "note: |-  # kept\n  key: not a key\n\n   - not a list\nnext: >\n  folded\nlast: 1\n- |\n  in a list\n- x"
        assertEquals(
            listOf(
                "note" to Key, ":" to Punctuation, "|-" to Punctuation, "# kept" to Comment,
                "key: not a key" to Text, "- not a list" to Text,
                "next" to Key, ":" to Punctuation, ">" to Punctuation, "folded" to Text,
                "last" to Key, ":" to Punctuation, "1" to Number,
                "-" to Punctuation, "|" to Punctuation, "in a list" to Text,
                "-" to Punctuation, "x" to Text,
            ),
            yaml(text),
        )
    }

    @Test
    fun halfTypedYamlIsColoredAsFarAsItGoes() {
        assertEquals(listOf("name" to Key, ":" to Punctuation), yaml("name:"))
        assertEquals(listOf("nam" to Text), yaml("nam"))
        assertEquals(listOf("a" to Key, ":" to Punctuation, "'open" to Text, "b" to Key, ":" to Punctuation, "1" to Number), yaml("a: 'open\nb: 1"))
        assertEquals(listOf("a" to Key, ":" to Punctuation, "[" to Punctuation, "1" to Number, "," to Punctuation), yaml("a: [1,\r\n"))
        assertEquals(listOf("-" to Punctuation, "-" to Punctuation, "a" to Text), yaml("- - a"))
        assertEquals(listOf("a" to Key, ":" to Punctuation, "]" to Text), yaml("a: ]"))
        assertEquals(listOf("#only" to Comment), yaml("#only"))
        assertEquals(listOf("a#b" to Key, ":" to Punctuation, "c" to Text, "#d" to Comment), yaml("a#b: c #d"))
        assertEquals(listOf("1.5" to Number, ".5" to Number, "0x1F" to Number, "1/2" to Text, "True" to Keyword, "truth" to Text), yaml("[1.5, .5, 0x1F, 1/2, True, truth").filter { it.second != Punctuation })
    }

    /** What the tree of a document holds, to compare with what the scanner colored. */
    private class Counts(var keys: Int = 0, var texts: Int = 0, var numbers: Int = 0, var keywords: Int = 0) {
        fun count(element: JsonElement) {
            when (element) {
                is JsonNull -> keywords++
                is JsonPrimitive -> if (element.isString) texts++ else if (element.content == "true" || element.content == "false") keywords++ else numbers++
                is JsonArray -> element.forEach(::count)
                is JsonObject -> element.forEach { (_, value) ->
                    keys++
                    count(value)
                }
            }
        }

        override fun toString() = "keys=$keys texts=$texts numbers=$numbers keywords=$keywords"
    }

    @Test
    fun everyPieceOfEveryBuiltInConverterIsColored() {
        for ((id, converter) in Catalog.converters) {
            val expected = Counts().apply { count(ConverterJson.json.encodeToJsonElement(pro.adamzielonka.converter.core.model.ConverterDefinition.serializer(), converter.definition)) }
            for (format in TextFormat.entries) {
                val text = ConverterText.encode(converter.definition, format)
                val found = tokens(text, format)
                val covered = BooleanArray(text.length)
                for (token in found) for (index in token.start until token.end) covered[index] = true
                val plain = text.indices.filter { !covered[it] && !text[it].isWhitespace() }
                assertEquals(emptyList(), plain.map { text.substring((it - 10).coerceAtLeast(0), (it + 10).coerceAtMost(text.length)) }.take(3), "$id $format")

                val counts = Counts(
                    keys = found.count { it.kind == Key },
                    texts = found.count { it.kind == Text },
                    numbers = found.count { it.kind == Number },
                    keywords = found.count { it.kind == Keyword },
                )
                assertEquals(expected.toString(), counts.toString(), "$id $format")
            }
        }
    }

    @Test
    fun tokensNeverOverlapWhateverIsTyped() {
        val random = Random(2027)
        val samples = Catalog.converters.values.take(4).flatMap { converter ->
            TextFormat.entries.map { ConverterText.encode(converter.definition, it) }
        }
        val pieces = listOf("\"", "'", ":", ": ", "- ", "#", " #", "[", "]", "{", "}", ",", "\n", "\n  ", "|", ">", "&a", "*a", "!t", "\\", "//", "/*", "*/", "---", "true", "1e5", "-", "µ", "日本", " ", "\t", "\r\n", "key")
        val texts = samples.flatMap { sample -> listOf(sample) + (1..40).map { sample.take(random.nextInt(sample.length)) } } +
            (1..2000).map { (0 until random.nextInt(30)).joinToString("") { pieces.random(random) } }
        for (text in texts) {
            for (format in TextFormat.entries) {
                var position = 0
                for (token in tokens(text, format)) {
                    assertTrue(token.start >= position && token.end > token.start && token.end <= text.length, "$format $token in '$text'")
                    assertTrue(!text[token.start].isWhitespace() && !text[token.end - 1].isWhitespace() || token.kind == Comment || token.kind == Text, "$format $token in '$text'")
                    position = token.end
                }
                val shown = SyntaxHighlight(format, SyntaxColors.Light).filter(AnnotatedString(text))
                assertEquals(text, shown.text.text)
                assertEquals(text.length, shown.offsetMapping.originalToTransformed(text.length))
            }
        }
    }

    @Test
    fun theExamplesInTheDocumentationSayTheSameInBothNotations() {
        val page = java.io.File("../docs/converter-format.md").readText()
        fun block(language: String) = page.substringAfter("```$language\n").substringBefore("```")
        val json = block("jsonc")
        val yaml = block("yaml")
        assertEquals(ConverterText.decode(json), ConverterText.decode(yaml))
        // The example is written the way the app writes YAML, apart from its comment.
        assertEquals(ConverterText.convert(json, TextFormat.Json, TextFormat.Yaml), yaml.lines().filterNot { it.trim().startsWith("#") }.joinToString("\n"))
        for ((text, format) in listOf(json to TextFormat.Json, yaml to TextFormat.Yaml)) {
            assertEquals(1, tokens(text, format).count { it.kind == Comment }, "$format")
        }
    }

    private fun contrast(first: Color, second: Color): Float {
        val lighter = maxOf(first.luminance(), second.luminance())
        val darker = minOf(first.luminance(), second.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    @Test
    fun theColorsCanBeReadOnEveryPalette() {
        for (palette in Palette.entries) {
            for (dark in listOf(false, true)) {
                val scheme = fixedColorScheme(palette, dark)
                assertEquals(dark, scheme.surface.luminance() < 0.5f, "$palette dark=$dark")
                val colors = if (dark) SyntaxColors.Dark else SyntaxColors.Light
                for (kind in Syntax.entries) {
                    // The dialog is drawn on this color; 4.5 is what WCAG asks of text.
                    val ratio = contrast(colors.of(kind), scheme.surfaceContainerHigh)
                    assertTrue(ratio >= 4.5f, "$palette dark=$dark $kind: $ratio")
                }
            }
        }
        for (colors in listOf(SyntaxColors.Light, SyntaxColors.Dark)) {
            assertEquals(Syntax.entries.size, Syntax.entries.map(colors::of).distinct().size)
        }
    }
}
