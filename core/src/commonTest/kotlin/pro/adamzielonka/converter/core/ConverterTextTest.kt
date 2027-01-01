package pro.adamzielonka.converter.core

import pro.adamzielonka.converter.core.catalog.Catalog
import pro.adamzielonka.converter.core.model.Converter
import pro.adamzielonka.converter.core.model.ConverterFileError
import pro.adamzielonka.converter.core.model.ConverterFileException
import pro.adamzielonka.converter.core.model.ConverterJson
import pro.adamzielonka.converter.core.model.ConverterText
import pro.adamzielonka.converter.core.model.TextFormat
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertTrue

/** A converter says the same thing whether it is written as JSON or as YAML. */
class ConverterTextTest {

    private fun toYaml(json: String) = ConverterText.convert(json, TextFormat.Json, TextFormat.Yaml)
    private fun toJson(yaml: String) = ConverterText.convert(yaml, TextFormat.Yaml, TextFormat.Json)

    /** JSON without the line breaks and indentation of pretty printing. */
    private fun compact(json: String) = ConverterJson.json.parseToJsonElement(json).toString()

    private fun detail(yaml: String): String {
        val error = assertFailsWith<ConverterFileException>(yaml) { toJson(yaml) }.error
        return assertIs<ConverterFileError.NotAConverter>(error).detail
    }

    @Test
    fun everyBuiltInConverterSurvivesTheTripThroughYaml() {
        for ((id, converter) in Catalog.converters) {
            val definition = converter.definition
            val yaml = ConverterText.encode(definition, TextFormat.Yaml)
            assertEquals(definition, ConverterText.decodeUnchecked(yaml, TextFormat.Yaml), id)
            assertEquals(definition, ConverterText.decode(yaml), id)

            val json = ConverterJson.encode(definition)
            assertEquals(yaml, toYaml(json), id)
            assertEquals(json, toJson(yaml), id)
        }
    }

    @Test
    fun yamlIsWrittenTheWayPeopleWriteIt() {
        val json = """
            {
              "format": 2,
              "name": {"en": "Typography", "pl": "Typografia: druk"},
              "icon": "text",
              "defaults": ["pt", "pc"],
              "units": [
                {"symbol": "pt", "name": "point"},
                {"symbol": "pc", "name": "pica", "factor": 12},
                {"symbol": "in", "name": "inch", "factor": "72", "prefixes": ["m", {"symbol": "k", "name": {"es": "kiló"}}]}
              ]
            }
        """.trimIndent()
        val yaml = """
            format: 2
            name:
              en: Typography
              pl: 'Typografia: druk'
            icon: text
            defaults: [pt, pc]
            units:
              - symbol: pt
                name: point
              - symbol: pc
                name: pica
                factor: 12
              - symbol: in
                name: inch
                factor: '72'
                prefixes:
                  - m
                  - symbol: k
                    name:
                      es: kiló

        """.trimIndent()
        assertEquals(yaml, toYaml(json))
        assertEquals(compact(json), compact(toJson(yaml)))
        assertEquals(json, ConverterText.convert(json, TextFormat.Json, TextFormat.Json))
    }

    @Test
    fun textsThatLookLikeSomethingElseStayTexts() {
        val texts = listOf(
            "", " ", " pad ", "1000", "-5", "0.5", "1e3", "0x1F", "0o17", ".5", "+1", ".inf", ".nan",
            "true", "True", "false", "null", "Null", "~", "yes", "no", "on", "off", "y", "n",
            "%", "°C", "µm", "a: b", "a:b", "a #b", "#b", "- a", "-", "?", "? a", ":", "[a]", "{a}", "a, b", "&a", "*a", "!a", "|", ">", "@a", "`a",
            "'", "\"", "it's", "say \"hi\"", "back\\slash", "tab\there", "line\nbreak", "two\n\nbreaks\n", "\r\n", "trailing ",
            "---", "...", "<<", "=", "日本語", "😀", "\u0000", "\u007f", "\u00a0", "\u2028", "\uFEFF",
            "a".repeat(300), ("word ".repeat(60)).trim(),
        )
        for (text in texts) {
            val json = ConverterJson.json.encodeToString(mapOf("key" to text, text to "value"))
            assertEquals(compact(json), compact(toJson(toYaml(json))), "'$text' via ${toYaml(json)}")
        }
        val list = ConverterJson.json.encodeToString(texts)
        val yaml = toYaml("""{"list": $list, "nested": [$list, {"in": $list}]}""")
        assertEquals(compact("""{"list": $list, "nested": [$list, {"in": $list}]}"""), compact(toJson(yaml)))
    }

