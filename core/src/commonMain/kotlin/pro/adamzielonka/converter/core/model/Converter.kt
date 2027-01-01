package pro.adamzielonka.converter.core.model

import pro.adamzielonka.converter.core.expr.Expression
import pro.adamzielonka.converter.core.expr.FormulaError
import pro.adamzielonka.converter.core.expr.FormulaException
import pro.adamzielonka.converter.core.math.Mobius
import pro.adamzielonka.converter.core.math.Rational

/** A unit ready for conversion, after prefixes were expanded and formulas parsed. */
class ConverterUnit(
    val symbol: String,
    val name: LocalizedText,
    /** Maps a value in this unit to the base unit. */
    val toBase: Mobius,
    /** Index of the [UnitDefinition] this unit comes from. */
    val definitionIndex: Int,
    /** Symbol of the prefix that produced this unit, or null for the unit as defined. */
    val prefix: String?,
) {
    val fromBase: Mobius = toBase.inverse()
}

/** A validated converter: every unit has a unique symbol and an invertible relation to the base unit. */
class Converter internal constructor(
    val definition: ConverterDefinition,
    val units: List<ConverterUnit>,
    val baseSymbol: String?,
    val defaultFrom: Int,
    val defaultTo: Int,
) {
    val name: LocalizedText get() = definition.name

    fun indexOf(symbol: String): Int = units.indexOfFirst { it.symbol == symbol }

    /**
     * Returns null where the conversion divides by zero, e.g. 0 mpg in l/100 km; the interface shows it as infinity.
     *
     * The two relations are combined before the value is applied, so a value that is undefined
     * only in the base unit still converts: 0 km/l is 0 mpg although neither has a value in l/100 km.
     */
    fun convert(value: Rational, from: ConverterUnit, to: ConverterUnit): Rational? =
        if (from === to) value else from.toBase.then(to.fromBase).apply(value)

    companion object {
        /** @throws ConverterFormatException listing everything that is wrong with the definition. */
        fun of(definition: ConverterDefinition): Converter = ConverterResolver(definition).resolve()

        fun ofOrNull(definition: ConverterDefinition): Converter? = try {
            of(definition)
        } catch (_: ConverterFormatException) {
            null
        }
    }
}

sealed interface ConverterIssue {
    /** The converter has no units. */
    data object NoUnits : ConverterIssue

    /** A unit has no symbol. */
    data class EmptySymbol(val unitIndex: Int) : ConverterIssue

    /** Two units, possibly after adding prefixes, share a symbol. */
    data class DuplicateSymbol(val symbol: String) : ConverterIssue

    /** A unit has both `factor` and `formula`. */
    data class FactorAndFormula(val symbol: String) : ConverterIssue

    data class InvalidFactor(val symbol: String, val error: FormulaError) : ConverterIssue

    data class InvalidFormula(val symbol: String, val error: FormulaError) : ConverterIssue

    /** A prefix is written as a bare symbol but is not a standard SI or binary prefix. */
    data class UnknownPrefix(val symbol: String, val prefix: String) : ConverterIssue

    data class InvalidPrefixFactor(val symbol: String, val prefix: String, val error: FormulaError) : ConverterIssue

    /** `prefixPower` is outside 1..9. */
    data class InvalidPrefixPower(val symbol: String) : ConverterIssue
}

class ConverterFormatException(val issues: List<ConverterIssue>) :
    IllegalArgumentException("Invalid converter: " + issues.joinToString())

private class ConverterResolver(private val definition: ConverterDefinition) {
    private val issues = mutableListOf<ConverterIssue>()

    private val baseSymbol: String? = definition.baseSymbol

    fun resolve(): Converter {
        if (definition.units.isEmpty()) issues += ConverterIssue.NoUnits

        val natural = definition.units.flatMapIndexed { index, unit -> expand(index, unit) }
        natural.groupBy { it.symbol }.filterValues { it.size > 1 }.keys.forEach {
            issues += ConverterIssue.DuplicateSymbol(it)
        }
        if (issues.isNotEmpty()) throw ConverterFormatException(issues.distinct())

        val bySymbol = natural.associateBy { it.symbol }
        val listed = definition.order.distinct().mapNotNull { bySymbol[it] }
        val units = listed + natural.filterNot { it in listed }

        val from = definition.defaults.getOrNull(0)?.let { symbol -> units.indexOfFirst { it.symbol == symbol } } ?: -1
        val to = definition.defaults.getOrNull(1)?.let { symbol -> units.indexOfFirst { it.symbol == symbol } } ?: -1
        val defaultFrom = if (from >= 0) from else 0
        val defaultTo = when {
            to >= 0 -> to
            units.size > 1 -> if (defaultFrom == 0) 1 else 0
            else -> 0
        }
        return Converter(definition, units, baseSymbol, defaultFrom, defaultTo)
    }

