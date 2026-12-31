package pro.adamzielonka.converter.core

import pro.adamzielonka.converter.core.catalog.Catalog
import pro.adamzielonka.converter.core.format.NumberFormat
import pro.adamzielonka.converter.core.math.Rational
import pro.adamzielonka.converter.core.model.Converter
import pro.adamzielonka.converter.core.model.ConverterUnit

internal fun rational(text: String): Rational =
    Rational.parseDecimal(text) ?: error("Not a decimal: $text")

internal fun builtIn(id: String): Converter = Catalog.converters[id] ?: error("No built-in converter: $id")

internal fun Converter.unit(symbol: String): ConverterUnit =
    units.firstOrNull { it.symbol == symbol } ?: error("No unit $symbol in ${name.get("en")}; has ${units.map { it.symbol }}")

internal fun Converter.convert(value: String, from: String, to: String): Rational =
    convert(rational(value), unit(from), unit(to)) ?: error("$value $from in $to is undefined")

/** Plain text rounded to [digits] significant digits, e.g. `0.6213711922`. */
internal fun Rational.rounded(digits: Int = 10): String =
    NumberFormat(significantDigits = digits, grouping = false).format(this).plain
