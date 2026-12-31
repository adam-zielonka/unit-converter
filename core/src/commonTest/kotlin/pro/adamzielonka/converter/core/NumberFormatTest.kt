package pro.adamzielonka.converter.core

import pro.adamzielonka.converter.core.format.NumberFormat
import pro.adamzielonka.converter.core.math.Rational
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NumberFormatTest {

    private val plain = NumberFormat(grouping = false)

    @Test
    fun exactValuesAreShownInFullAndMarkedExact() {
        val formatted = plain.format(rational("1609.344"))
        assertEquals("1609.344", formatted.text)
        assertEquals("1609.344", formatted.plain)
        assertTrue(formatted.exact)
    }

    @Test
    fun roundedValuesAreMarkedAsApproximate() {
        val formatted = plain.format(Rational.of(1, 3))
        assertEquals("0.3333333333", formatted.text)
        assertFalse(formatted.exact)
    }

    @Test
    fun respectsTheNumberOfSignificantDigits() {
        val value = Rational.of(2, 3)
        assertEquals("0.666667", NumberFormat(6, grouping = false).format(value).text)
        assertEquals("0.666666666666667", NumberFormat(15, grouping = false).format(value).text)
        assertEquals("123500", NumberFormat(4, grouping = false).format(rational("123456")).text)
    }

    @Test
    fun usesTheChosenDecimalSeparator() {
        val comma = NumberFormat(decimalSeparator = ',', grouping = false)
        assertEquals("2,54", comma.format(rational("2.54")).text)
        // The copyable text always uses a dot so other apps can read it.
        assertEquals("2.54", comma.format(rational("2.54")).plain)
        assertEquals("1,5×10¹⁵", comma.format(rational("1.5e15")).text)
    }

    @Test
    fun groupsLongIntegerParts() {
        val grouped = NumberFormat(significantDigits = 15)
        assertEquals("1\u00A0234\u00A0567.891", grouped.format(rational("1234567.891")).text)
        assertEquals("12\u00A0345", grouped.format(rational("12345")).text)
        // Four digits are easier to read without a gap.
        assertEquals("1234", grouped.format(rational("1234")).text)
        assertEquals("0.000123456", grouped.format(rational("0.000123456")).text)
        assertEquals("1234567.891", grouped.format(rational("1234567.891")).plain)
    }

    @Test
    fun negativeNumbersUseATypographicMinus() {
        assertEquals("\u221240", plain.format(rational("-40")).text)
        assertEquals("-40", plain.format(rational("-40")).plain)
        assertEquals("0", plain.format(Rational.ZERO).text)
    }

    @Test
    fun veryLargeAndVerySmallNumbersUseScientificNotation() {
        assertEquals("100000000000000", plain.format(rational("1e14")).text)
        assertEquals("1×10¹⁵", plain.format(rational("1e15")).text)
        assertEquals("1E15", plain.format(rational("1e15")).plain)
        assertEquals("0.0000001", plain.format(rational("1e-7")).text)
        assertEquals("1×10⁻⁸", plain.format(rational("1e-8")).text)
        assertEquals("1.602176634×10⁻¹⁹", plain.format(rational("1.602176634e-19")).text)
        assertEquals("1.602176634E-19", plain.format(rational("1.602176634e-19")).plain)
        assertEquals("\u22122.5×10²⁰", plain.format(rational("-2.5e20")).text)
    }

    @Test
    fun plainTextParsesBackToTheShownValue() {
        for (text in listOf("0", "-12.5", "1609.344", "1E15", "1.602176634E-19", "0.0000001")) {
            assertEquals(text, plain.format(rational(text)).plain)
        }
    }

    @Test
    fun typedTextKeepsTrailingZerosAndSeparator() {
        val format = NumberFormat(decimalSeparator = ',')
        assertEquals("12,", format.formatInput("12."))
        assertEquals("12,50", format.formatInput("12.50"))
        assertEquals("\u22120", format.formatInput("-0"))
        assertEquals("1\u00A0234\u00A0567,0", format.formatInput("1234567.0"))
        assertEquals("0,000", format.formatInput("0.000"))
    }

    @Test
    fun resultsThatFloatingPointGetsWrongAreExact() {
        // What Unit Converter 1.x printed: 12.000000000000002, 1.0000000000000002, 1000.0000000000001.
        val max = NumberFormat(significantDigits = 30, grouping = false)
        assertEquals("12", max.format(rational("0.3048") / rational("0.0254")).text)
        assertEquals("1", max.format(Rational.of(3) * rational("0.3048") / rational("0.9144")).text)
        assertEquals("1000", max.format(rational("0.001") / rational("0.000001")).text)
    }
}
