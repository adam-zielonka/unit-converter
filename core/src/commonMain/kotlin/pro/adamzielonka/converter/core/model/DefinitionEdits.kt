package pro.adamzielonka.converter.core.model

import pro.adamzielonka.converter.core.expr.Expression
import pro.adamzielonka.converter.core.expr.FormulaException
import pro.adamzielonka.converter.core.math.Mobius
import pro.adamzielonka.converter.core.math.Rational

// Edits made by the converter editor. Each one keeps the parts of a definition that refer
// to each other (base, defaults, order, formulas) consistent, so that an edit of one unit
// does not silently break another.

/**
 * Replaces the unit at [index]. When its symbol changes, the references to it follow:
 * the base, the default units, the display order and the formulas that mention it.
 */
fun ConverterDefinition.replaceUnit(index: Int, unit: UnitDefinition): ConverterDefinition {
    val old = units.getOrNull(index) ?: return this
    val before = Converter.ofOrNull(this)
    val renamed = renames(old, unit)
    fun rename(symbol: String) = renamed[symbol] ?: symbol

    val updated = copy(
        base = base?.let(::rename),
        defaults = defaults.map(::rename),
        order = order.map(::rename),
        units = units.mapIndexed { position, current -> if (position == index) unit else current },
    )
    if (before == null || old.symbol == unit.symbol) return updated

    // A formula names the unit and the base unit by symbol, so a rename can leave it unreadable.
    // Such formulas are written again from the relation they described.
    val base = updated.baseSymbol
    return updated.copy(
        units = updated.units.mapIndexed { position, current ->
            val formula = current.formula?.takeIf { it.isNotBlank() }
            val untouched = position != index || current.formula == old.formula
            val relation = before.units.firstOrNull { it.definitionIndex == position && it.prefix == null }?.toBase
            if (formula == null || !untouched || relation == null || reads(formula, current.symbol, base)) {
                current
            } else {
                current.copy(formula = formulaFor(relation, current.symbol, base))
            }
        },
    )
}

/** Adds a unit at the end. */
fun ConverterDefinition.addUnit(unit: UnitDefinition): ConverterDefinition = copy(units = units + unit)

/** Removes the unit at [index] together with the references to it and to its prefixed variants. */
fun ConverterDefinition.removeUnit(index: Int): ConverterDefinition {
    val unit = units.getOrNull(index) ?: return this
    val gone = symbolsOf(unit).toSet()
    return copy(
        base = base?.takeIf { it != unit.symbol },
        defaults = defaults.filterNot { it in gone },
        order = order.filterNot { it in gone },
        units = units.filterIndexed { position, _ -> position != index },
    )
}

/**
 * Makes the unit at [index] the base unit. The other units keep their meaning: their factors
 * and formulas are rewritten in relation to the new base, exactly.
 *
 * When the definition is not valid yet there is nothing to preserve, so the unit only loses
 * its own factor and formula.
 */
fun ConverterDefinition.rebase(index: Int): ConverterDefinition {
    val target = units.getOrNull(index) ?: return this
    val plain = copy(
        base = target.symbol,
        units = units.mapIndexed { position, unit -> if (position == index) unit.copy(factor = null, formula = null) else unit },
    )
    val converter = Converter.ofOrNull(this) ?: return plain
    val newBase = converter.units.firstOrNull { it.definitionIndex == index && it.prefix == null } ?: return plain
    if (newBase.toBase == Mobius.IDENTITY) return plain

    return plain.copy(
        units = units.mapIndexed { position, unit ->
            val current = converter.units.firstOrNull { it.definitionIndex == position && it.prefix == null }
            when {
                position == index -> unit.copy(factor = null, formula = null)
                current == null -> unit
                else -> {
                    val relation = current.toBase.then(newBase.fromBase)
                    when {
                        relation == Mobius.IDENTITY -> unit.copy(factor = "1", formula = null)
                        relation.isLinear -> unit.copy(factor = relation.factor.toExpressionString(), formula = null)
                        else -> unit.copy(factor = null, formula = formulaFor(relation, unit.symbol, target.symbol))
                    }
                }
            }
        },
    )
}

/** Old symbol to new symbol, for the unit itself and each of its prefixed variants. */
private fun renames(old: UnitDefinition, new: UnitDefinition): Map<String, String> {
    if (old.symbol == new.symbol) return emptyMap()
    val newPrefixes = new.prefixes.map { prefixSymbol(it) }.toSet()
    return buildMap {
        put(old.symbol, new.symbol)
        for (prefix in old.prefixes.map(::prefixSymbol)) {
            if (prefix in newPrefixes) put(prefix + old.symbol, prefix + new.symbol)
        }
    }
}

private fun symbolsOf(unit: UnitDefinition): List<String> =
    listOf(unit.symbol) + unit.prefixes.map { prefixSymbol(it) + unit.symbol }

private fun prefixSymbol(prefix: PrefixDefinition): String =
    if (prefix.isStandardReference) Prefixes.normalize(prefix.symbol) else prefix.symbol

private fun reads(formula: String, symbol: String, base: String?): Boolean = try {
    Expression.unitToBase(formula, symbol, base)
    true
} catch (_: FormulaException) {
    false
}

/**
 * Writes [relation] (unit to base) as a formula. The readable form names the units
 * (`°C = 5/9 * °F - 160/9`); symbols the parser cannot tell apart fall back to `x`.
 */
internal fun formulaFor(relation: Mobius, symbol: String, base: String?): String {
    val named = if (base.isNullOrEmpty() || symbol.isEmpty()) null else "$base = ${expression(relation, symbol)}"
    val readsBack = named != null && try {
        Expression.unitToBase(named, symbol, base) == relation
    } catch (_: FormulaException) {
        false
    }
    return if (readsBack) named!! else expression(relation, "x")
}

private fun expression(relation: Mobius, variable: String): String {
    val numerator = linear(relation.a, relation.b, variable)
    if (relation.c.isZero) return numerator // The canonical form has d = 1 here.
    return "($numerator) / (${linear(relation.c, relation.d, variable)})"
}

/** `a * variable + b`, without the parts that would be `1 *`, `0 *` or `+ 0`. */
private fun linear(a: Rational, b: Rational, variable: String): String {
    val term = when {
        a.isZero -> null
        a == Rational.ONE -> variable
        a == -Rational.ONE -> "-$variable"
        else -> "${a.toExpressionString()} * $variable"
    }
    return when {
        term == null -> b.toExpressionString()
        b.isZero -> term
        b.isNegative -> "$term - ${b.abs().toExpressionString()}"
        else -> "$term + ${b.toExpressionString()}"
    }
}
