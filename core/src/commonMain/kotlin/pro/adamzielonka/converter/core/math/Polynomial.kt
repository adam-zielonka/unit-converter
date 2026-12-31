package pro.adamzielonka.converter.core.math

/** A polynomial with rational coefficients; `coefficients[i]` multiplies `x^i`. Trailing zeros are trimmed. */
internal class Polynomial private constructor(val coefficients: List<Rational>) {

    val isZero: Boolean get() = coefficients.isEmpty()
    val degree: Int get() = coefficients.size - 1
    val leading: Rational get() = coefficients.last()

    operator fun get(power: Int): Rational = coefficients.getOrElse(power) { Rational.ZERO }

    operator fun plus(other: Polynomial): Polynomial =
        of(List(maxOf(coefficients.size, other.coefficients.size)) { this[it] + other[it] })

    operator fun minus(other: Polynomial): Polynomial =
        of(List(maxOf(coefficients.size, other.coefficients.size)) { this[it] - other[it] })

    operator fun times(other: Polynomial): Polynomial {
        if (isZero || other.isZero) return ZERO
        val result = MutableList(coefficients.size + other.coefficients.size - 1) { Rational.ZERO }
        for (i in coefficients.indices) {
            for (j in other.coefficients.indices) {
                result[i + j] = result[i + j] + coefficients[i] * other.coefficients[j]
            }
        }
        return of(result)
    }

    operator fun times(scalar: Rational): Polynomial = of(coefficients.map { it * scalar })

    /** Polynomial long division; returns quotient and remainder. */
    fun divMod(divisor: Polynomial): Pair<Polynomial, Polynomial> {
        if (divisor.isZero) throw ArithmeticException("Division by zero")
        var remainder = this
        val quotient = MutableList(maxOf(degree - divisor.degree + 1, 0)) { Rational.ZERO }
        while (!remainder.isZero && remainder.degree >= divisor.degree) {
            val shift = remainder.degree - divisor.degree
            val factor = remainder.leading / divisor.leading
            quotient[shift] = factor
            remainder -= divisor * monomial(factor, shift)
        }
        return of(quotient) to remainder
    }

    companion object {
        val ZERO = Polynomial(emptyList())
        val ONE = constant(Rational.ONE)
        val X = Polynomial(listOf(Rational.ZERO, Rational.ONE))

        fun of(coefficients: List<Rational>): Polynomial = Polynomial(coefficients.dropLastWhile { it.isZero })

        fun constant(value: Rational): Polynomial = of(listOf(value))

        fun monomial(coefficient: Rational, power: Int): Polynomial =
            of(List(power) { Rational.ZERO } + coefficient)

        fun gcd(first: Polynomial, second: Polynomial): Polynomial {
            var a = first
            var b = second
            while (!b.isZero) {
                val remainder = a.divMod(b).second
                a = b
                b = remainder
            }
            return if (a.isZero) ONE else a * (Rational.ONE / a.leading)
        }
    }
}

/** A quotient of two polynomials, reduced so that common factors cancel and the denominator is monic. */
internal class RationalFunction private constructor(val numerator: Polynomial, val denominator: Polynomial) {

    val isConstant: Boolean get() = numerator.degree <= 0 && denominator.degree == 0

    operator fun plus(other: RationalFunction) =
        of(numerator * other.denominator + other.numerator * denominator, denominator * other.denominator)

    operator fun minus(other: RationalFunction) =
        of(numerator * other.denominator - other.numerator * denominator, denominator * other.denominator)

    operator fun times(other: RationalFunction) = of(numerator * other.numerator, denominator * other.denominator)

    operator fun div(other: RationalFunction) = of(numerator * other.denominator, denominator * other.numerator)

    operator fun unaryMinus() = RationalFunction(numerator * -Rational.ONE, denominator)

    fun pow(exponent: Int): RationalFunction {
        var result = ONE
        repeat(kotlin.math.abs(exponent)) { result *= this }
        return if (exponent < 0) ONE / result else result
    }

    /** The constant value, or null when the function depends on `x`. */
    fun constantOrNull(): Rational? = if (isConstant) numerator[0] / denominator[0] else null

    /** The function as `(a*x + b) / (c*x + d)`, or null when either side has a higher degree. */
    fun toMobiusOrNull(): Mobius? {
        if (numerator.degree > 1 || denominator.degree > 1) return null
        return Mobius.of(numerator[1], numerator[0], denominator[1], denominator[0])
    }

    companion object {
        val ONE = RationalFunction(Polynomial.ONE, Polynomial.ONE)
        val X = RationalFunction(Polynomial.X, Polynomial.ONE)

        fun constant(value: Rational) = RationalFunction(Polynomial.constant(value), Polynomial.ONE)

        fun of(numerator: Polynomial, denominator: Polynomial): RationalFunction {
            if (denominator.isZero) throw ArithmeticException("Division by zero")
            if (numerator.isZero) return RationalFunction(Polynomial.ZERO, Polynomial.ONE)
            val common = Polynomial.gcd(numerator, denominator)
            val reducedNumerator = numerator.divMod(common).first
            val reducedDenominator = denominator.divMod(common).first
            val scale = Rational.ONE / reducedDenominator.leading
            return RationalFunction(reducedNumerator * scale, reducedDenominator * scale)
        }
    }
}
