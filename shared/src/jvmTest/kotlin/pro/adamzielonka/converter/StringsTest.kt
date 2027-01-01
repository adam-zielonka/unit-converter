package pro.adamzielonka.converter

import pro.adamzielonka.converter.core.catalog.CatalogTranslations
import pro.adamzielonka.converter.core.expr.FormulaError
import pro.adamzielonka.converter.core.library.Palette
import pro.adamzielonka.converter.core.model.ConverterFileError
import pro.adamzielonka.converter.core.model.ConverterIssue
import pro.adamzielonka.converter.i18n.EnglishStrings
import pro.adamzielonka.converter.i18n.Strings
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Every language of the interface is complete and matches the languages the units are named in. */
class StringsTest {

    private val issues = listOf(
        ConverterIssue.NoUnits,
        ConverterIssue.EmptySymbol(0),
        ConverterIssue.DuplicateSymbol("km"),
        ConverterIssue.FactorAndFormula("km"),
        ConverterIssue.InvalidFactor("km", FormulaError.Syntax),
        ConverterIssue.InvalidFormula("km", FormulaError.NotLinear),
        ConverterIssue.UnknownPrefix("m", "x"),
        ConverterIssue.InvalidPrefixFactor("m", "x", FormulaError.DivisionByZero),
        ConverterIssue.InvalidPrefixPower("m"),
    )

    @Test
    fun theInterfaceSpeaksExactlyTheLanguagesTheUnitsAreNamedIn() {
        val codes = Strings.ALL.map { it.languageCode }
        assertEquals(codes.distinct(), codes)
        assertEquals((listOf("en", "pl") + CatalogTranslations.languages).sorted(), codes.sorted())
        assertEquals(Strings.ALL.size, Strings.ALL.map { it.languageName }.distinct().size)
        assertEquals(EnglishStrings, Strings.forLanguage("xx"))
    }

    @Test
    fun noTextIsEmptyInAnyLanguage() {
        for (strings in Strings.ALL) {
            val texts = strings.javaClass.methods
                .filter { it.parameterCount == 0 && it.returnType == String::class.java && it.name.startsWith("get") }
                .map { it.name to it.invoke(strings) as String }
            assertTrue(texts.size > 100, strings.languageCode)
            for ((name, text) in texts) {
                assertTrue(text.isNotBlank() && text == text.trim(), "${strings.languageCode} $name: '$text'")
            }
        }
    }

    @Test
    fun textsWithValuesContainThem() {
        for (strings in Strings.ALL) {
            val code = strings.languageCode
            for (count in listOf(0, 1, 2, 3, 5, 11, 12, 21, 22, 25, 101, 193)) {
                assertTrue(count.toString() in strings.unitCount(count), "$code unitCount($count)")
            }
            for (count in 6..15) assertTrue(count.toString() in strings.significantDigits(count), "$code significantDigits($count)")
            for (text in listOf(
                strings.copied("12.5"), strings.deleteConverterTitle("12.5"), strings.restoreOriginalTitle("12.5"),
                strings.copyOf("12.5"), strings.imported("12.5"), strings.exported("12.5"),
            )) {
                assertTrue("12.5" in text, "$code: $text")
            }
            for (format in pro.adamzielonka.converter.core.model.TextFormat.entries) {
                assertTrue(format.label in strings.editAs(format.label), "$code: ${strings.editAs(format.label)}")
            }
            assertTrue("mi" in strings.factorLabel("mi", "km") && "km" in strings.factorLabel("mi", "km"), code)
            assertTrue("°F" in strings.formulaHint("°F", "°C") && "°C" in strings.formulaHint("°F", "°C"), code)
            assertTrue("{prefix}" in strings.prefixPlaceholderHint, code)
            for (palette in Palette.entries) assertTrue(strings.paletteName(palette).isNotBlank(), "$code $palette")
            for (issue in issues) assertTrue(strings.issue(issue).isNotBlank(), "$code $issue")
            for (error in FormulaError.entries) assertTrue(strings.formulaError(error).isNotBlank(), "$code $error")
            for (error in listOf(
                ConverterFileError.NotAConverter("x"), ConverterFileError.UnsupportedFormat(3), ConverterFileError.Invalid(issues),
            )) {
                assertTrue(strings.fileError(error).isNotBlank(), "$code $error")
            }
        }
    }
}
