package pro.adamzielonka.converter.core

import pro.adamzielonka.converter.core.catalog.Catalog
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Checks the built-in converters against published values: definitions from the SI brochure,
 * NIST SP 811 and the international yard and pound agreement. The expected numbers were typed
 * in from those sources (or derived from them with an independent tool), never by this code.
 */
class CatalogReferenceTest {

    private class Row(val converter: String, val value: String, val from: String, val to: String, val expected: String, val exact: Boolean)

    private val rows = mutableListOf<Row>()

    /** The result must be exactly [expected]. */
    private fun exact(converter: String, value: String, from: String, to: String, expected: String) {
        rows += Row(converter, value, from, to, expected, exact = true)
    }

    /** The result, rounded to 10 significant digits, must read [expected]. */
    private fun rounded(converter: String, value: String, from: String, to: String, expected: String) {
        rows += Row(converter, value, from, to, expected, exact = false)
    }

    init {
        exact("length", "1", "mi", "km", "1.609344")
        exact("length", "1", "ft", "in", "12")
        exact("length", "3", "ft", "yd", "1")
        exact("length", "1", "yd", "in", "36")
        exact("length", "1", "mi", "ft", "5280")
        exact("length", "1", "nmi", "m", "1852")
        exact("length", "1", "in", "cm", "2.54")
        exact("length", "1", "in", "mm", "25.4")
        exact("length", "1", "m", "dm", "10")
        exact("length", "1", "µm", "nm", "1000")
        exact("length", "1", "ly", "km", "9460730472580.8")
        exact("length", "1", "au", "km", "149597870.7")
        rounded("length", "1", "km", "mi", "0.6213711922")
        rounded("length", "1", "m", "ft", "3.280839895")

        exact("area", "1", "ha", "m²", "10000")
        exact("area", "1", "a", "m²", "100")
        exact("area", "1", "km²", "ha", "100")
        exact("area", "1", "km²", "m²", "1000000")
        exact("area", "1", "m²", "dm²", "100")
        exact("area", "1", "cm²", "mm²", "100")
        exact("area", "1", "µm²", "m²", "0.000000000001")
        exact("area", "1", "ac", "ft²", "43560")
        exact("area", "1", "ac", "m²", "4046.8564224")
        exact("area", "1", "mi²", "ac", "640")
        exact("area", "1", "ft²", "in²", "144")
        exact("area", "1", "yd²", "ft²", "9")
        exact("area", "1", "nmi²", "km²", "3.429904")
        rounded("area", "1", "ha", "ac", "2.471053815")
        rounded("area", "1", "m²", "ft²", "10.76391042")

        exact("volume", "1", "m³", "l", "1000")
        exact("volume", "1", "dm³", "l", "1")
        exact("volume", "1", "cm³", "ml", "1")
        exact("volume", "1", "cm³", "mm³", "1000")
        exact("volume", "1", "hl", "l", "100")
        exact("volume", "1", "l", "dl", "10")
        exact("volume", "1", "l", "cl", "100")
        exact("volume", "1", "gal (US)", "l", "3.785411784")
        exact("volume", "1", "gal (US)", "in³", "231")
        exact("volume", "1", "gal (US)", "qt (US)", "4")
        exact("volume", "1", "qt (US)", "pt (US)", "2")
        exact("volume", "1", "pt (US)", "cup (US)", "2")
        exact("volume", "1", "gal (US)", "fl oz (US)", "128")
        exact("volume", "1", "tbsp (US)", "tsp (US)", "3")
        exact("volume", "1", "fl oz (US)", "tbsp (US)", "2")
        exact("volume", "1", "cup (US)", "ml", "236.5882365")
        exact("volume", "1", "gal (UK)", "l", "4.54609")
        exact("volume", "1", "gal (UK)", "pt (UK)", "8")
        exact("volume", "1", "gal (UK)", "fl oz (UK)", "160")
        exact("volume", "1", "fl oz (UK)", "ml", "28.4130625")
        exact("volume", "1", "bbl", "gal (US)", "42")
        exact("volume", "1", "yd³", "ft³", "27")
        exact("volume", "1", "ft³", "in³", "1728")
        rounded("volume", "1", "bbl", "l", "158.9872949")
        rounded("volume", "1", "fl oz (US)", "ml", "29.57352956")
        rounded("volume", "1", "tsp (US)", "ml", "4.928921594")

        exact("mass", "1", "lb", "oz", "16")
        exact("mass", "1", "lb", "g", "453.59237")
        exact("mass", "1", "oz", "g", "28.349523125")
        exact("mass", "1", "st", "lb", "14")
        exact("mass", "1", "lb", "gr", "7000")
        exact("mass", "1", "oz t", "gr", "480")
        exact("mass", "1", "oz t", "g", "31.1034768")
        exact("mass", "1", "t", "kg", "1000")
        exact("mass", "1", "kg", "dag", "100")
        exact("mass", "1", "g", "mg", "1000")
        exact("mass", "1", "mg", "µg", "1000")
        exact("mass", "1", "ct", "mg", "200")
        exact("mass", "1", "ton (US)", "lb", "2000")
        exact("mass", "1", "ton (UK)", "lb", "2240")
        exact("mass", "1", "ton (US)", "kg", "907.18474")
        exact("mass", "1", "ton (UK)", "kg", "1016.0469088")
        rounded("mass", "1", "kg", "lb", "2.204622622")

        exact("temperature", "0", "°C", "°F", "32")
        exact("temperature", "100", "°C", "°F", "212")
        exact("temperature", "-40", "°C", "°F", "-40")
        exact("temperature", "98.6", "°F", "°C", "37")
        exact("temperature", "0", "°C", "K", "273.15")
        exact("temperature", "300", "K", "°C", "26.85")
        exact("temperature", "0", "K", "°C", "-273.15")
        exact("temperature", "0", "K", "°R", "0")
        exact("temperature", "0", "°C", "°R", "491.67")
        exact("temperature", "212", "°F", "°R", "671.67")
        exact("temperature", "32", "°F", "K", "273.15")
        exact("temperature", "100", "°C", "°Ré", "80")
        exact("temperature", "100", "°C", "°N", "33")
        exact("temperature", "0", "°C", "°Rø", "7.5")
        exact("temperature", "100", "°C", "°Rø", "60")
        exact("temperature", "100", "°C", "°De", "0")
        exact("temperature", "0", "°C", "°De", "150")
        rounded("temperature", "451", "°F", "°C", "232.7777778")

        exact("speed", "1", "kn", "km/h", "1.852")
        exact("speed", "1", "mph", "km/h", "1.609344")
        exact("speed", "1", "m/s", "km/h", "3.6")
        exact("speed", "90", "km/h", "m/s", "25")
        exact("speed", "1", "km/s", "m/s", "1000")
        exact("speed", "1", "m/s", "cm/s", "100")
        exact("speed", "1", "km/h", "m/h", "1000")
        exact("speed", "1", "m/h", "cm/h", "100")
        exact("speed", "1", "ft/s", "in/s", "12")
        exact("speed", "1", "ft/s", "m/s", "0.3048")
        exact("speed", "1", "Ma", "km/h", "1225.0584")
        exact("speed", "1", "c", "km/s", "299792.458")
        rounded("speed", "100", "km/h", "mph", "62.13711922")
        rounded("speed", "1", "mph", "ft/s", "1.466666667")

        exact("time", "1", "h", "min", "60")
        exact("time", "1", "min", "s", "60")
        exact("time", "1", "d", "h", "24")
        exact("time", "1", "wk", "d", "7")
        exact("time", "1", "wk", "h", "168")
        exact("time", "1", "y", "d", "365")
        exact("time", "1", "y (avg)", "d", "365.2425")
        exact("time", "1", "y (avg)", "mo", "12")
        exact("time", "1", "mo", "d", "30.436875")
        exact("time", "1", "s", "ms", "1000")
        exact("time", "1", "ms", "µs", "1000")
        exact("time", "1", "µs", "ns", "1000")

        exact("data", "1", "B", "b", "8")
        exact("data", "1", "kB", "B", "1000")
        exact("data", "1", "MB", "kB", "1000")
        exact("data", "1", "TB", "GB", "1000")
        exact("data", "1", "PB", "TB", "1000")
        exact("data", "1", "KiB", "B", "1024")
        exact("data", "1", "MiB", "KiB", "1024")
        exact("data", "1", "GiB", "B", "1073741824")
        exact("data", "1", "PiB", "TiB", "1024")
        exact("data", "1", "GB", "Mb", "8000")
        exact("data", "1", "Mb", "kB", "125")
        exact("data", "1", "Gb", "kb", "1000000")
        exact("data", "1", "Tb", "GB", "125")
        rounded("data", "1", "GB", "GiB", "0.9313225746")
        rounded("data", "1", "TiB", "GB", "1099.511628")

        exact("data-rate", "1", "B/s", "bit/s", "8")
        exact("data-rate", "1", "Mbit/s", "kB/s", "125")
        exact("data-rate", "100", "Mbit/s", "MB/s", "12.5")
        exact("data-rate", "1", "Gbit/s", "MB/s", "125")
        exact("data-rate", "1", "Tbit/s", "GB/s", "125")
        exact("data-rate", "1", "kbit/s", "bit/s", "1000")
        exact("data-rate", "1", "MiB/s", "Mbit/s", "8.388608")
        exact("data-rate", "1", "GiB/s", "MiB/s", "1024")
        exact("data-rate", "1", "MiB/s", "KiB/s", "1024")

        exact("power", "1", "hp(M)", "W", "735.49875")
        exact("power", "1", "hp(E)", "W", "746")
        exact("power", "1", "hp(S)", "W", "9809.5")
        exact("power", "1", "hp(I)", "ft·lbf/s", "550")
        exact("power", "1", "MW", "kW", "1000")
        exact("power", "1", "W", "mW", "1000")
        exact("power", "1", "GW", "MW", "1000")
        rounded("power", "1", "hp(I)", "W", "745.6998716")
        rounded("power", "1", "kW", "hp(M)", "1.359621617")
        rounded("power", "1", "BTU/h", "W", "0.2930710702")
        rounded("power", "1", "ft·lbf/s", "W", "1.355817948")

        exact("energy", "1", "kWh", "MJ", "3.6")
        exact("energy", "1", "Wh", "J", "3600")
        exact("energy", "1", "MWh", "kWh", "1000")
        exact("energy", "1", "GWh", "MWh", "1000")
        exact("energy", "1", "kcal", "kJ", "4.184")
        exact("energy", "1", "cal", "J", "4.184")
        exact("energy", "1", "GJ", "MJ", "1000")
        exact("energy", "1", "BTU", "J", "1055.05585262")
        exact("energy", "1", "eV", "J", "1.602176634e-19")
        exact("energy", "1", "GeV", "MeV", "1000")
        exact("energy", "1", "MeV", "keV", "1000")
        exact("energy", "1", "erg", "J", "0.0000001")
        rounded("energy", "1", "ft·lbf", "J", "1.355817948")
        rounded("energy", "1", "kWh", "kcal", "860.4206501")

        exact("pressure", "1", "bar", "kPa", "100")
        exact("pressure", "1", "mbar", "hPa", "1")
        exact("pressure", "1", "MPa", "bar", "10")
        exact("pressure", "1", "atm", "Pa", "101325")
        exact("pressure", "1", "atm", "Torr", "760")
        exact("pressure", "1", "atm", "bar", "1.01325")
        exact("pressure", "1", "at", "Pa", "98066.5")
        exact("pressure", "1", "mmHg", "Pa", "133.322387415")
        exact("pressure", "1", "inHg", "hPa", "33.86389")
        exact("pressure", "1", "mmH2O", "Pa", "9.80665")
        rounded("pressure", "1", "psi", "Pa", "6894.757293")
        rounded("pressure", "1", "bar", "psi", "14.50377377")
        rounded("pressure", "1", "atm", "mmHg", "759.9998917")

        exact("force", "1", "kgf", "N", "9.80665")
        exact("force", "1", "kN", "N", "1000")
        exact("force", "1", "MN", "kN", "1000")
        exact("force", "1", "N", "mN", "1000")
        exact("force", "1", "dyn", "N", "0.00001")
        exact("force", "1", "lbf", "N", "4.4482216152605")
        exact("force", "1", "pdl", "N", "0.138254954376")
        rounded("force", "1", "lbf", "pdl", "32.17404856")

        exact("angle", "180", "°", "gon", "200")
        exact("angle", "360", "°", "turn", "1")
        exact("angle", "1", "°", "arcmin", "60")
        exact("angle", "1", "°", "arcsec", "3600")
        exact("angle", "1", "rad", "mrad", "1000")
        rounded("angle", "180", "°", "rad", "3.141592654")
        rounded("angle", "1", "rad", "°", "57.29577951")
        rounded("angle", "1", "turn", "rad", "6.283185307")

        exact("frequency", "1", "Hz", "rpm", "60")
        exact("frequency", "1", "Hz", "°/s", "360")
        exact("frequency", "1", "rpm", "°/s", "6")
        exact("frequency", "1", "kHz", "Hz", "1000")
        exact("frequency", "1", "GHz", "MHz", "1000")
        exact("frequency", "1", "THz", "GHz", "1000")
        exact("frequency", "1", "Hz", "mHz", "1000")
        rounded("frequency", "1", "Hz", "rad/s", "6.283185307")

        exact("fuel", "5", "l/100km", "km/l", "20")
        exact("fuel", "20", "km/l", "l/100km", "5")
        rounded("fuel", "1", "l/100km", "mpg (US)", "235.2145833")
        rounded("fuel", "30", "mpg (US)", "l/100km", "7.840486111")
        rounded("fuel", "1", "l/100km", "mpg (UK)", "282.4809363")
        rounded("fuel", "30", "mpg (UK)", "mpg (US)", "24.98022554")
    }

    @Test
    fun builtInConvertersMatchPublishedValues() {
        val failures = rows.mapNotNull { row ->
            val result = builtIn(row.converter).convert(row.value, row.from, row.to)
            val matches = if (row.exact) result == rational(row.expected) else result.rounded() == row.expected
            if (matches) null else "${row.value} ${row.from} -> ${row.to}: expected ${row.expected}, got ${result.rounded(15)}"
        }
        assertTrue(failures.isEmpty(), failures.joinToString("\n", prefix = "\n"))
    }

    @Test
    fun everyBuiltInUnitHasAReferenceValue() {
        val covered = rows.flatMap { listOf(it.converter to it.from, it.converter to it.to) }.toSet()
        val missing = Catalog.converters.flatMap { (id, converter) -> converter.units.map { id to it.symbol } } - covered
        assertEquals(emptyList(), missing, "Units without a reference value")
    }

    @Test
    fun everyBuiltInConverterIsCovered() {
        assertEquals(Catalog.converters.keys, rows.map { it.converter }.toSet())
    }
}
