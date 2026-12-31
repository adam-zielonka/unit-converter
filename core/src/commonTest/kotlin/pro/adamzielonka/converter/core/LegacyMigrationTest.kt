package pro.adamzielonka.converter.core

import pro.adamzielonka.converter.core.legacy.LegacyConverterFiles
import pro.adamzielonka.converter.core.legacy.LegacyMigration
import pro.adamzielonka.converter.core.legacy.LegacyPreferences
import pro.adamzielonka.converter.core.library.DecimalSeparator
import pro.adamzielonka.converter.core.library.Palette
import pro.adamzielonka.converter.core.library.Settings
import pro.adamzielonka.converter.core.math.Rational
import pro.adamzielonka.converter.core.model.Converter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class LegacyMigrationTest {

    /** What Gson wrote to `user_*.json` for a measure: every field, including the defaults. */
    private val gsonLength = """
        {"global":"en","name":{"pl":"Długość","en":"Length"},"author":["root"],"units":[
        {"symbol":"m","descriptionPrefix":{},"description":{"pl":"metr","en":"meter"},"position":-5,"expBase":10.0,"one":1.0,"shift":0.0,"shift2":0.0,"prefixes":[
        {"symbol":"n","description":{"en":"nano"},"exp":-9.0,"position":0},
        {"symbol":"μ","description":{"pl":"mikro","en":"micro"},"exp":-6.0,"position":0},
        {"symbol":"m","description":{"pl":"mili","en":"milli"},"exp":-3.0,"position":0},
        {"symbol":"c","description":{"pl":"centy","en":"centi"},"exp":-2.0,"position":0},
        {"symbol":"d","description":{"pl":"decy","en":"deci"},"exp":-1.0,"position":0},
        {"symbol":"k","description":{"en":"kilo"},"exp":3.0,"position":0}]},
        {"symbol":"mi","descriptionPrefix":{},"description":{"pl":"mila","en":"mile"},"position":0,"expBase":10.0,"one":1609.344,"shift":0.0,"shift2":0.0,"prefixes":[]},
        {"symbol":"nmi","descriptionPrefix":{},"description":{"pl":"mila morska","en":"nautical mile"},"position":0,"expBase":10.0,"one":1852.0,"shift":0.0,"shift2":0.0,"prefixes":[]},
        {"symbol":"yd","descriptionPrefix":{},"description":{"pl":"jard","en":"yard"},"position":0,"expBase":10.0,"one":0.9144,"shift":0.0,"shift2":0.0,"prefixes":[]},
        {"symbol":"ft","descriptionPrefix":{},"description":{"pl":"stopa","en":"foot"},"position":0,"expBase":10.0,"one":0.3048,"shift":0.0,"shift2":0.0,"prefixes":[]},
        {"symbol":"in","descriptionPrefix":{},"description":{"pl":"cal","en":"inch"},"position":0,"expBase":10.0,"one":0.0254,"shift":0.0,"shift2":0.0,"prefixes":[]}],
        "displayFrom":5,"displayTo":6}
    """.trimIndent()

    private val custom = """
        {"global":"pl","name":{"pl":"Waluty z wakacji"},"author":["Adam"],"units":[
        {"symbol":"zł","descriptionPrefix":{},"description":{"pl":"złoty"},"position":0,"expBase":10.0,"one":1.0,"shift":0.0,"shift2":0.0,"prefixes":[]},
        {"symbol":"€","descriptionPrefix":{},"description":{"pl":"euro"},"position":0,"expBase":10.0,"one":4.3,"shift":0.0,"shift2":0.0,"prefixes":[]}],
        "displayFrom":0,"displayTo":1}
    """.trimIndent()

    @Test
    fun untouchedBuiltInConvertersAreNotDuplicated() {
        val result = LegacyMigration.migrate(LegacyConverterFiles.files.values.toList() + gsonLength, LegacyPreferences())
        assertEquals(emptyList(), result.converters)
    }

    @Test
    fun convertersTheUserCreatedAreKept() {
        val result = LegacyMigration.migrate(listOf(gsonLength, custom), LegacyPreferences())
        val definition = result.converters.single()
        assertEquals("Waluty z wakacji", definition.name.get("en"))
        assertEquals(listOf("Adam"), definition.author)
        val converter = Converter.of(definition)
        assertEquals(rational("43"), converter.convert("10", "€", "zł"))
        assertEquals("złoty", converter.unit("zł").name.get("en"))
    }

    @Test
    fun aBuiltInConverterTheUserEditedIsKeptAsTheirOwn() {
        val edited = gsonLength.replace("\"one\":0.9144", "\"one\":0.9")
        val result = LegacyMigration.migrate(listOf(edited), LegacyPreferences())
        val converter = Converter.of(result.converters.single())
        assertEquals(rational("0.9"), converter.convert("1", "yd", "m"))
        assertEquals("Długość", converter.name.get("pl"))
    }

    @Test
    fun unreadableFilesAreSkipped() {
        val result = LegacyMigration.migrate(listOf("", "not json", "[]", "{\"units\":[]}", custom), LegacyPreferences())
        assertEquals(1, result.converters.size)
    }

    @Test
    fun unitsTheNewFormatRejectsAreLeftOutInsteadOfLosingTheConverter() {
        val broken = custom
            .replace("\"symbol\":\"€\"", "\"symbol\":\"€\"")
            .replace("\"prefixes\":[]}],", "\"prefixes\":[]},{\"symbol\":\"zero\",\"one\":0.0},{\"symbol\":\"\",\"one\":2.0},{\"symbol\":\"zł\",\"one\":3.0}],")
        val converter = Converter.of(LegacyMigration.migrate(listOf(broken), LegacyPreferences()).converters.single())
        assertEquals(listOf("zł", "€"), converter.units.map { it.symbol })
        assertEquals(Rational.ONE, converter.unit("zł").toBase.factor)
    }

    @Test
    fun settingsAreCarriedOver() {
        val settings = LegacyMigration.migrate(emptyList(), LegacyPreferences(theme = 2, decimalSeparator = ",", language = "pl")).settings
        assertEquals(Settings(palette = Palette.Green, decimalSeparator = DecimalSeparator.Comma, language = "pl"), settings)
    }

    @Test
    fun missingSettingsKeepTheNewDefaults() {
        assertEquals(Settings(), LegacyMigration.migrate(emptyList(), LegacyPreferences()).settings)
        val systemLanguage = LegacyMigration.migrate(emptyList(), LegacyPreferences(theme = 0, decimalSeparator = ".", language = "")).settings
        assertEquals(Settings(decimalSeparator = DecimalSeparator.Dot), systemLanguage)
        assertTrue(LegacyMigration.migrate(emptyList(), LegacyPreferences(theme = 99)).settings.palette == Palette.Dynamic)
    }
}
