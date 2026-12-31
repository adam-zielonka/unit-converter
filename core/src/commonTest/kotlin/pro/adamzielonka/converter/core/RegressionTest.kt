package pro.adamzielonka.converter.core

import pro.adamzielonka.converter.core.format.NumberFormat
import kotlin.test.Test
import kotlin.test.assertEquals

/** Each case reproduces a wrong result of Unit Converter 1.1.28, found in the audit before the rewrite. */
class RegressionTest {

    private val display = NumberFormat(significantDigits = 15, grouping = false)

    private fun shown(converter: String, value: String, from: String, to: String): String =
        display.format(builtIn(converter).convert(value, from, to)).text

    @Test
    fun knotIsNotTenTimesTooFast() {
        // The 1.x file had 5.1444 m/s for one knot, so this showed 18.52.
        assertEquals("1.852", shown("speed", "1", "kn", "km/h"))
    }

    @Test
    fun aPoundIsSixteenOunces() {
        // The 1.x ounce was 28.34952981 g, so this showed 15.99999622709792.
        assertEquals("16", shown("mass", "1", "lb", "oz"))
    }

    @Test
    fun boilerHorsepowerFollowsNist() {
        // 1.x used 9812.5 W.
        assertEquals("9809.5", shown("power", "1", "hp(S)", "W"))
    }

    @Test
    fun floatingPointNoiseIsGone() {
        assertEquals("12", shown("length", "1", "ft", "in")) // was 12.000000000000002
        assertEquals("1", shown("length", "3", "ft", "yd")) // was 1.0000000000000002
        assertEquals("1000", shown("volume", "1", "l", "ml")) // was 1000.0000000000001
        assertEquals("26.85", shown("temperature", "300", "K", "°C")) // was 26.850000000000023
        assertEquals("0.000005", shown("area", "5", "µm²", "mm²")) // was 4.9999999999999996E-6
    }

    @Test
    fun binaryAndDecimalPrefixesAreNotMixedUp() {
        // 1.x called 1024 bytes a "kilobyte" and had no decimal units at all.
        assertEquals("1000", shown("data", "1", "kB", "B"))
        assertEquals("1024", shown("data", "1", "KiB", "B"))
    }

    @Test
    fun symbolsNoLongerCollide() {
        // In 1.x the mile per hour was "mi" like the mile, and the minute "m" like the meter.
        assertEquals("mph", builtIn("speed").unit("mph").symbol)
        assertEquals("min", builtIn("time").unit("min").symbol)
        assertEquals("stopa sześcienna", builtIn("volume").unit("ft³").name.get("pl"))
    }
}
