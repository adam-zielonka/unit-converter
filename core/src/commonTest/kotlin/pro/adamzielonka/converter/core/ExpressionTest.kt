package pro.adamzielonka.converter.core

import pro.adamzielonka.converter.core.expr.Expression
import pro.adamzielonka.converter.core.expr.FormulaError
import pro.adamzielonka.converter.core.expr.FormulaException
import pro.adamzielonka.converter.core.math.Mobius
import pro.adamzielonka.converter.core.math.Rational
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull

class ExpressionTest {

    private fun errorOf(block: () -> Any): FormulaError = assertFailsWith<FormulaException> { block() }.error

    @Test
    fun evaluatesConstantsWithUsualPrecedence() {
        assertEquals(Rational.of(7), Expression.constant("1 + 2 * 3"))
        assertEquals(Rational.of(9), Expression.constant("(1 + 2) * 3"))
        assertEquals(Rational.of(-1), Expression.constant("2 - 3"))
        assertEquals(Rational.of(1, 6), Expression.constant("1 / 2 / 3"))
        assertEquals(Rational.of(-8), Expression.constant("-2^3"))
        assertEquals(Rational.of(1, 1024), Expression.constant("2^-10"))
        assertEquals(Rational.of(64), Expression.constant("2^(2*3)"))
        assertEquals(Rational.of(5), Expression.constant("--5"))
    }

    @Test
    fun acceptsDecimalsExponentsAndTypographicOperators() {
        assertEquals(rational("0.003785411784"), Expression.constant("231 * 0.0254^3"))
        assertEquals(rational("0.5"), Expression.constant("0,5"))
        assertEquals(rational("0.00016"), Expression.constant("1.6e-4"))
        assertEquals(Rational.of(6), Expression.constant("2 × 3"))
        assertEquals(Rational.of(6), Expression.constant("2 · 3"))
        assertEquals(Rational.of(2), Expression.constant("6 ÷ 3"))
        assertEquals(Rational.of(-1), Expression.constant("2 − 3"))
    }

    @Test
    fun piCancelsExactly() {
        assertEquals(Rational.of(10, 9), Expression.constant("(pi / 180) / (π / 200)"))
        assertEquals("3.141592654", Expression.constant("pi").rounded())
    }

    @Test
    fun reportsWhatIsWrongWithAConstant() {
        assertEquals(FormulaError.Syntax, errorOf { Expression.constant("") })
        assertEquals(FormulaError.Syntax, errorOf { Expression.constant("1 +") })
        assertEquals(FormulaError.Syntax, errorOf { Expression.constant("(1 + 2") })
        assertEquals(FormulaError.Syntax, errorOf { Expression.constant("1 2") })
        assertEquals(FormulaError.Syntax, errorOf { Expression.constant("2 $ 3") })
        assertEquals(FormulaError.UnknownSymbol, errorOf { Expression.constant("2 * foo") })
        assertEquals(FormulaError.UnknownSymbol, errorOf { Expression.constant("x") })
        assertEquals(FormulaError.DivisionByZero, errorOf { Expression.constant("1 / 0") })
        assertEquals(FormulaError.DivisionByZero, errorOf { Expression.constant("1 / (2 - 2)") })
        assertEquals(FormulaError.DivisionByZero, errorOf { Expression.constant("0^-1") })
        assertEquals(FormulaError.ExponentNotInteger, errorOf { Expression.constant("2^0.5") })
        assertEquals(FormulaError.ExponentNotInteger, errorOf { Expression.constant("2^100000") })
    }

    @Test
    fun readsAFormulaInX() {
        val toBase = Expression.unitToBase("(x - 32) * 5/9", "°F", "°C")
        assertEquals(Rational.ZERO, toBase.apply(Rational.of(32)))
        assertEquals(Rational.of(100), toBase.apply(Rational.of(212)))
    }

