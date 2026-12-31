package pro.adamzielonka.converter.core.math

import com.ionspin.kotlin.bignum.integer.BigInteger

/**
 * An exact fraction of two arbitrary-precision integers, always kept in lowest terms
 * with a positive denominator.
 *
 * Every conversion in the app is computed on rationals, so `1 ft` is exactly `12 in`
 * and converting there and back always returns the value you started with.
 */
class Rational private constructor(
    val numerator: BigInteger,
    val denominator: BigInteger,
) : Comparable<Rational> {

    val isZero: Boolean get() = numerator.isZero()
    val isNegative: Boolean get() = numerator.signum() < 0
    val isInteger: Boolean get() = denominator == BigInteger.ONE

    operator fun plus(other: Rational): Rational =
        of(numerator * other.denominator + other.numerator * denominator, denominator * other.denominator)

    operator fun minus(other: Rational): Rational =
        of(numerator * other.denominator - other.numerator * denominator, denominator * other.denominator)

    operator fun times(other: Rational): Rational =
        of(numerator * other.numerator, denominator * other.denominator)

    /** @throws ArithmeticException when [other] is zero. */
    operator fun div(other: Rational): Rational {
        if (other.isZero) throw ArithmeticException("Division by zero")
        return of(numerator * other.denominator, denominator * other.numerator)
    }

    operator fun unaryMinus(): Rational = Rational(numerator.negate(), denominator)

    fun abs(): Rational = if (isNegative) -this else this

    /** @throws ArithmeticException for a negative power of zero. */
    fun pow(exponent: Int): Rational = when {
        exponent == 0 -> ONE
        exponent > 0 -> Rational(numerator.pow(exponent), denominator.pow(exponent))
        isZero -> throw ArithmeticException("Division by zero")
        else -> of(denominator.pow(-exponent), numerator.pow(-exponent))
    }

    override fun compareTo(other: Rational): Int =
        (numerator * other.denominator).compareTo(other.numerator * denominator)

    override fun equals(other: Any?): Boolean =
        other is Rational && numerator == other.numerator && denominator == other.denominator

    override fun hashCode(): Int = 31 * numerator.hashCode() + denominator.hashCode()

    override fun toString(): String = if (isInteger) numerator.toString() else "$numerator/$denominator"

    /** The shortest text the expression parser reads back as exactly this value: `12`, `0.3048` or `5/9`. */
    fun toExpressionString(): String {
        if (isInteger) return numerator.toString()
        var rest = denominator
        var twos = 0
        var fives = 0
        while ((rest % TWO).isZero()) { rest /= TWO; twos++ }
        while ((rest % FIVE).isZero()) { rest /= FIVE; fives++ }
        if (rest != BigInteger.ONE) return "$numerator/$denominator"
        val scale = maxOf(twos, fives)
        val digits = (numerator.abs() * BigInteger.TEN.pow(scale) / denominator).toString().padStart(scale + 1, '0')
        val sign = if (isNegative) "-" else ""
        return sign + digits.dropLast(scale) + "." + digits.takeLast(scale)
    }

    companion object {
        private val TWO = BigInteger.fromInt(2)
        private val FIVE = BigInteger.fromInt(5)

        val ZERO = Rational(BigInteger.ZERO, BigInteger.ONE)
        val ONE = Rational(BigInteger.ONE, BigInteger.ONE)

        /** @throws ArithmeticException when [denominator] is zero. */
        fun of(numerator: BigInteger, denominator: BigInteger): Rational {
            if (denominator.isZero()) throw ArithmeticException("Division by zero")
            if (numerator.isZero()) return ZERO
            val divisor = numerator.gcd(denominator).abs()
            val negative = (numerator.signum() < 0) != (denominator.signum() < 0)
            val reduced = numerator.abs() / divisor
            return Rational(if (negative) reduced.negate() else reduced, denominator.abs() / divisor)
        }

        fun of(value: BigInteger): Rational = Rational(value, BigInteger.ONE)

        fun of(value: Long): Rational = Rational(BigInteger.fromLong(value), BigInteger.ONE)

        fun of(numerator: Long, denominator: Long): Rational =
            of(BigInteger.fromLong(numerator), BigInteger.fromLong(denominator))

        /**
         * Reads a decimal literal such as `-12.5`, `.5`, `3.` or `1.6e-19` exactly.
         * Returns null for anything else, including an empty string.
         */
        fun parseDecimal(text: String): Rational? {
            val match = DECIMAL.matchEntire(text.trim()) ?: return null
            val (sign, integerPart, fractionA, fractionB, exponentText) = match.destructured
            val fraction = fractionA.ifEmpty { fractionB }
            if (integerPart.isEmpty() && fraction.isEmpty()) return null
            val exponent = exponentText.ifEmpty { "0" }.toIntOrNull() ?: return null
            if (exponent !in -MAX_EXPONENT..MAX_EXPONENT) return null
            val digits = BigInteger.parseString((integerPart + fraction).ifEmpty { "0" })
            val scale = exponent - fraction.length
            val magnitude = if (scale >= 0) {
                of(digits * BigInteger.TEN.pow(scale))
            } else {
                of(digits, BigInteger.TEN.pow(-scale))
            }
            return if (sign == "-") -magnitude else magnitude
        }

        private const val MAX_EXPONENT = 9999
        private val DECIMAL = Regex("""([+-]?)(\d*)(?:\.(\d*)|,(\d*))?(?:[eE]([+-]?\d+))?""")
    }
}