    private fun expand(index: Int, unit: UnitDefinition): List<ConverterUnit> {
        val symbol = unit.symbol.trim()
        if (symbol.isEmpty()) {
            issues += ConverterIssue.EmptySymbol(index)
            return emptyList()
        }
        if (unit.prefixPower !in 1..MAX_PREFIX_POWER) issues += ConverterIssue.InvalidPrefixPower(symbol)
        val toBase = toBase(symbol, unit) ?: return emptyList()
        val result = mutableListOf(ConverterUnit(symbol, unit.name.map { _, text -> withPrefix(text, "") }, toBase, index, null))

        for (prefix in unit.prefixes) {
            val standard = Prefixes.find(prefix.symbol)
            val prefixSymbol = if (prefix.isStandard) Prefixes.normalize(prefix.symbol) else prefix.symbol
            val factor: Rational? = when {
                prefix.factor != null -> constant(prefix.factor) {
                    ConverterIssue.InvalidPrefixFactor(symbol, prefix.symbol, it)
                }
                standard != null -> standard.factor.pow(unit.prefixPower.coerceIn(1, MAX_PREFIX_POWER))
                else -> {
                    issues += ConverterIssue.UnknownPrefix(symbol, prefix.symbol)
                    null
                }
            }
            if (factor == null) continue
            val prefixName = prefixName(prefix.name, standard?.name)
            val name = unit.name.map { language, text -> withPrefix(text, prefixName.get(language)) }
            // A prefixed unit is `factor` plain units, so its value is scaled before the unit's own relation.
            val scaled = Mobius.of(toBase.a * factor, toBase.b, toBase.c * factor, toBase.d)
            result += ConverterUnit(prefixSymbol + symbol, name, scaled, index, prefixSymbol)
        }
        return result
    }

    private fun toBase(symbol: String, unit: UnitDefinition): Mobius? {
        val factor = unit.factor?.takeIf { it.isNotBlank() }
        val formula = unit.formula?.takeIf { it.isNotBlank() }
        return when {
            factor != null && formula != null -> {
                issues += ConverterIssue.FactorAndFormula(symbol)
                null
            }
            formula != null -> try {
                Expression.unitToBase(formula, symbol, baseSymbol)
            } catch (exception: FormulaException) {
                issues += ConverterIssue.InvalidFormula(symbol, exception.error)
                null
            }
            factor != null -> constant(factor) { ConverterIssue.InvalidFactor(symbol, it) }?.let(Mobius::linear)
            else -> Mobius.IDENTITY
        }
    }

    /** Evaluates a non-zero constant, recording [issue] when the text is not one. */
    private fun constant(text: String, issue: (FormulaError) -> ConverterIssue): Rational? = try {
        Expression.constant(text).also { if (it.isZero) throw FormulaException(FormulaError.NotInvertible) }
    } catch (exception: FormulaException) {
        issues += issue(exception.error)
        null
    }

    /**
     * The name of a prefix on one unit. A prefix object may rename a standard prefix in some
     * languages only; the other languages keep the standard name.
     */
    private fun prefixName(own: LocalizedText?, standard: LocalizedText?): LocalizedText = when {
        own == null -> standard ?: LocalizedText.EMPTY
        standard == null || LocalizedText.UNSPECIFIED in own.values -> own
        else -> LocalizedText(standard.values + own.values)
    }

    private fun withPrefix(name: String, prefixName: String): String =
        if (PREFIX_PLACEHOLDER in name) name.replace(PREFIX_PLACEHOLDER, prefixName) else prefixName + name

    private companion object {
        const val PREFIX_PLACEHOLDER = "{prefix}"
        const val MAX_PREFIX_POWER = 9
    }
}
