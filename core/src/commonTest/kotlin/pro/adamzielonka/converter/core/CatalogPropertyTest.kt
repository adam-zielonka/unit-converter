package pro.adamzielonka.converter.core

import pro.adamzielonka.converter.core.catalog.Catalog
import pro.adamzielonka.converter.core.format.NumberFormat
import pro.adamzielonka.converter.core.model.ConverterIcons
import pro.adamzielonka.converter.core.model.ConverterJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** Properties that must hold for every pair of units, whatever the numbers are. */
class CatalogPropertyTest {

    private val samples = listOf("1", "-1", "0.1", "0.3", "37", "123456.789", "0.000000001", "999999999999999", "2.5")
        .map(::rational)

    @Test
    fun shipsTheExpectedConverters() {
        assertEquals(
            listOf(
                "length", "area", "volume", "mass", "temperature", "speed", "time", "data",
                "data-rate", "power", "energy", "pressure", "force", "angle", "frequency", "fuel",
            ),
            Catalog.converters.keys.toList(),
        )
    }

    @Test
    fun convertingThereAndBackReturnsTheOriginalValue() {
        var checked = 0
        for ((id, converter) in Catalog.converters) {
            for (from in converter.units) for (to in converter.units) for (value in samples) {
                val there = converter.convert(value, from, to) ?: continue
                val back = converter.convert(there, to, from)
                assertEquals(value, back, "$id: $value ${from.symbol} -> ${to.symbol} -> ${from.symbol}")
                checked++
            }
        }
        assertTrue(checked > 10_000, "Only $checked round trips were checked")
    }

    @Test
    fun convertingThroughAThirdUnitGivesTheSameResult() {
        for ((id, converter) in Catalog.converters) {
            val units = converter.units
            for (from in units) for (to in units) {
                val via = units[(units.indexOf(from) + units.indexOf(to) + 1) % units.size]
                for (value in samples) {
                    val direct = converter.convert(value, from, to)
                    val middle = converter.convert(value, from, via) ?: continue
                    val indirect = converter.convert(middle, via, to) ?: continue
                    assertEquals(direct, indirect, "$id: $value ${from.symbol} -> ${via.symbol} -> ${to.symbol}")
                }
            }
        }
    }

    @Test
    fun aUnitConvertsToItself() {
        for (converter in Catalog.converters.values) for (unit in converter.units) for (value in samples) {
            assertEquals(value, converter.convert(value, unit, unit))
        }
    }

    @Test
    fun everyUnitIsNamedInEnglishAndPolish() {
        for ((id, converter) in Catalog.converters) {
            assertNotNull(converter.name.exact("en"), "$id: English name")
            assertNotNull(converter.name.exact("pl"), "$id: Polish name")
            for (unit in converter.units) for (language in listOf("en", "pl")) {
                val name = unit.name.exact(language)
                assertTrue(!name.isNullOrBlank(), "$id: ${unit.symbol} has no $language name")
                assertTrue("{" !in name, "$id: ${unit.symbol} has an unresolved placeholder in '$name'")
                assertEquals(name.trim(), name, "$id: ${unit.symbol}")
            }
        }
    }

    @Test
    fun prefixedUnitsAreNamedAfterTheirPrefix() {
        assertEquals("kilometer", builtIn("length").unit("km").name.get("en"))
        assertEquals("mikrometr", builtIn("length").unit("µm").name.get("pl"))
        assertEquals("square kilometer", builtIn("area").unit("km²").name.get("en"))
        assertEquals("kilometr kwadratowy", builtIn("area").unit("km²").name.get("pl"))
        assertEquals("square meter", builtIn("area").unit("m²").name.get("en"))
        assertEquals("centymetr sześcienny", builtIn("volume").unit("cm³").name.get("pl"))
        assertEquals("mebibajt", builtIn("data").unit("MiB").name.get("pl"))
        assertEquals("megabit per second", builtIn("data-rate").unit("Mbit/s").name.get("en"))
        assertEquals("kilowatogodzina", builtIn("energy").unit("kWh").name.get("pl"))
    }

    @Test
    fun defaultUnitsExistAndDiffer() {
        for ((id, converter) in Catalog.converters) {
            val defaults = converter.definition.defaults
            assertEquals(2, defaults.size, id)
            assertEquals(defaults[0], converter.units[converter.defaultFrom].symbol, id)
            assertEquals(defaults[1], converter.units[converter.defaultTo].symbol, id)
            assertNotEquals(converter.defaultFrom, converter.defaultTo, id)
        }
    }

    @Test
    fun declaredOrderAndBaseReferToExistingUnits() {
        for ((id, converter) in Catalog.converters) {
            val symbols = converter.units.map { it.symbol }
            assertTrue(symbols.containsAll(converter.definition.order), "$id: order")
            assertTrue(converter.baseSymbol in symbols, "$id: base ${converter.baseSymbol}")
            assertEquals(pro.adamzielonka.converter.core.math.Mobius.IDENTITY, converter.unit(converter.baseSymbol!!).toBase, id)
        }
    }

    @Test
    fun iconsAreKnown() {
        for ((id, converter) in Catalog.converters) {
            assertTrue(converter.definition.icon in ConverterIcons.ALL, "$id: ${converter.definition.icon}")
        }
    }

    @Test
    fun builtInFilesSurviveASaveAndLoad() {
        for ((id, converter) in Catalog.converters) {
            val reloaded = ConverterJson.decode(ConverterJson.encode(converter.definition))
            assertEquals(converter.definition, reloaded, id)
        }
    }

    @Test
    fun everyResultCanBeFormatted() {
        val format = NumberFormat()
        for (converter in Catalog.converters.values) for (from in converter.units) for (to in converter.units) {
            val result = converter.convert(rational("1"), from, to) ?: continue
            assertTrue(format.format(result).text.isNotEmpty())
        }
    }

    @Test
    fun undefinedResultsAreReportedInsteadOfCrashing() {
        val fuel = builtIn("fuel")
        assertEquals(null, fuel.convert(rational("0"), fuel.unit("mpg (US)"), fuel.unit("l/100km")))
        assertEquals(null, fuel.convert(rational("0"), fuel.unit("l/100km"), fuel.unit("km/l")))
        assertEquals(rational("0"), fuel.convert(rational("0"), fuel.unit("km/l"), fuel.unit("mpg (US)")))
    }
}
