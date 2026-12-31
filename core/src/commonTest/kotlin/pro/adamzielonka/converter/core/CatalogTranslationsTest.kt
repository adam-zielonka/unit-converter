package pro.adamzielonka.converter.core

import pro.adamzielonka.converter.core.catalog.Catalog
import pro.adamzielonka.converter.core.catalog.CatalogTranslations
import pro.adamzielonka.converter.core.model.Converter
import pro.adamzielonka.converter.core.model.ConverterDefinition
import pro.adamzielonka.converter.core.model.ConverterJson
import pro.adamzielonka.converter.core.model.LocalizedText
import pro.adamzielonka.converter.core.model.PrefixDefinition
import pro.adamzielonka.converter.core.model.Prefixes
import pro.adamzielonka.converter.core.model.UnitDefinition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CatalogTranslationsTest {
    private val translated = listOf("cs", "de", "es", "fr", "it", "ja", "ko", "nl", "pt", "sk", "sv", "tr", "uk", "zh")
    private val languages = listOf("en", "pl") + translated

    private fun unit(converter: String, symbol: String) =
        Catalog.converters.getValue(converter).units.first { it.symbol == symbol }

    @Test
    fun everyLanguageOfTheAppHasATranslationFile() {
        assertEquals(translated, CatalogTranslations.languages)
    }

    @Test
    fun everyConverterAndUnitIsNamedInEveryLanguage() {
        val missing = mutableListOf<String>()
        for ((id, converter) in Catalog.converters) {
            for (language in languages) {
                if (converter.name.exact(language).isNullOrBlank()) missing += "$language $id"
                for (unit in converter.units) {
                    val name = unit.name.exact(language)
                    if (name.isNullOrBlank() || name != name.trim() || '{' in name) missing += "$language $id ${unit.symbol}: $name"
                }
            }
        }
        assertEquals(emptyList(), missing)
    }

    @Test
    fun translationFilesNameNothingThatDoesNotExist() {
        val unknown = mutableListOf<String>()
        for (translation in CatalogTranslations.all) {
            for (symbol in translation.prefixes.keys) {
                if (Prefixes.find(symbol)?.symbol != symbol) unknown += "${translation.language} prefix $symbol"
            }
            for ((id, names) in translation.converters) {
                val definition = Catalog.converters[id]?.definition
                if (definition == null) {
                    unknown += "${translation.language} $id"
                    continue
                }
                for ((symbol, unitNames) in names.units) {
                    val unit = definition.units.firstOrNull { it.symbol == symbol }
                    if (unit == null) {
                        unknown += "${translation.language} $id $symbol"
                        continue
                    }
                    val prefixes = unit.prefixes.map { it.symbol }
                    unknown += (unitNames.prefixes.keys - prefixes.toSet()).map { "${translation.language} $id $symbol prefix $it" }
                    if ("{prefix}" in unitNames.name && prefixes.isEmpty()) unknown += "${translation.language} $id $symbol: {prefix}"
                }
            }
        }
        assertEquals(emptyList(), unknown)
    }

    @Test
    fun everyStandardPrefixIsNamedInEveryLanguage() {
        for (prefix in Prefixes.SI + Prefixes.BINARY) {
            assertEquals(languages.toSet(), prefix.name.languages, prefix.symbol)
            assertTrue(prefix.name.values.values.none { it.isBlank() }, prefix.symbol)
        }
    }

    @Test
    fun prefixedNamesAreBuiltTheWayEachLanguageWritesThem() {
        assertEquals("kilómetro", unit("length", "km").name.get("es"))
        assertEquals("centímetro cuadrado", unit("area", "cm²").name.get("es"))
        assertEquals("quilômetro", unit("length", "km").name.get("pt"))
        assertEquals("milissegundo", unit("time", "ms").name.get("pt"))
        assertEquals("chilometro", unit("length", "km").name.get("it"))
        assertEquals("kilobyte", unit("data", "kB").name.get("it"))
        assertEquals("quadratkilometer", unit("area", "km²").name.get("de"))
        assertEquals("kilo-elektronvolt", unit("energy", "keV").name.get("nl"))
        assertEquals("kilooctet", unit("data", "kB").name.get("fr"))
        assertEquals("сантиметр", unit("length", "cm").name.get("uk"))
        assertEquals("千米", unit("length", "km").name.get("zh"))
        assertEquals("平方千米", unit("area", "km²").name.get("zh"))
        assertEquals("キロバイト", unit("data", "kB").name.get("ja"))
        assertEquals("킬로미터", unit("length", "km").name.get("ko"))
        // The languages written in the converter files are left as they were.
        assertEquals("kilometer", unit("length", "km").name.get("en"))
        assertEquals("kilometr kwadratowy", unit("area", "km²").name.get("pl"))
    }

    @Test
    fun aTranslatedBuiltInConverterSurvivesExportAndImport() {
        val length = Catalog.converters.getValue("length").definition
        val again = Converter.of(ConverterJson.decode(ConverterJson.encode(length)))
        assertEquals("kilómetro", again.units.first { it.symbol == "km" }.name.get("es"))
        assertEquals("kilometer", again.units.first { it.symbol == "km" }.name.get("en"))
        assertEquals(Catalog.converters.getValue("length").units.map { it.symbol }, again.units.map { it.symbol })
    }

    @Test
    fun aPrefixObjectRenamesAStandardPrefixOnlyInTheLanguagesItNames() {
        val definition = ConverterDefinition(
            units = listOf(
                UnitDefinition(
                    symbol = "m",
                    name = LocalizedText.of("en" to "meter", "es" to "metro"),
                    prefixes = listOf(PrefixDefinition("k", LocalizedText.of("es" to "kiló")), PrefixDefinition("c")),
                ),
            ),
        )
        val converter = Converter.of(definition)
        val kilometer = converter.units.first { it.symbol == "km" }
        assertEquals("kilómetro", kilometer.name.get("es"))
        assertEquals("kilometer", kilometer.name.get("en"))
        assertEquals("centimetro", converter.units.first { it.symbol == "cm" }.name.get("es"))
        // The renamed prefix still takes the factor of the standard one.
        assertEquals(rational("1000"), converter.convert("1", "km", "m"))
        assertTrue(definition.units.single().prefixes.first().isStandard)
        assertFalse(definition.units.single().prefixes.first().isStandardReference)
    }

    @Test
    fun labelsStartWithACapitalByTheRulesOfTheirLanguage() {
        assertEquals("İnç", unit("length", "in").name.label("tr"))
        assertEquals("Işık yılı", unit("length", "ly").name.label("tr"))
        assertEquals("Meter", unit("length", "m").name.label("de"))
        assertEquals("Квадратний кілометр", unit("area", "km²").name.label("uk"))
        // A name that falls back to English is not Turkish, whatever the interface language is.
        assertEquals("Inch", LocalizedText.of("en" to "inch").label("tr"))
    }
}
