package pro.adamzielonka.converter.core

import pro.adamzielonka.converter.core.math.DecimalExpansion
import pro.adamzielonka.converter.core.math.Rational
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.test.assertTrue

class RationalTest {

    @Test
    fun fractionsAreKeptInLowestTermsWithPositiveDenominator() {
        assertEquals("1/2", Rational.of(2, 4).toString())
        assertEquals("-1/2", Rational.of(2, -4).toString())
        assertEquals("1/2", Rational.of(-2, -4).toString())
        assertEquals("3", Rational.of(6, 2).toString())
        assertEquals(Rational.ZERO, Rational.of(0, -7))
    }

    @Test
    fun arithmeticIsExact() {
        val tenth = rational("0.1")
        val fifth = rational("0.2")
        // The classic double failure: 0.1 + 0.2 != 0.3.
        assertEquals(rational("0.3"), tenth + fifth)
        assertEquals(rational("-0.1"), tenth - fifth)
        assertEquals(rational("0.02"), tenth * fifth)
        assertEquals(rational("0.5"), tenth / fifth)
        assertEquals(Rational.of(1, 3) * Rational.of(3), Rational.ONE)
    }

    @Test
    fun divisionByZeroThrows() {
        assertFailsWith<ArithmeticException> { Rational.ONE / Rational.ZERO }
        assertFailsWith<ArithmeticException> { Rational.of(1, 0) }
        assertFailsWith<ArithmeticException> { Rational.ZERO.pow(-1) }
    }

    @Test
    fun powersWithNegativeExponentsInvert() {
        assertEquals(Rational.of(1024), Rational.of(2).pow(10))
        assertEquals(Rational.of(1, 1000), Rational.of(10).pow(-3))
        assertEquals(Rational.of(9, 4), Rational.of(-2, 3).pow(-2))
        assertEquals(Rational.ONE, Rational.of(5).pow(0))
    }

    @Test
    fun comparesByValue() {
        assertTrue(Rational.of(1, 3) < Rational.of(1, 2))
        assertTrue(Rational.of(-1, 2) < Rational.of(-1, 3))
        assertEquals(0, Rational.of(2, 4).compareTo(Rational.of(1, 2)))
        assertEquals(Rational.of(2, 4).hashCode(), Rational.of(1, 2).hashCode())
    }

    @Test
    fun parsesDecimalLiterals() {
        assertEquals(Rational.of(-25, 2), Rational.parseDecimal("-12.5"))
        assertEquals(Rational.of(1, 2), Rational.parseDecimal(".5"))
        assertEquals(Rational.of(3), Rational.parseDecimal("3."))
        assertEquals(Rational.of(3), Rational.parseDecimal("+3"))
        assertEquals(Rational.of(1500), Rational.parseDecimal("1.5e3"))
        assertEquals(Rational.of(1, 1000), Rational.parseDecimal("1E-3"))
        assertEquals(Rational.of(1, 2), Rational.parseDecimal("0,5"))
        assertEquals(Rational.of(7), Rational.parseDecimal("  7 "))
    }

    @Test
    fun rejectsWhatIsNotADecimalLiteral() {
        for (text in listOf("", "-", ".", "abc", "1.2.3", "1e", "--1", "1 2", "NaN", "Infinity", "1e99999")) {
            assertNull(Rational.parseDecimal(text), "'$text' should be rejected")
        }
    }

    @Test
    fun expressionStringRoundTrips() {
        for (text in listOf("12", "-7", "0.3048", "-273.15", "0.000001", "100000", "5/9", "-2/3", "1/3600")) {
            assertEquals(text, pro.adamzielonka.converter.core.expr.Expression.constant(text).toExpressionString())
        }
    }

    @Test
    fun decimalExpansionRoundsHalfUp() {
        assertEquals(DecimalExpansion(false, "333", -1, exact = false), DecimalExpansion.of(Rational.of(1, 3), 3))
        assertEquals(DecimalExpansion(false, "667", -1, exact = false), DecimalExpansion.of(Rational.of(2, 3), 3))
        assertEquals(DecimalExpansion(true, "125", 1, exact = true), DecimalExpansion.of(rational("-12.5"), 5))
        assertEquals(DecimalExpansion(false, "13", 1, exact = false), DecimalExpansion.of(rational("12.5"), 2))
        assertEquals(DecimalExpansion(false, "0", 0, exact = true), DecimalExpansion.of(Rational.ZERO, 5))
    }

    @Test
    fun decimalExpansionCarriesIntoANewDigit() {
        assertEquals(DecimalExpansion(false, "1", 1, exact = false), DecimalExpansion.of(rational("9.999"), 3))
        assertEquals(DecimalExpansion(false, "1", 0, exact = false), DecimalExpansion.of(rational("0.9999"), 2))
        assertEquals(DecimalExpansion(false, "1", 3, exact = true), DecimalExpansion.of(rational("1000"), 3))
    }

    @Test
    fun decimalExpansionFindsTheLeadingDigitAtPowersOfTen() {
        for (power in -30..30) {
            val value = Rational.of(10).pow(power)
            assertEquals(DecimalExpansion(false, "1", power, exact = true), DecimalExpansion.of(value, 10), "10^$power")
            val below = value - Rational.of(10).pow(power - 20)
            assertEquals(power - 1, DecimalExpansion.of(below, 25).exponent, "just below 10^$power")
        }
    }
}
