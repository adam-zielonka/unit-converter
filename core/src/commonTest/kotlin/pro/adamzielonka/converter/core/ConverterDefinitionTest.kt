package pro.adamzielonka.converter.core

import pro.adamzielonka.converter.core.expr.FormulaError
import pro.adamzielonka.converter.core.math.Rational
import pro.adamzielonka.converter.core.model.Converter
import pro.adamzielonka.converter.core.model.ConverterDefinition
import pro.adamzielonka.converter.core.model.ConverterFileError
import pro.adamzielonka.converter.core.model.ConverterFileException
import pro.adamzielonka.converter.core.model.ConverterFormatException
import pro.adamzielonka.converter.core.model.ConverterIssue
import pro.adamzielonka.converter.core.model.ConverterJson
import pro.adamzielonka.converter.core.model.LocalizedText
import pro.adamzielonka.converter.core.model.PrefixDefinition
import pro.adamzielonka.converter.core.model.UnitDefinition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ConverterDefinitionTest {

    private fun converter(json: String): Converter = Converter.of(ConverterJson.decode(json))

    private fun issuesOf(json: String): List<ConverterIssue> {
        val error = assertFailsWith<ConverterFileException> { ConverterJson.decode(json) }.error
        return assertIs<ConverterFileError.Invalid>(error).issues
    }

    @Test
    fun aMinimalFileIsEnough() {
        val converter = converter("""{ "name": "Cooking", "units": [ { "symbol": "cup" }, { "symbol": "tbsp", "factor": "1/16" } ] }""")
        assertEquals("Cooking", converter.name.get("pl"))
        assertEquals("cup", converter.baseSymbol)
        assertEquals(Rational.of(32), converter.convert("2", "cup", "tbsp"))
        assertEquals(0, converter.defaultFrom)
        assertEquals(1, converter.defaultTo)
    }

    @Test
    fun factorMayBeANumberAStringOrAnExpression() {
        val converter = converter(
            """
            { "name": "T", "units": [
              { "symbol": "a" },
              { "symbol": "b", "factor": 0.5 },
              { "symbol": "c", "factor": "0.25" },
              { "symbol": "d", "factor": "1 / 8" },
              { "symbol": "e", "factor": 1e-3 }
            ] }
            """,
        )
        assertEquals(Rational.of(2), converter.convert("1", "a", "b"))
        assertEquals(Rational.of(4), converter.convert("1", "a", "c"))
        assertEquals(Rational.of(8), converter.convert("1", "a", "d"))
        assertEquals(Rational.of(1000), converter.convert("1", "a", "e"))
    }

    @Test
    fun commentsAndTrailingCommasAreAllowedInHandWrittenFiles() {
        val converter = converter(
            """
            {
              // my own units
              "name": { "en": "Paper", },
              "units": [
                { "symbol": "sheet" },
                { "symbol": "ream", "factor": 500, }, /* 500 sheets */
              ],
            }
            """,
        )
        assertEquals(Rational.of(1000), converter.convert("2", "ream", "sheet"))
    }

    @Test
    fun standardPrefixesAreReferencedBySymbol() {
        val converter = converter(
            """{ "name": "L", "units": [ { "symbol": "m", "name": { "en": "meter", "pl": "metr" }, "prefixes": ["k", "c", "u", "μ2"] } ] }"""
                .replace(""", "μ2"""", ""),
        )
        assertEquals(listOf("m", "km", "cm", "µm"), converter.units.map { it.symbol })
        assertEquals("kilometer", converter.unit("km").name.get("en"))
        assertEquals("centymetr", converter.unit("cm").name.get("pl"))
        assertEquals(Rational.of(100000), converter.convert("1", "km", "cm"))
        assertEquals(Rational.of(1000000), converter.convert("1", "m", "µm"))
    }

    @Test
    fun prefixPowerRaisesStandardPrefixes() {
        val converter = converter(
            """{ "name": "V", "units": [ { "symbol": "m³", "name": { "en": "cubic {prefix}meter" }, "prefixes": ["d", "c"], "prefixPower": 3 } ] }""",
        )
        assertEquals(Rational.of(1000), converter.convert("1", "m³", "dm³"))
        assertEquals(Rational.of(1000000), converter.convert("1", "m³", "cm³"))
        assertEquals("cubic decimeter", converter.unit("dm³").name.get("en"))
        assertEquals("cubic meter", converter.unit("m³").name.get("en"))
    }

    @Test
    fun customPrefixesCarryTheirOwnNameAndFactor() {
        val converter = converter(
            """
            { "name": "Eggs", "units": [ { "symbol": "egg", "name": { "en": "egg" },
              "prefixes": [ { "symbol": "dz ", "name": { "en": "dozen " }, "factor": 12 }, { "symbol": "gr ", "factor": "12^2" } ] } ] }
            """,
        )
        assertEquals(listOf("egg", "dz egg", "gr egg"), converter.units.map { it.symbol })
        assertEquals("dozen egg", converter.unit("dz egg").name.get("en"))
        assertEquals(Rational.of(12), converter.convert("1", "gr egg", "dz egg"))
    }

    @Test
    fun prefixesScaleUnitsWithAFormula() {
        val converter = converter(
            """{ "name": "T", "base": "°C", "units": [ { "symbol": "°C" }, { "symbol": "K", "formula": "°C = K - 273.15", "prefixes": ["m"] } ] }""",
        )
        assertEquals(rational("-273.14"), converter.convert("10", "mK", "°C"))
        assertEquals(Rational.of(273150), converter.convert("0", "°C", "mK"))
    }

    @Test
    fun orderListsUnitsFirstAndKeepsTheRest() {
        val converter = converter(
            """
            { "name": "L", "order": ["km", "m", "nope", "km"], "defaults": ["cm", "km"],
              "units": [ { "symbol": "m", "prefixes": ["c", "k"] }, { "symbol": "ft", "factor": 0.3048 } ] }
            """,
        )
        assertEquals(listOf("km", "m", "cm", "ft"), converter.units.map { it.symbol })
        assertEquals("cm", converter.units[converter.defaultFrom].symbol)
        assertEquals("km", converter.units[converter.defaultTo].symbol)
    }

    @Test
    fun unknownDefaultsFallBackToTheFirstTwoUnits() {
        val converter = converter("""{ "name": "L", "defaults": ["x", "y"], "units": [ { "symbol": "a" }, { "symbol": "b", "factor": 2 } ] }""")
        assertEquals(0, converter.defaultFrom)
        assertEquals(1, converter.defaultTo)
        val single = converter("""{ "name": "L", "units": [ { "symbol": "a" } ] }""")
        assertEquals(0, single.defaultTo)
    }

    @Test
    fun namesFallBackToEnglishThenAnything() {
        val text = LocalizedText.of("de" to "Länge", "en" to "Length")
        assertEquals("Länge", text.get("de"))
        assertEquals("Length", text.get("pl"))
        assertEquals("Länge", LocalizedText.of("de" to "Länge").get("pl"))
        assertEquals("", LocalizedText.EMPTY.get("pl"))
        assertEquals(setOf("de", "en"), text.languages)
        assertNull(text.exact("pl"))
        assertEquals(LocalizedText.of("en" to "Length"), text.with("de", ""))
    }

    @Test
    fun reportsEveryProblemAtOnce() {
        val issues = issuesOf(
            """
            { "name": "Bad", "units": [
              { "symbol": "a" },
              { "symbol": "a", "factor": 2 },
              { "symbol": "" },
              { "symbol": "b", "factor": "2 *" },
              { "symbol": "c", "factor": 0 },
              { "symbol": "d", "factor": 2, "formula": "x * 2" },
              { "symbol": "e", "formula": "x * x" },
              { "symbol": "f", "prefixes": ["kk"] },
              { "symbol": "g", "prefixes": [ { "symbol": "z", "factor": "1/0" } ] },
              { "symbol": "h", "prefixes": ["k"], "prefixPower": 0 }
            ] }
            """,
        )
        assertEquals(
            setOf(
                ConverterIssue.DuplicateSymbol("a"),
                ConverterIssue.EmptySymbol(2),
                ConverterIssue.InvalidFactor("b", FormulaError.Syntax),
                ConverterIssue.InvalidFactor("c", FormulaError.NotInvertible),
                ConverterIssue.FactorAndFormula("d"),
                ConverterIssue.InvalidFormula("e", FormulaError.NotLinear),
                ConverterIssue.UnknownPrefix("f", "kk"),
                ConverterIssue.InvalidPrefixFactor("g", "z", FormulaError.DivisionByZero),
                ConverterIssue.InvalidPrefixPower("h"),
            ),
            issues.toSet(),
        )
    }

    @Test
    fun prefixedSymbolsMustNotCollide() {
        assertEquals(
            listOf(ConverterIssue.DuplicateSymbol("km")),
            issuesOf("""{ "name": "L", "units": [ { "symbol": "m", "prefixes": ["k"] }, { "symbol": "km", "factor": 1000 } ] }"""),
        )
    }

    @Test
    fun aConverterNeedsUnits() {
        assertEquals(listOf(ConverterIssue.NoUnits), issuesOf("""{ "name": "Empty" }"""))
        assertFailsWith<ConverterFormatException> { Converter.of(ConverterDefinition()) }
        assertNull(Converter.ofOrNull(ConverterDefinition()))
    }

    @Test
    fun rejectsWhatIsNotAConverterFile() {
        for (text in listOf("", "hello", "[1, 2]", "42", "{", """{ "units": 5 }""", """{ "units": [ 1 ] }""")) {
            val error = assertFailsWith<ConverterFileException>(text) { ConverterJson.decode(text) }.error
            assertTrue(error is ConverterFileError.NotAConverter || error is ConverterFileError.Invalid, "$text -> $error")
        }
        val tooLarge = "{" + " ".repeat(1_000_001) + "}"
        assertIs<ConverterFileError.NotAConverter>(assertFailsWith<ConverterFileException> { ConverterJson.decode(tooLarge) }.error)
    }

    @Test
    fun refusesFilesFromANewerVersion() {
        val error = assertFailsWith<ConverterFileException> {
            ConverterJson.decode("""{ "format": 3, "name": "Future", "units": [ { "symbol": "a" } ] }""")
        }.error
        assertEquals(ConverterFileError.UnsupportedFormat(3), error)
    }

    @Test
    fun unknownFieldsAndAByteOrderMarkAreIgnored() {
        val converter = converter("\uFEFF" + """{ "name": "L", "future": { "a": 1 }, "units": [ { "symbol": "a", "color": "red" } ] }""")
        assertEquals(listOf("a"), converter.units.map { it.symbol })
    }

    @Test
    fun savedFilesAreReadableAndStable() {
        val definition = ConverterDefinition(
            name = LocalizedText.of("en" to "Test", "pl" to "Próba"),
            icon = "star",
            author = listOf("Ada"),
            base = "a",
            defaults = listOf("a", "kb"),
            order = listOf("kb", "a"),
            units = listOf(
                UnitDefinition("a", LocalizedText.of("en" to "alpha")),
                UnitDefinition(
                    "b", LocalizedText.of("en" to "beta"), factor = "1/3",
                    prefixes = listOf(PrefixDefinition("k"), PrefixDefinition("x", LocalizedText.of("en" to "ex"), "7")), prefixPower = 2,
                ),
                UnitDefinition("c", formula = "a = c * 2 + 1"),
            ),
        )
        val text = ConverterJson.encode(definition)
        assertTrue(text.startsWith("{\n  \"format\": 2,"), text)
        assertTrue("\"prefixes\": [\n        \"k\"," in text, text)
        assertEquals(definition, ConverterJson.decode(text))
        assertEquals(text, ConverterJson.encode(ConverterJson.decode(text)))
    }

    @Test
    fun authorMayBeASingleString() {
        assertEquals(listOf("Ada"), ConverterJson.decode("""{ "name": "L", "author": "Ada", "units": [ { "symbol": "a" } ] }""").author)
    }
}
