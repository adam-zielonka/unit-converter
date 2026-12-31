package pro.adamzielonka.converter.core

import pro.adamzielonka.converter.core.catalog.Catalog
import pro.adamzielonka.converter.core.math.Rational
import pro.adamzielonka.converter.core.model.Converter
import pro.adamzielonka.converter.core.model.ConverterDefinition
import pro.adamzielonka.converter.core.model.PrefixDefinition
import pro.adamzielonka.converter.core.model.UnitDefinition
import pro.adamzielonka.converter.core.model.addUnit
import pro.adamzielonka.converter.core.model.rebase
import pro.adamzielonka.converter.core.model.removeUnit
import pro.adamzielonka.converter.core.model.replaceUnit
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class DefinitionEditsTest {

    private val samples = listOf("0", "1", "-40", "36.6", "100", "0.001", "123456.789").map { Rational.parseDecimal(it)!! }

    /** Every pair of units converts every sample to the same value in both converters. */
    private fun assertSameConversions(expected: Converter, actual: Converter, rename: (String) -> String = { it }) {
        assertEquals(expected.units.map { rename(it.symbol) }.toSet(), actual.units.map { it.symbol }.toSet())
        for (from in expected.units) for (to in expected.units) {
            val actualFrom = actual.units[actual.indexOf(rename(from.symbol))]
            val actualTo = actual.units[actual.indexOf(rename(to.symbol))]
            for (value in samples) {
                assertEquals(
                    expected.convert(value, from, to),
                    actual.convert(value, actualFrom, actualTo),
                    "$value ${from.symbol} -> ${to.symbol}",
                )
            }
        }
    }

    @Test
    fun rebasingKeepsEveryConversionOfEveryBuiltInConverter() {
        for ((id, converter) in Catalog.converters) {
            for (index in converter.definition.units.indices) {
                val rebased = converter.definition.rebase(index)
                val resolved = assertNotNull(Converter.ofOrNull(rebased), "$id rebased to unit $index is not valid")
                assertEquals(converter.definition.units[index].symbol, resolved.baseSymbol)
                assertSameConversions(converter, resolved)
            }
        }
    }

    @Test
    fun rebasingWritesReadableFactorsAndFormulas() {
        val length = Catalog.converters.getValue("length").definition
        val feet = length.units.indexOfFirst { it.symbol == "ft" }
        val rebased = length.rebase(feet)
        assertEquals("ft", rebased.base)
        assertNull(rebased.units[feet].factor)
        assertEquals("1/12", rebased.units.first { it.symbol == "in" }.factor)

        val temperature = Catalog.converters.getValue("temperature").definition
        val kelvin = temperature.units.indexOfFirst { it.symbol == "K" }
        val inKelvin = temperature.rebase(kelvin)
        assertEquals("K = °C + 273.15", inKelvin.units.first { it.symbol == "°C" }.formula)
    }

    @Test
    fun rebasingAnInvalidDefinitionOnlyMovesTheBase() {
        val broken = ConverterDefinition(
            units = listOf(UnitDefinition("a"), UnitDefinition("b", factor = "2 *"), UnitDefinition("c", factor = "3")),
        )
        val rebased = broken.rebase(2)
        assertEquals("c", rebased.base)
        assertNull(rebased.units[2].factor)
        assertEquals("2 *", rebased.units[1].factor)
    }

    @Test
    fun renamingAUnitRenamesItsReferences() {
        val definition = ConverterDefinition(
            base = "m",
            defaults = listOf("km", "ft"),
            order = listOf("km", "m", "ft", "mm"),
            units = listOf(
                UnitDefinition("m", prefixes = listOf(PrefixDefinition("k"), PrefixDefinition("m"))),
                UnitDefinition("ft", factor = "0.3048"),
            ),
        )
        val renamed = definition.replaceUnit(0, definition.units[0].copy(symbol = "M"))
        assertEquals("M", renamed.base)
        assertEquals(listOf("kM", "ft"), renamed.defaults)
        assertEquals(listOf("kM", "M", "ft", "mM"), renamed.order)
        assertSameConversions(Converter.of(definition), Converter.of(renamed)) { if (it.endsWith("m")) it.dropLast(1) + "M" else it }
    }

    @Test
    fun renamingAUnitKeepsFormulasWorking() {
        val temperature = Catalog.converters.getValue("temperature")
        val definition = temperature.definition

        // The base unit: every other formula mentions it.
        val celsius = definition.units.indexOfFirst { it.symbol == "°C" }
        val renamedBase = definition.replaceUnit(celsius, definition.units[celsius].copy(symbol = "C"))
        assertSameConversions(temperature, Converter.of(renamedBase)) { if (it == "°C") "C" else it }

        // A unit with a formula of its own.
        val fahrenheit = definition.units.indexOfFirst { it.symbol == "°F" }
        val renamedUnit = definition.replaceUnit(fahrenheit, definition.units[fahrenheit].copy(symbol = "F"))
        assertSameConversions(temperature, Converter.of(renamedUnit)) { if (it == "°F") "F" else it }
        assertTrue("F" in renamedUnit.units[fahrenheit].formula!!)
    }

    @Test
    fun aFormulaEditedTogetherWithTheSymbolIsKeptAsWritten() {
        val definition = Catalog.converters.getValue("temperature").definition
        val fahrenheit = definition.units.indexOfFirst { it.symbol == "°F" }
        val edited = definition.replaceUnit(fahrenheit, definition.units[fahrenheit].copy(symbol = "F", formula = "(x - 30) / 2"))
        assertEquals("(x - 30) / 2", edited.units[fahrenheit].formula)
    }

    @Test
    fun removingAUnitRemovesItsReferences() {
        val definition = ConverterDefinition(
            base = "m",
            defaults = listOf("km", "ft"),
            order = listOf("km", "m", "ft"),
            units = listOf(
                UnitDefinition("m", prefixes = listOf(PrefixDefinition("k"))),
                UnitDefinition("ft", factor = "0.3048"),
            ),
        )
        val withoutMeter = definition.removeUnit(0)
        assertNull(withoutMeter.base)
        assertEquals(listOf("ft"), withoutMeter.defaults)
        assertEquals(listOf("ft"), withoutMeter.order)
        assertEquals(listOf("ft"), withoutMeter.units.map { it.symbol })

        val withYard = definition.addUnit(UnitDefinition("yd", factor = "0.9144"))
        assertEquals(listOf("m", "ft", "yd"), withYard.units.map { it.symbol })
        assertEquals(definition, withYard.removeUnit(2))
    }
}