    @Test
    fun numbersKeepTheirDigits() {
        val numbers = listOf(
            "0", "-0", "7", "-5", "1000", "0.3048", "0.45359237", "-273.15", "1e3", "1E3", "1e-30", "1.5e+10", "6.02214076e23",
            "12345678901234567890123456789", "0.000000000000000000000000000001", "3.141592653589793238462643383279",
        )
        for (number in numbers) {
            val json = """{"factor":$number,"list":[$number,"$number"]}"""
            val yaml = toYaml(json)
            assertTrue("factor: $number\n" in yaml, yaml)
            assertEquals(json, compact(toJson(yaml)), yaml)
        }
        assertEquals("""{"a":true,"b":false,"c":null,"d":[true,null]}""", compact(toJson(toYaml("""{"a":true,"b":false,"c":null,"d":[true,null]}"""))))
    }

    @Test
    fun numbersInTheNotationsOfYamlBecomeJsonNumbers() {
        val yaml = """
            a: +5
            b: 007
            c: .5
            d: -.5e3
            e: 1.
            f: 0x1F
            g: 0o17
            h: -0x10
            i: 1_000
            j: 12e03
        """.trimIndent()
        assertEquals("""{"a":5,"b":7,"c":0.5,"d":-0.5e3,"e":1.0,"f":31,"g":15,"h":"-0x10","i":"1_000","j":12e03}""", compact(toJson(yaml)))
        assertEquals("Line 1: '.inf' is not a number a converter can use", detail("a: .inf"))
        assertEquals("Line 2: '.NaN' is not a number a converter can use", detail("a: 1\nb: .NaN"))
    }

    @Test
    fun yamlWrittenByHandIsRead() {
        val yaml = """
            # A converter somebody typed.
            ---
            format: 2            # the current format
            name: { en: "Typography", pl: 'Typografia' }
            author:
            - Ada
            - "Grace"
            defaults: [ pt,
                        pc ]
            note: |
              two
              lines
            folded: >-
              one
              line
            nothing:
            also nothing: ~
            yes: True
            "quoted key": 'it''s'
            base unit: &base
              symbol: pt
              name: point
            units:
              - *base
              - symbol: pc
                name: pica
                factor: 12
              - { symbol: in, name: inch, factor: 72, prefixes: [m, k,] }
              - <<: *base
                symbol: bp
                factor: 0.996264
            ...
        """.trimIndent()
        val expected = """
            {"format":2,"name":{"en":"Typography","pl":"Typografia"},"author":["Ada","Grace"],"defaults":["pt","pc"],
            "note":"two\nlines\n","folded":"one line","nothing":null,"also nothing":null,"yes":true,"quoted key":"it's",
            "base unit":{"symbol":"pt","name":"point"},
            "units":[{"symbol":"pt","name":"point"},{"symbol":"pc","name":"pica","factor":12},
            {"symbol":"in","name":"inch","factor":72,"prefixes":["m","k"]},{"symbol":"bp","factor":0.996264,"name":"point"}]}
        """.trimIndent()
        assertEquals(compact(expected), compact(toJson(yaml)))

        val definition = ConverterText.decode(yaml)
        assertEquals(listOf("pt", "pc", "in", "bp"), definition.units.map { it.symbol })
        assertEquals(rational("1"), Converter.of(definition).convert("72", "pt", "in"))
        assertEquals(listOf("Ada", "Grace"), definition.author)
    }

    @Test
    fun aMergeKeepsWhatTheMappingSetsItself() {
        val yaml = """
            a: &a { x: 1, y: 2 }
            b: &b { y: 3, z: 4 }
            one: { <<: *a, y: 5 }
            many: { z: 0, <<: [*a, *b] }
        """.trimIndent()
        assertEquals(
            """{"a":{"x":1,"y":2},"b":{"y":3,"z":4},"one":{"y":5,"x":1},"many":{"z":0,"x":1,"y":2}}""",
            compact(toJson(yaml)),
        )
        assertTrue(detail("a: { <<: 5 }").startsWith("Line 1: "), detail("a: { <<: 5 }"))
    }

    @Test
    fun problemsAreReportedWithTheirLine() {
        assertEquals("Line 3: Duplicate key 'a'", detail("a: 1\nb: 2\na: 3"))
        assertEquals("Line 2: A key must be a text", detail("a: 1\n[b, c]: 2"))
        assertEquals("Line 1: Unsupported tag !color", detail("a: !color red"))
        assertEquals("Line 1: An anchor must not contain itself", detail("a: &a [*a]"))
        assertTrue(detail("a: 1\n b: 2").startsWith("Line 2: "), detail("a: 1\n b: 2"))
        assertTrue(detail("a: [1, 2").startsWith("Line "), detail("a: [1, 2"))
        assertTrue(detail("a: 'open").startsWith("Line "), detail("a: 'open"))
        assertTrue(detail("a:\n\t- 1").startsWith("Line 2: "), detail("a:\n\t- 1"))
        assertEquals("Line 1: expected a single document in the stream", detail("a: 1\n---\nb: 2"))
        assertTrue(detail("a: *missing").startsWith("Line 1: "), detail("a: *missing"))
    }

