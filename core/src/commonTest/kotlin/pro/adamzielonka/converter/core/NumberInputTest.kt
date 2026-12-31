package pro.adamzielonka.converter.core

import pro.adamzielonka.converter.core.input.NumberInput
import pro.adamzielonka.converter.core.math.Rational
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class NumberInputTest {

    private fun typed(keys: String): NumberInput = keys.fold(NumberInput()) { input, key ->
        when (key) {
            '.' -> input.appendSeparator()
            '±' -> input.toggleSign()
            '<' -> input.backspace()
            'C' -> input.clear()
            else -> input.appendDigit(key)
        }
    }

    @Test
    fun startsAtZero() {
        assertEquals("0", NumberInput().text)
        assertEquals(Rational.ZERO, NumberInput().value)
    }

    @Test
    fun digitsReplaceTheInitialZero() {
        assertEquals("5", typed("5").text)
        assertEquals("0", typed("000").text)
        assertEquals("507", typed("0507").text)
    }

    @Test
    fun separatorCanBeTypedOnce() {
        assertEquals("0.", typed(".").text)
        assertEquals("0.5", typed(".5").text)
        assertEquals("12.34", typed("12.3.4.").text)
        assertEquals("0.05", typed("0.05").text)
    }

    @Test
    fun trailingZerosAfterTheSeparatorAreKept() {
        assertEquals("1.500", typed("1.500").text)
        assertEquals(rational("1.5"), typed("1.500").value)
    }

    @Test
    fun signTogglesWithoutTouchingTheDigits() {
        // In 1.x the sign change went through a double and dropped a pending separator.
        assertEquals("-12.", typed("12.±").text)
        assertEquals("12.", typed("12.±±").text)
        assertEquals("-0", typed("±").text)
        assertEquals("-5", typed("±5").text)
        assertEquals("-0.5", typed("±.5").text)
        assertEquals("-123456789012345", typed("123456789012345±").text)
    }

    @Test
    fun backspaceRemovesOneCharacter() {
        assertEquals("12", typed("123<").text)
        assertEquals("12", typed("12.<").text)
        assertEquals("0", typed("1<").text)
        assertEquals("0", typed("<").text)
        assertEquals("0", typed("±5<").text)
        assertEquals("-1", typed("±12<").text)
    }

    @Test
    fun clearResets() {
        assertEquals(NumberInput(), typed("±12.5C"))
    }

    @Test
    fun stopsAtTheDigitLimit() {
        val full = typed("1".repeat(NumberInput.MAX_DIGITS + 5))
        assertEquals("1".repeat(NumberInput.MAX_DIGITS), full.text)
        assertEquals(full, full.appendSeparator())
        val fraction = typed("0." + "1".repeat(NumberInput.MAX_DIGITS + 5))
        assertEquals("0." + "1".repeat(NumberInput.MAX_DIGITS - 1), fraction.text)
    }

    @Test
    fun valueIsExact() {
        assertEquals(Rational.of(1, 10), typed("0.1").value)
        assertEquals(rational("123456789012345"), typed("123456789012345").value)
        assertEquals(Rational.ZERO, typed("±").value)
        assertEquals(Rational.of(12), typed("12.").value)
    }

    @Test
    fun parsesPastedNumbers() {
        assertEquals("1234.5", NumberInput.parse("1 234,5")?.text)
        assertEquals("1234.5", NumberInput.parse("1,234.5")?.text)
        assertEquals("1234.5", NumberInput.parse("1.234,5")?.text)
        assertEquals("-40", NumberInput.parse("\u221240")?.text)
        assertEquals("7", NumberInput.parse("007")?.text)
        assertEquals("0.50", NumberInput.parse(".50")?.text)
        assertEquals("1500", NumberInput.parse("1.5e3")?.text)
        assertEquals("0.0015", NumberInput.parse("1.5E-3")?.text)
        assertEquals("12", NumberInput.parse("+12")?.text)
    }

    @Test
    fun rejectsPastedTextThatIsNotANumberOrIsTooLong() {
        assertNull(NumberInput.parse(""))
        assertNull(NumberInput.parse("abc"))
        assertNull(NumberInput.parse("12 km"))
        assertNull(NumberInput.parse("1".repeat(NumberInput.MAX_DIGITS + 1)))
        assertNull(NumberInput.parse("1e40"))
    }
}
