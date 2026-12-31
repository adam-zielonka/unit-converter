package pro.adamzielonka.converter.core.input

import pro.adamzielonka.converter.core.math.Rational

/**
 * The text edited with the keypad, always in a canonical form: an optional `-`, digits and
 * at most one `.`, never empty and without redundant leading zeros (`0`, `-0.5`, `12.`).
 *
 * Editing works on the text itself, so no typed digit is ever lost to a numeric round trip.
 */
data class NumberInput(val text: String = ZERO) {

    val value: Rational get() = Rational.parseDecimal(text) ?: Rational.ZERO

    private val isNegative: Boolean get() = text.startsWith('-')
    private val unsigned: String get() = text.removePrefix("-")
    private val digitCount: Int get() = unsigned.count { it.isDigit() }

    fun appendDigit(digit: Char): NumberInput {
        require(digit in '0'..'9')
        if (digitCount >= MAX_DIGITS) return this
        return if (unsigned == ZERO) withUnsigned(digit.toString()) else copy(text = text + digit)
    }

    fun appendSeparator(): NumberInput =
        if ('.' in text || digitCount >= MAX_DIGITS) this else copy(text = "$text.")

    fun toggleSign(): NumberInput = if (isNegative) copy(text = unsigned) else copy(text = "-$text")

    fun backspace(): NumberInput {
        val shortened = unsigned.dropLast(1)
        // Removing the last digit also removes the sign: "-5" becomes "0", not "-0".
        return if (shortened.isEmpty()) NumberInput() else withUnsigned(shortened)
    }

    fun clear(): NumberInput = NumberInput()

    private fun withUnsigned(unsigned: String) = copy(text = if (isNegative) "-$unsigned" else unsigned)

    companion object {
        const val MAX_DIGITS = 15
        private const val ZERO = "0"

        /**
         * Reads pasted or stored text. Spaces are ignored, both `.` and `,` work as the decimal
         * separator (when both appear, the last one is the decimal separator) and an exponent is
         * expanded. Returns null when the text is not a number or does not fit [MAX_DIGITS].
         */
        fun parse(raw: String): NumberInput? {
            var text = raw.filterNot { it.isWhitespace() || it == '\u00A0' || it == '\u202F' || it == '\'' }
                .replace('\u2212', '-')
            if (text.isEmpty()) return null
            val lastSeparator = maxOf(text.lastIndexOf('.'), text.lastIndexOf(','))
            if (lastSeparator >= 0) {
                val head = text.substring(0, lastSeparator).filterNot { it == '.' || it == ',' }
                text = head + "." + text.substring(lastSeparator + 1)
            }
            val value = Rational.parseDecimal(text) ?: return null
            val canonical = if ('e' in text || 'E' in text) {
                val expanded = value.toExpressionString()
                if ('/' in expanded) return null
                expanded
            } else {
                val negative = text.startsWith('-')
                val unsigned = text.removePrefix("-").removePrefix("+")
                val integerPart = unsigned.substringBefore('.').trimStart('0').ifEmpty { ZERO }
                val body = if ('.' in unsigned) integerPart + "." + unsigned.substringAfter('.') else integerPart
                if (negative) "-$body" else body
            }
            val input = NumberInput(canonical)
            return if (input.digitCount <= MAX_DIGITS) input else null
        }
    }
}
