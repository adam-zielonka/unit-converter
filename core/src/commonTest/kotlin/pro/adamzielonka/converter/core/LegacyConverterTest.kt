package pro.adamzielonka.converter.core

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import pro.adamzielonka.converter.core.legacy.LegacyConverter
import pro.adamzielonka.converter.core.legacy.LegacyConverterFiles
import pro.adamzielonka.converter.core.legacy.LegacyNumbers
import pro.adamzielonka.converter.core.math.Rational
import pro.adamzielonka.converter.core.model.Converter
import pro.adamzielonka.converter.core.model.ConverterJson
import kotlin.math.abs
import kotlin.math.pow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LegacyConverterTest {

    private fun legacy(name: String): Converter =
        Converter.of(ConverterJson.decode(LegacyConverterFiles.files.getValue("converter_$name")))

    @Test
    fun recoversFractionsFromFullPrecisionDoubles() {
        assertEquals(Rational.of(5, 9), LegacyNumbers.parse("0.5555555555555556"))
        assertEquals(Rational.of(1, 3600), LegacyNumbers.parse("0.0002777777777777778"))
        assertEquals(Rational.of(1, 3600), LegacyNumbers.parse("2.777777777777778E-4"))
        assertEquals(Rational.of(100, 33), LegacyNumbers.parse("3.0303030303030303"))
        assertEquals(Rational.of(40, 21), LegacyNumbers.parse("1.9047619047619047"))
        assertEquals(Rational.of(-2, 3), LegacyNumbers.parse("-0.6666666666666666"))
        assertEquals(Rational.of(463, 90), LegacyNumbers.parse("5.144444444444445"))
    }

    @Test
    fun keepsOrdinaryDecimalsAsWritten() {
        assertEquals(rational("0.3048"), LegacyNumbers.parse("0.3048"))
        assertEquals(rational("2589988.110336"), LegacyNumbers.parse("2589988.110336"))
        assertEquals(rational("-273.15"), LegacyNumbers.parse("-273.15"))
        assertEquals(rational("1.0E-12"), LegacyNumbers.parse("1.0E-12"))
        // These use all 16 digits but are not simple fractions, so the digits are taken literally.
        assertEquals(rational("745.6998715822702"), LegacyNumbers.parse("745.6998715822702"))
        assertEquals(rational("0.30000000000000004"), LegacyNumbers.parse("0.30000000000000004"))
        assertEquals(null, LegacyNumbers.parse("NaN"))
        assertEquals(null, LegacyNumbers.parse("Infinity"))
    }

    @Test
    fun recognisesLegacyFiles() {
        fun isLegacy(json: String) = LegacyConverter.isLegacy(ConverterJson.json.parseToJsonElement(json) as JsonObject)
        for (text in LegacyConverterFiles.files.values) assertTrue(isLegacy(text))
        assertTrue(isLegacy("""{ "units": [ { "symbol": "a", "one": 2 } ] }"""))
        assertTrue(isLegacy("""{ "units": [ { "symbol": "a", "prefixes": [ { "symbol": "k", "exp": 3 } ] } ] }"""))
        assertTrue(isLegacy("""{ "global": "pl", "units": [] }"""))
        assertFalse(isLegacy("""{ "format": 2, "global": "pl", "units": [] }"""))
        assertFalse(isLegacy("""{ "name": "L", "units": [ { "symbol": "a", "factor": 2 } ] }"""))
    }

    @Test
    fun allFilesShippedWithVersion1AreImported() {
        assertEquals(9, LegacyConverterFiles.files.size)
        for ((file, text) in LegacyConverterFiles.files) {
            val converter = Converter.of(ConverterJson.decode(text))
            assertTrue(converter.units.size >= 2, file)
        }
    }

    @Test
    fun keepsTheUnitOrderOfVersion1() {
        // The file spelled micro with the Greek letter mu; the standard prefix uses the micro sign.
        assertEquals(listOf("nm", "µm", "mm", "cm", "dm", "m", "km", "mi", "nmi", "yd", "ft", "in"), legacy("length").units.map { it.symbol })
        assertEquals(listOf("µs", "ms", "s", "m", "h", "d", "w", "y"), legacy("time").units.map { it.symbol })
        assertEquals(
            listOf("km²", "ha", "a", "m²", "dm²", "cm²", "mm²", "µm²", "ac", "mi²", "nmi²", "yd²", "ft²", "in²"),
            legacy("area").units.map { it.symbol },
        )
        assertEquals(listOf("t", "kg", "dag", "g", "mg", "ct", "oz", "lb"), legacy("mass").units.map { it.symbol })
    }

    @Test
    fun keepsTheDefaultUnitsOfVersion1() {
        fun defaults(name: String) = legacy(name).let { it.units[it.defaultFrom].symbol to it.units[it.defaultTo].symbol }
        assertEquals("m" to "km", defaults("length"))
        assertEquals("h" to "s", defaults("time"))
        assertEquals("b" to "B", defaults("byte"))
        assertEquals("°C" to "°F", defaults("temperature"))
    }

    @Test
    fun composesNamesTheWayVersion1Did() {
        val area = legacy("area")
        assertEquals("square kilometer", area.unit("km²").name.get("en"))
        assertEquals("kilometr kwadratowy", area.unit("km²").name.get("pl"))
        assertEquals("square meter", area.unit("m²").name.get("en"))
        assertEquals("hectare", area.unit("ha").name.get("en"))
        assertEquals("hektar", area.unit("ha").name.get("pl"))
        assertEquals("Powierzchnia", area.name.get("pl"))
        // A prefix without a Polish name falls back to the English one, like "kilo" did.
        assertEquals("kilobajt", legacy("byte").unit("KB").name.get("pl"))
    }

    @Test
    fun usesStandardPrefixesWhereTheFileDescribesThem() {
        val length = ConverterJson.decode(LegacyConverterFiles.files.getValue("converter_length"))
        assertEquals(listOf("n", "µ", "m", "c", "d", "k"), length.units.first().prefixes.map { it.symbol })
        assertTrue(length.units.first().prefixes.all { it.isStandardReference })
        val volume = ConverterJson.decode(LegacyConverterFiles.files.getValue("converter_volume"))
        assertEquals(3, volume.units.first { it.symbol == "m³" }.prefixPower)
        // "hect" + "are" is not the standard prefix name, so it stays a custom prefix.
        val area = ConverterJson.decode(LegacyConverterFiles.files.getValue("converter_area"))
        assertFalse(area.units.first { it.symbol == "a" }.prefixes.single().isStandardReference)
    }

    @Test
    fun writesShiftedUnitsAsReadableFormulas() {
        val temperature = ConverterJson.decode(LegacyConverterFiles.files.getValue("converter_temperature"))
        fun formula(symbol: String) = temperature.units.first { it.symbol == symbol }.formula
        assertEquals("(x - 32) * 5/9", formula("°F"))
        assertEquals("x - 273.15", formula("K"))
        assertEquals("x * -2/3 + 100", formula("°De"))
        assertEquals("°C", temperature.base)
    }

    /**
     * An imported file must convert like it did in 1.x. The old result is recomputed here with the
     * old formula on doubles; the new one is exact, so they agree to within floating-point error.
     */
    @Test
    fun convertsLikeVersion1() {
        for ((file, text) in LegacyConverterFiles.files) {
            val converter = Converter.of(ConverterJson.decode(text))
            val old = legacyUnits(text).mapKeys { it.key.replace('\u03BC', '\u00B5') }
            assertEquals(old.keys, converter.units.map { it.symbol }.toSet(), file)
            for (from in converter.units) for (to in converter.units) for (value in listOf(1.0, -40.0, 12.5, 1000.0)) {
                val (fromOne, fromShift, fromShift2) = old.getValue(from.symbol)
                val (toOne, toShift, toShift2) = old.getValue(to.symbol)
                val expected = ((value + fromShift) * fromOne + fromShift2 - toShift2) / toOne - toShift
                val actual = converter.convert(rational(value.toString()), from, to)!!.rounded(15).toDouble()
                val tolerance = 1e-9 * maxOf(abs(expected), abs(value) * abs(fromOne / toOne), 1e-300)
                assertTrue(abs(expected - actual) <= tolerance, "$file: $value ${from.symbol} -> ${to.symbol}: 1.x $expected, now $actual")
            }
        }
    }

    /** `one`, `shift` and `shift2` of every unit as the old app expanded them, on doubles. */
    private fun legacyUnits(text: String): Map<String, Triple<Double, Double, Double>> {
        val root = ConverterJson.json.parseToJsonElement(text).jsonObject
        val result = linkedMapOf<String, Triple<Double, Double, Double>>()
        for (element in root.getValue("units").jsonArray) {
            val unit = element.jsonObject
            fun number(key: String, default: Double) = unit[key]?.jsonPrimitive?.content?.toDouble() ?: default
            val symbol = unit.getValue("symbol").jsonPrimitive.content
            val one = number("one", 1.0)
            val shift = number("shift", 0.0)
            val shift2 = number("shift2", 0.0)
            result[symbol] = Triple(one, shift, shift2)
            for (prefixElement in unit["prefixes"]?.jsonArray.orEmpty()) {
                val prefix = prefixElement.jsonObject
                val exponent = prefix["exp"]?.jsonPrimitive?.content?.toDouble() ?: 1.0
                result[prefix.getValue("symbol").jsonPrimitive.content + symbol] =
                    Triple(one * number("expBase", 10.0).pow(exponent), shift, shift2)
            }
        }
        return result
    }

    @Test
    fun appliesTheDefaultsOfVersion1ToMissingFields() {
        val converter = Converter.of(
            ConverterJson.decode("""{ "units": [ { "symbol": "a", "prefixes": [ { "symbol": "x" } ] }, { "symbol": "b", "one": "2.5" } ] }"""),
        )
        // A prefix without "exp" meant expBase^1 = 10.
        assertEquals(Rational.of(10), converter.convert("1", "xa", "a"))
        assertEquals(Rational.of(4), converter.convert("1", "xa", "b"))
        assertEquals("", converter.name.get("en"))
    }

    @Test
    fun aNonEnglishGlobalLanguageStaysTheFallback() {
        val definition = ConverterJson.decode(
            """{ "global": "de", "name": { "pl": "Długość", "de": "Länge" }, "units": [ { "symbol": "m", "description": { "de": "Meter" }, "one": 1 } ] }""",
        )
        assertEquals("Länge", definition.name.get("fr"))
        assertEquals("Długość", definition.name.get("pl"))
        assertEquals("Meter", Converter.of(definition).unit("m").name.get("fr"))
    }

    @Test
    fun importedFilesAreSavedInTheCurrentFormat() {
        for (text in LegacyConverterFiles.files.values) {
            val definition = ConverterJson.decode(text)
            val saved = ConverterJson.encode(definition)
            assertTrue("\"format\": 2" in saved)
            assertFalse("\"one\"" in saved)
            assertEquals(definition, ConverterJson.decode(saved))
        }
    }
}
