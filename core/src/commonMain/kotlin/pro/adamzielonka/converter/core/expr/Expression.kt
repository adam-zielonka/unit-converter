package pro.adamzielonka.converter.core.expr

import pro.adamzielonka.converter.core.math.Mobius
import pro.adamzielonka.converter.core.math.Rational
import pro.adamzielonka.converter.core.math.RationalFunction

enum class FormulaError {
    /** The text is not a well-formed expression. */
    Syntax,

    /** The expression uses a name that is neither the unit nor the base unit. */
    UnknownSymbol,

    /** The expression divides by zero. */
    DivisionByZero,

    /** An exponent is not a whole number. */
    ExponentNotInteger,

    /** A plain number was expected, but the expression depends on a unit. */
    NotConstant,

    /** The relation is more complex than `(a*x + b) / (c*x + d)`. */
    NotLinear,

    /** The relation does not depend on the unit, or cannot be reversed. */
    NotInvertible,

    /** The equation does not have the unit or the base unit alone on its left side. */
    InvalidEquation,
}

class FormulaException(val error: FormulaError, val position: Int = -1) :
    IllegalArgumentException("${error.name} at $position")

/**
 * Arithmetic over exact rationals: `+ - * / ^`, parentheses, decimal numbers, the constant `pi`
 * and the typographic operators `× · ÷ −`. Variables are matched literally, so unit symbols such
 * as `°C`, `m²` or `km/h` can be used as they are.
 */
object Expression {

    /** 50 significant digits; conversions that share the constant (° to gon) cancel it exactly. */
    val PI: Rational = Rational.parseDecimal("3.1415926535897932384626433832795028841971693993751")!!

    /** Evaluates an expression that must reduce to a number, e.g. `231 * 0.0254^3`. */
    fun constant(text: String): Rational =
        Parser(text, emptyList()).parse().constantOrNull() ?: throw FormulaException(FormulaError.NotConstant)

    /**
     * Reads how a unit relates to its base unit and returns the transformation from the unit to the base.
     *
     * Accepted forms, for unit `°F` and base `°C`:
     * - an expression in `x`, the value in the unit: `(x - 32) * 5/9`,
     * - an equation solved for the base unit: `°C = (°F - 32) * 5/9`,
     * - an equation solved for the unit: `°F = °C * 9/5 + 32`.
     */
    fun unitToBase(text: String, unitSymbol: String, baseSymbol: String?): Mobius {
        val equals = text.indexOf('=')
        if (equals < 0) return mobius(text, listOf(VARIABLE_X, unitSymbol))

        val left = text.substring(0, equals).trim()
        val right = text.substring(equals + 1)
        val solvedForBase = when (left) {
            unitSymbol -> false
            baseSymbol, VARIABLE_Y -> true
            else -> throw FormulaException(FormulaError.InvalidEquation, 0)
        }
        if (unitSymbol == baseSymbol) throw FormulaException(FormulaError.InvalidEquation, 0)
        return if (solvedForBase) {
            mobius(right, listOf(VARIABLE_X, unitSymbol))
        } else {
            mobius(right, listOfNotNull(VARIABLE_Y, baseSymbol)).inverse()
        }
    }

    private fun mobius(text: String, variables: List<String>): Mobius {
        val function = Parser(text, variables.filter { it.isNotEmpty() }).parse()
        val mobius = function.toMobiusOrNull() ?: throw FormulaException(FormulaError.NotLinear)
        if (!mobius.isInvertible) throw FormulaException(FormulaError.NotInvertible)
        return mobius
    }

    private const val VARIABLE_X = "x"
    private const val VARIABLE_Y = "y"
}

private class Parser(private val text: String, variables: List<String>) {
    private val variables = variables.distinct().sortedByDescending { it.length }
    private var position = 0

    fun parse(): RationalFunction {
        val result = try {
            expression()
        } catch (_: ArithmeticException) {
            throw FormulaException(FormulaError.DivisionByZero, position)
        }
        skipSpaces()
        if (position < text.length) fail(FormulaError.Syntax)
        return result
    }

    private fun expression(): RationalFunction {
        var result = term()
        while (true) {
            result = when {
                accept(PLUS) -> result + term()
                accept(MINUS) -> result - term()
                else -> return result
            }
        }
    }

    private fun term(): RationalFunction {
        var result = unary()
        while (true) {
            result = when {
                accept(TIMES) -> result * unary()
                accept(DIVIDE) -> result / unary()
                else -> return result
            }
        }
    }

    private fun unary(): RationalFunction = when {
        accept(MINUS) -> -unary()
        accept(PLUS) -> unary()
        else -> power()
    }

    private fun power(): RationalFunction {
        val base = primary()
        if (!accept("^")) return base
        val start = position
        val exponent = try {
            unary().constantOrNull()
        } catch (_: ArithmeticException) {
            throw FormulaException(FormulaError.DivisionByZero, position)
        }
        if (exponent == null || !exponent.isInteger) throw FormulaException(FormulaError.ExponentNotInteger, start)
        val value = exponent.numerator.toString().toIntOrNull()
        if (value == null || value !in -MAX_POWER..MAX_POWER) {
            throw FormulaException(FormulaError.ExponentNotInteger, start)
        }
        return base.pow(value)
    }

    private fun primary(): RationalFunction {
        skipSpaces()
        if (accept("(")) {
            val inner = expression()
            if (!accept(")")) fail(FormulaError.Syntax)
            return inner
        }
        variable()?.let { return RationalFunction.X }
        number()?.let { return RationalFunction.constant(it) }
        if (acceptWord("pi") || accept("π")) return RationalFunction.constant(Expression.PI)
        if (position < text.length && (text[position].isLetter() || text[position] == '°')) {
            fail(FormulaError.UnknownSymbol)
        }
        fail(FormulaError.Syntax)
    }

    /** A variable matches literally, but not as the beginning of a longer word (`m` inside `mpg`). */
    private fun variable(): String? {
        for (name in variables) {
            if (text.startsWith(name, position)) {
                val end = position + name.length
                val insideWord = name.last().isLetter() && end < text.length && text[end].isLetter()
                if (!insideWord) {
                    position = end
                    return name
                }
            }
        }
        return null
    }

    private fun number(): Rational? {
        val match = NUMBER.matchAt(text, position) ?: return null
        if (match.value.none { it.isDigit() }) return null
        position += match.value.length
        return Rational.parseDecimal(match.value.replace(',', '.')) ?: fail(FormulaError.Syntax)
    }

    private fun accept(symbols: String): Boolean {
        skipSpaces()
        if (position < text.length && text[position] in symbols) {
            position++
            return true
        }
        return false
    }

    private fun acceptWord(word: String): Boolean {
        if (!text.startsWith(word, position, ignoreCase = true)) return false
        val end = position + word.length
        if (end < text.length && text[end].isLetterOrDigit()) return false
        position = end
        return true
    }

    private fun skipSpaces() {
        while (position < text.length && text[position].isWhitespace()) position++
    }

    private fun fail(error: FormulaError): Nothing = throw FormulaException(error, position)

    private companion object {
        const val MAX_POWER = 999
        const val PLUS = "+"
        const val MINUS = "-−–"
        const val TIMES = "*×·⋅"
        const val DIVIDE = "/÷:"
        val NUMBER = Regex("""(?:\d+(?:[.,]\d*)?|[.,]\d+)(?:[eE][+-]?\d+)?""")
    }
}
