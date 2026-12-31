package pro.adamzielonka.converter.core.math

/**
 * The transformation `x -> (a*x + b) / (c*x + d)`.
 *
 * It covers every relation a unit can have to its base unit: a plain factor (`ft -> m`),
 * a shifted scale (`°F -> °C`) and a reciprocal (`mpg -> l/100km`). Such transformations
 * compose and invert exactly, which is what keeps conversions free of rounding drift.
 *
 * The coefficients are scaled to a canonical form, so equal transformations are equal objects.
 */
class Mobius private constructor(val a: Rational, val b: Rational, val c: Rational, val d: Rational) {

    val isInvertible: Boolean get() = !(a * d - b * c).isZero

    /** True when this is `x -> a*x` with a non-zero factor. */
    val isLinear: Boolean get() = b.isZero && c.isZero && !a.isZero

    /** The factor of a [isLinear] transformation. */
    val factor: Rational get() = a / d

    /** Returns null at the pole of the transformation, e.g. for 0 mpg in l/100 km. */
    fun apply(x: Rational): Rational? {
        val denominator = c * x + d
        return if (denominator.isZero) null else (a * x + b) / denominator
    }

    fun inverse(): Mobius = of(d, -b, -c, a)

    /** The transformation that applies this one first and [next] to its result. */
    fun then(next: Mobius): Mobius = of(
        next.a * a + next.b * c,
        next.a * b + next.b * d,
        next.c * a + next.d * c,
        next.c * b + next.d * d,
    )

    override fun equals(other: Any?): Boolean =
        other is Mobius && a == other.a && b == other.b && c == other.c && d == other.d

    override fun hashCode(): Int = ((a.hashCode() * 31 + b.hashCode()) * 31 + c.hashCode()) * 31 + d.hashCode()

    override fun toString(): String = "($a*x + $b) / ($c*x + $d)"

    companion object {
        val IDENTITY = of(Rational.ONE, Rational.ZERO, Rational.ZERO, Rational.ONE)

        /** @throws ArithmeticException when the denominator `c*x + d` is zero everywhere. */
        fun of(a: Rational, b: Rational, c: Rational, d: Rational): Mobius {
            val scale = if (!d.isZero) d else c
            if (scale.isZero) throw ArithmeticException("Division by zero")
            return Mobius(a / scale, b / scale, c / scale, d / scale)
        }

        fun linear(factor: Rational) = of(factor, Rational.ZERO, Rational.ZERO, Rational.ONE)
    }
}