    @Test
    fun readsAnEquationSolvedForEitherUnit() {
        val expected = Expression.unitToBase("(x - 32) * 5/9", "°F", "°C")
        assertEquals(expected, Expression.unitToBase("°C = (°F - 32) * 5/9", "°F", "°C"))
        assertEquals(expected, Expression.unitToBase("°F = °C * 9/5 + 32", "°F", "°C"))
        assertEquals(expected, Expression.unitToBase("°F = °C × 9/5 + 32", "°F", "°C"))
        assertEquals(expected, Expression.unitToBase("y = (x - 32) * 5/9", "°F", "°C"))
    }

    @Test
    fun unitSymbolsAreMatchedLiterally() {
        // The symbols contain an operator character and one is a prefix of the other.
        val toBase = Expression.unitToBase("l/100km = 100 / km/l", "km/l", "l/100km")
        assertEquals(Rational.of(5), toBase.apply(Rational.of(20)))
        assertEquals(Mobius.linear(Rational.of(1609344, 1000)), Expression.unitToBase("m = mi * 1609.344", "mi", "m"))
        assertEquals(Mobius.linear(Rational.of(1, 1000)), Expression.unitToBase("mm = m * 1000", "mm", "m"))
        assertEquals(Mobius.linear(Rational.of(1, 10000)), Expression.unitToBase("m² = cm² / 10000", "cm²", "m²"))
    }

    @Test
    fun aSymbolIsNotMatchedInsideALongerWord() {
        assertEquals(FormulaError.UnknownSymbol, errorOf { Expression.unitToBase("m = mpg * 2", "mi", "m") })
        // `p` must not swallow the first letter of `pi`.
        assertEquals(Mobius.linear(Expression.PI), Expression.unitToBase("pi * p", "p", "q"))
    }

    @Test
    fun reciprocalRelationsHaveAPole() {
        val toBase = Expression.unitToBase("235.215 / x", "mpg", "l/100km")
        assertNull(toBase.apply(Rational.ZERO))
        assertEquals(rational("23.5215"), toBase.apply(Rational.of(10)))
        assertEquals(Rational.of(10), toBase.inverse().apply(rational("23.5215")))
    }

    @Test
    fun commonFactorsCancel() {
        assertEquals(Mobius.linear(Rational.of(2)), Expression.unitToBase("x * x / x * 2", "u", "b"))
        assertEquals(
            Expression.unitToBase("x + 1", "u", "b"),
            Expression.unitToBase("(x^2 - 1) / (x - 1)", "u", "b"),
        )
    }

    @Test
    fun rejectsRelationsThatCannotBeUsed() {
        assertEquals(FormulaError.NotLinear, errorOf { Expression.unitToBase("x * x", "u", "b") })
        assertEquals(FormulaError.NotLinear, errorOf { Expression.unitToBase("1 / (x * x + 1)", "u", "b") })
        assertEquals(FormulaError.NotInvertible, errorOf { Expression.unitToBase("5", "u", "b") })
        assertEquals(FormulaError.NotInvertible, errorOf { Expression.unitToBase("x - x", "u", "b") })
        assertEquals(FormulaError.NotInvertible, errorOf { Expression.unitToBase("x * 0", "u", "b") })
        assertEquals(FormulaError.InvalidEquation, errorOf { Expression.unitToBase("K = u + 1", "u", "b") })
        assertEquals(FormulaError.InvalidEquation, errorOf { Expression.unitToBase("u + 1 = b", "u", "b") })
        assertEquals(FormulaError.InvalidEquation, errorOf { Expression.unitToBase("b = b + 1", "b", "b") })
        assertEquals(FormulaError.UnknownSymbol, errorOf { Expression.unitToBase("b = u + 1", "K", "b") })
        assertEquals(FormulaError.Syntax, errorOf { Expression.unitToBase("b = ", "u", "b") })
    }

    @Test
    fun mobiusInverseUndoesTheTransformation() {
        val toBase = Expression.unitToBase("(3 * x + 1) / (2 * x - 5)", "u", "b")
        for (value in listOf("0", "1", "-7.25", "1000000", "0.000001")) {
            val x = rational(value)
            assertEquals(x, toBase.inverse().apply(toBase.apply(x)!!))
        }
    }
}