    @Test
    fun aDocumentThatGrowsThroughAliasesIsRejected() {
        val levels = (1..24).joinToString("\n") { "l$it: &l$it [*l${it - 1}, *l${it - 1}]" }
        assertEquals("The document is too large", detail("l0: &l0 [x, x]\n$levels"))
        val tooMany = (1..60).joinToString("\n") { "k$it: *a" }
        assertTrue("aliases" in detail("a: &a [1]\n$tooMany"))
    }

    @Test
    fun whatIsNotAConverterIsRejectedInEitherNotation() {
        for (text in listOf("", "   ", "# nothing", "hello", "- a\n- b", "42", "[1, 2]", "null", "\"text\"")) {
            val error = assertFailsWith<ConverterFileException>(text) { ConverterText.decode(text) }.error
            assertIs<ConverterFileError.NotAConverter>(error, text)
            assertFailsWith<ConverterFileException>(text) { ConverterText.decodeUnchecked(text, TextFormat.Yaml) }
        }
        assertIs<ConverterFileError.UnsupportedFormat>(
            assertFailsWith<ConverterFileException> { ConverterText.decode("format: 3\nname: New\nunits: []") }.error,
        )
        assertIs<ConverterFileError.Invalid>(
            assertFailsWith<ConverterFileException> { ConverterText.decode("format: 2\nname: Empty\nunits: []") }.error,
        )
        assertIs<ConverterFileError.NotAConverter>(
            assertFailsWith<ConverterFileException> { ConverterText.decode("format: 2\nname: Wrong\nunits: 5") }.error,
        )
        val large = "name: " + "x".repeat(1_000_001)
        assertEquals("File is too large", detail(large))
    }

    @Test
    fun theNotationOfAFileIsRecognized() {
        assertEquals(TextFormat.Json, ConverterText.detect("""{"format": 2}"""))
        assertEquals(TextFormat.Json, ConverterText.detect("\uFEFF \n\t{ }"))
        assertEquals(TextFormat.Json, ConverterText.detect("// comment\n{}"))
        assertEquals(TextFormat.Json, ConverterText.detect("/* comment */ {}"))
        assertEquals(TextFormat.Yaml, ConverterText.detect("format: 2"))
        assertEquals(TextFormat.Yaml, ConverterText.detect("# comment\nformat: 2"))
        assertEquals(TextFormat.Yaml, ConverterText.detect("---\nformat: 2"))
        assertEquals(TextFormat.Yaml, ConverterText.detect(""))

        val json = """// A comment.
            {"format": 2, "name": "Typography", "units": [{"symbol": "pt", "name": "point"}, {"symbol": "pc", "name": "pica", "factor": 12,},],}"""
        assertEquals(ConverterJson.decode(json), ConverterText.decode(json))
        assertEquals(ConverterJson.decode(json), ConverterText.decode("\uFEFF" + toYaml(json)))
    }

    @Test
    fun aFileOfVersionOneIsReadFromYamlToo() {
        val json = """{"name":"Old","version":[1,0,0],"author":["A"],"units":[{"symbol":"m","descriptionPrefix":"","description":"meter","one":1.0,"shift1":0.0,"shift2":0.0,"prefixes":[]}]}"""
        val fromJson = try { ConverterJson.decodeUnchecked(json) } catch (exception: ConverterFileException) { null }
        val fromYaml = try { ConverterText.decodeUnchecked(toYaml(json), TextFormat.Yaml) } catch (exception: ConverterFileException) { null }
        assertEquals(fromJson, fromYaml)
    }

    @Test
    fun randomDocumentsSurviveTheTrip() {
        val random = Random(2027)
        val words = listOf("m", "km", "°C", "1000", "true", "a: b", " x", "", "#", "-", "it's", "\"q\"", "né", "two words", "1/16", "null", "%", "[", "a\nb", "ü,ö")
        fun value(depth: Int): String = when (random.nextInt(if (depth > 3) 4 else 6)) {
            0 -> ConverterJson.json.encodeToString(words.random(random))
            1 -> listOf("0", "12", "-3.5", "1e6", "0.001", "123456789012345678901234567890").random(random)
            2 -> listOf("true", "false", "null").random(random)
            3 -> ConverterJson.json.encodeToString(words.random(random) + random.nextInt(100))
            4 -> (0 until random.nextInt(4)).joinToString(",", "[", "]") { value(depth + 1) }
            else -> (0 until random.nextInt(4)).joinToString(",", "{", "}") {
                ConverterJson.json.encodeToString(words.random(random) + it) + ":" + value(depth + 1)
            }
        }
        repeat(300) {
            val json = """{"root":${value(0)},"more":${value(0)}}"""
            val yaml = toYaml(json)
            assertEquals(json, compact(toJson(yaml)), yaml)
            assertEquals(yaml, toYaml(toJson(yaml)))
        }
    }
}
