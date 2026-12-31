package pro.adamzielonka.converter.core.format

import pro.adamzielonka.converter.core.math.DecimalExpansion
import pro.adamzielonka.converter.core.math.Rational

/** A number prepared for the screen. */
data class FormattedNumber(
    /** Grouped digits with the user's decimal separator, e.g. `1 609,344` or `1,6×10⁻¹⁹`. */
    val text: String,
    /** The same value without grouping, in a form other apps can parse, e.g. `1609.344` or `1.6E-19`. */
    val plain: String,
    /** False when the shown digits are a rounded approximation. */
    val exact: Boolean,
)

data class NumberFormat(
    val significantDigits: Int = DEFAULT_SIGNIFICANT_DIGITS,
    val decimalSeparator: Char = '.',
    val grouping: Boolean = true,
) {
    fun format(value: Rational): FormattedNumber {
        val expansion = DecimalExpansion.of(value, significantDigits)
        val sign = if (expansion.negative) MINUS else ""
        val scientific = expansion.exponent > MAX_PLAIN_EXPONENT || expansion.exponent < MIN_PLAIN_EXPONENT
        return if (scientific) {
            val mantissa = expansion.digits.take(1) + expansion.digits.drop(1).let { if (it.isEmpty()) "" else ".$it" }
            FormattedNumber(
                text = sign + mantissa.replace('.', decimalSeparator) + "×10" + superscript(expansion.exponent),
                plain = (if (expansion.negative) "-" else "") + mantissa + "E" + expansion.exponent,
                exact = expansion.exact,
            )
        } else {
            val plain = plainDigits(expansion)
            FormattedNumber(
                text = sign + decorate(plain),
                plain = (if (expansion.negative) "-" else "") + plain,
                exact = expansion.exact,
            )
        }
    }

    /**
     * Formats text typed on the keypad. Unlike [format] it keeps what the user typed,
     * including a trailing separator and trailing zeros (`12.` and `12.50`).
     */
    fun formatInput(input: String): String {
        val negative = input.startsWith('-')
        val sign = if (negative) MINUS else ""
        return sign + decorate(input.removePrefix("-"))
    }

    private fun decorate(plain: String): String {
        val integerPart = plain.substringBefore('.')
        val grouped = if (grouping && integerPart.length > GROUP_THRESHOLD) {
            integerPart.reversed().chunked(GROUP_SIZE).joinToString(GROUP_SEPARATOR).reversed()
        } else {
            integerPart
        }
        return if ('.' in plain) grouped + decimalSeparator + plain.substringAfter('.') else grouped
    }

    private fun plainDigits(expansion: DecimalExpansion): String {
        val digits = expansion.digits
        val exponent = expansion.exponent
        return when {
            exponent < 0 -> "0." + "0".repeat(-exponent - 1) + digits
            digits.length <= exponent + 1 -> digits + "0".repeat(exponent + 1 - digits.length)
            else -> digits.take(exponent + 1) + "." + digits.drop(exponent + 1)
        }
    }

    private fun superscript(value: Int): String =
        value.toString().map { if (it == '-') '⁻' else SUPERSCRIPT_DIGITS[it - '0'] }.joinToString("")

    companion object {
        const val DEFAULT_SIGNIFICANT_DIGITS = 10
        val SIGNIFICANT_DIGITS_OPTIONS = listOf(6, 8, 10, 12, 15)

        /** Numbers from 10⁻⁷ up to (but excluding) 10¹⁵ are written out in full. */
        private const val MAX_PLAIN_EXPONENT = 14
        private const val MIN_PLAIN_EXPONENT = -7

        private const val GROUP_SIZE = 3
        private const val GROUP_THRESHOLD = 4
        private const val GROUP_SEPARATOR = "\u00A0"
        private const val MINUS = "\u2212"
        private const val SUPERSCRIPT_DIGITS = "⁰¹²³⁴⁵⁶⁷⁸⁹"
    }
}
