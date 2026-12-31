package pro.adamzielonka.converter.core.math

import com.ionspin.kotlin.bignum.integer.BigInteger

/**
 * A rational rounded half-up to a number of significant digits:
 * `value ≈ ±0.d1d2d3… × 10^(exponent + 1)`, i.e. [digits] are the significant digits
 * without trailing zeros and [exponent] is the power of ten of the first one.
 */
data class DecimalExpansion(
    val negative: Boolean,
    val digits: String,
    val exponent: Int,
    /** False when digits were lost to rounding. */
    val exact: Boolean,
) {
    val isZero: Boolean get() = digits == "0"

    companion object {
        fun of(value: Rational, significantDigits: Int): DecimalExpansion {
            require(significantDigits >= 1)
            if (value.isZero) return DecimalExpansion(negative = false, digits = "0", exponent = 0, exact = true)

            val numerator = value.numerator.abs()
            val denominator = value.denominator
            // The digit counts place the leading digit within one position; the comparison settles it.
            var exponent = numerator.toString().length - denominator.toString().length
            if (compareWithPowerOfTen(numerator, denominator, exponent) < 0) exponent--

            val shift = significantDigits - 1 - exponent
            val scaledNumerator = if (shift >= 0) numerator * BigInteger.TEN.pow(shift) else numerator
            val scaledDenominator = if (shift >= 0) denominator else denominator * BigInteger.TEN.pow(-shift)
            var quotient = scaledNumerator / scaledDenominator
            val remainder = scaledNumerator % scaledDenominator
            val exact = remainder.isZero()
            if (remainder * BigInteger.fromInt(2) >= scaledDenominator) quotient += BigInteger.ONE

            var digits = quotient.toString()
            if (digits.length > significantDigits) {
                // Rounding carried into a new digit, e.g. 9.99 -> 10.0.
                digits = digits.dropLast(1)
                exponent++
            }
            digits = digits.trimEnd('0').ifEmpty { "0" }
            return DecimalExpansion(value.isNegative, digits, exponent, exact)
        }

        /** Compares `numerator / denominator` with `10^power`. */
        private fun compareWithPowerOfTen(numerator: BigInteger, denominator: BigInteger, power: Int): Int =
            if (power >= 0) {
                numerator.compareTo(denominator * BigInteger.TEN.pow(power))
            } else {
                (numerator * BigInteger.TEN.pow(-power)).compareTo(denominator)
            }
    }
}
