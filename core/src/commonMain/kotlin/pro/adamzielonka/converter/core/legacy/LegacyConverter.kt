package pro.adamzielonka.converter.core.legacy

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import pro.adamzielonka.converter.core.math.DecimalExpansion
import pro.adamzielonka.converter.core.math.Rational
import pro.adamzielonka.converter.core.model.ConverterDefinition
import pro.adamzielonka.converter.core.model.LocalizedText
import pro.adamzielonka.converter.core.model.PrefixDefinition
import pro.adamzielonka.converter.core.model.Prefixes
import pro.adamzielonka.converter.core.model.UnitDefinition
import kotlin.math.pow

/** A measure file of Unit Converter 1.x, with the defaults the old app applied to missing fields. */
data class LegacyMeasure(
    val global: String,
    val name: Map<String, String>,
    val author: List<String>,
    val units: List<LegacyUnit>,
    val displayFrom: Int,
    val displayTo: Int,
)

data class LegacyUnit(
    val symbol: String,
    val descriptionPrefix: Map<String, String>,
    val description: Map<String, String>,
    val position: Int,
    val expBase: Rational,
    val one: Rational,
    val shift: Rational,
    val shift2: Rational,
    val prefixes: List<LegacyPrefix>,
)

data class LegacyPrefix(
    val symbol: String,
    val description: Map<String, String>,
    val exp: Rational,
    val position: Int,
)

/** Reads converters made for Unit Converter 1.x and rewrites them in the current format. */
object LegacyConverter {

    private val UNIT_KEYS = setOf("one", "shift", "shift2", "expBase", "description", "descriptionPrefix", "position")
    private val ROOT_KEYS = setOf("global", "displayFrom", "displayTo", "version")

    fun isLegacy(root: JsonObject): Boolean {
        if ("format" in root) return false
        if (ROOT_KEYS.any { it in root }) return true
        val units = root["units"] as? JsonArray ?: return false
        return units.filterIsInstance<JsonObject>().any { unit ->
            UNIT_KEYS.any { it in unit } ||
                (unit["prefixes"] as? JsonArray).orEmpty().filterIsInstance<JsonObject>().any { "exp" in it }
        }
    }

    fun parse(root: JsonObject): LegacyMeasure = LegacyMeasure(
        global = root.string("global") ?: "en",
        name = root.map("name"),
        author = (root["author"] as? JsonArray).orEmpty().filterIsInstance<JsonPrimitive>().map { it.content },
        units = root.objects("units").map { unit ->
            LegacyUnit(
                symbol = unit.string("symbol").orEmpty(),
                descriptionPrefix = unit.map("descriptionPrefix"),
                description = unit.map("description"),
                position = unit.int("position") ?: 0,
                expBase = unit.number("expBase") ?: Rational.of(10),
                one = unit.number("one") ?: Rational.ONE,
                shift = unit.number("shift") ?: Rational.ZERO,
                shift2 = unit.number("shift2") ?: Rational.ZERO,
                prefixes = unit.objects("prefixes").map { prefix ->
                    LegacyPrefix(
                        symbol = prefix.string("symbol").orEmpty(),
                        description = prefix.map("description"),
                        exp = prefix.number("exp") ?: Rational.ONE,
                        position = prefix.int("position") ?: 0,
                    )
                },
            )
        },
        displayFrom = root.int("displayFrom") ?: 0,
        displayTo = root.int("displayTo") ?: 1,
    )

    fun toDefinition(measure: LegacyMeasure): ConverterDefinition {
        val units = measure.units.map { toUnit(it, measure.global) }
        // A standard prefix may be spelled differently now (the Greek mu became the micro sign).
        val renamed = measure.units.zip(units).flatMap { (old, new) ->
            listOf(old.symbol to new.symbol) +
                old.prefixes.zip(new.prefixes) { oldPrefix, newPrefix -> (oldPrefix.symbol + old.symbol) to (newPrefix.symbol + new.symbol) }
        }.toMap()
        val natural = renamed.values.toList()
        val order = legacyOrder(measure).map { renamed[it] ?: it }
        val count = order.size
        val from = measure.displayFrom.takeIf { it in 0 until count } ?: 0
        val to = measure.displayTo.takeIf { it in 0 until count } ?: if (count > 1) 1 else 0
        return ConverterDefinition(
            name = localized(measure.name, measure.global),
            author = measure.author,
            base = measure.units.firstOrNull { it.one == Rational.ONE && it.shift.isZero && it.shift2.isZero }?.symbol,
            defaults = if (count > 0) listOf(order[from], order[to]) else emptyList(),
            order = if (order == natural) emptyList() else order,
            units = units,
        )
    }

    /** The order in which the old app listed units, derived from its `position` arithmetic. */
    private fun legacyOrder(measure: LegacyMeasure): List<String> {
        val positioned = mutableListOf<Pair<Int, String>>()
        fun add(position: Int, symbol: String) {
            val index = positioned.size
            positioned += (2 * index + if (position != 0) -2 * position + 1 else 0) to symbol
        }
        for (unit in measure.units) {
            add(unit.position, unit.symbol)
            for (prefix in unit.prefixes) add(prefix.position, prefix.symbol + unit.symbol)
        }
        return positioned.sortedBy { it.first }.map { it.second }
    }

    private fun toUnit(unit: LegacyUnit, global: String): UnitDefinition {
        val languages = linkedSetOf(global)
        languages += unit.description.keys
        languages += unit.descriptionPrefix.keys
        unit.prefixes.forEach { languages += it.description.keys }
        fun Map<String, String>.at(language: String) = this[language] ?: this[global].orEmpty()

        val name = languages.associateWithTo(linkedMapOf()) { language ->
            val before = unit.descriptionPrefix.at(language)
            val after = unit.description.at(language)
            if (before.isEmpty()) after else "$before{prefix}$after"
        }.filterValues { it.isNotEmpty() }

        val power = standardPrefixPower(unit, languages)
        val prefixes = unit.prefixes.map { prefix ->
            if (power != null) {
                PrefixDefinition(Prefixes.normalize(prefix.symbol))
            } else {
                // A factor that cannot be written exactly becomes zero, which never validates:
                // the import then drops the unit instead of keeping one that converts wrongly.
                val factor = powerExpression(unit.expBase, prefix.exp) ?: "0"
                PrefixDefinition(
                    symbol = prefix.symbol,
                    name = LocalizedText(languages.associateWithTo(linkedMapOf()) { prefix.description.at(it) }),
                    factor = factor,
                )
            }
        }

        val plainFactor = unit.shift.isZero && unit.shift2.isZero
        return UnitDefinition(
            symbol = unit.symbol,
            name = LocalizedText(name),
            factor = if (plainFactor && unit.one != Rational.ONE) unit.one.toExpressionString() else null,
            formula = if (plainFactor) null else formula(unit),
            prefixes = prefixes,
            prefixPower = power ?: 1,
        )
    }

    /**
     * Returns 1, 2 or 3 when every prefix of the unit is a standard SI or binary prefix raised to
     * that power and named the standard way, so the unit can simply reference them by symbol.
     */
    private fun standardPrefixPower(unit: LegacyUnit, languages: Set<String>): Int? {
        if (unit.prefixes.isEmpty()) return null
        var power: Int? = null
        for (prefix in unit.prefixes) {
            val standard = Prefixes.find(prefix.symbol) ?: return null
            if (unit.expBase != Rational.of(standard.base.toLong())) return null
            val ratio = prefix.exp / Rational.of(standard.exponent.toLong())
            val candidate = (1..3).firstOrNull { ratio == Rational.of(it.toLong()) } ?: return null
            if (power != null && power != candidate) return null
            power = candidate
            val global = languages.first()
            val sameNames = languages.all { language ->
                (prefix.description[language] ?: prefix.description[global].orEmpty()) == standard.name.get(language)
            }
            if (!sameNames) return null
        }
        return power
    }

    private fun powerExpression(base: Rational, exponent: Rational): String? {
        if (exponent.isInteger) return "${base.toExpressionString().parenthesizedIfNeeded()}^${exponent.numerator}"
        val value = base.toApproximateDouble().pow(exponent.toApproximateDouble())
        return Rational.parseDecimal(value.toString())?.takeIf { !it.isZero }?.toExpressionString()
    }

    private fun formula(unit: LegacyUnit): String {
        val shifted = "x" + signed(unit.shift)
        val scaled = when {
            unit.one == Rational.ONE -> shifted
            unit.shift.isZero -> "x * ${unit.one.toExpressionString()}"
            else -> "($shifted) * ${unit.one.toExpressionString()}"
        }
        return scaled + signed(unit.shift2)
    }

    private fun signed(value: Rational): String = when {
        value.isZero -> ""
        value.isNegative -> " - ${(-value).toExpressionString()}"
        else -> " + ${value.toExpressionString()}"
    }

    private fun String.parenthesizedIfNeeded() = if (startsWith('-') || '/' in this) "($this)" else this

    private fun Rational.toApproximateDouble(): Double {
        val expansion = DecimalExpansion.of(this, 17)
        return ((if (expansion.negative) "-" else "") + "0." + expansion.digits + "e" + (expansion.exponent + 1)).toDouble()
    }

    private fun localized(values: Map<String, String>, global: String): LocalizedText {
        val ordered = linkedMapOf<String, String>()
        values[global]?.let { ordered[global] = it }
        ordered.putAll(values)
        return LocalizedText(ordered)
    }

    private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content

    private fun JsonObject.int(key: String): Int? = string(key)?.let { it.toIntOrNull() ?: it.toDoubleOrNull()?.toInt() }

    private fun JsonObject.number(key: String): Rational? = string(key)?.let(LegacyNumbers::parse)

    private fun JsonObject.map(key: String): Map<String, String> =
        (this[key] as? JsonObject).orEmpty().entries
            .filter { it.value is JsonPrimitive && it.value !is JsonNull }
            .associateTo(linkedMapOf()) { it.key to (it.value as JsonPrimitive).content }

    private fun JsonObject.objects(key: String): List<JsonObject> =
        (this[key] as? JsonArray).orEmpty().filterIsInstance<JsonObject>()

    private fun JsonArray?.orEmpty(): List<JsonElement> = this ?: emptyList()

    private fun JsonObject?.orEmpty(): Map<String, JsonElement> = this ?: emptyMap()
}

/**
 * The old format stored every number as a `double`, so `5/9` was written as `0.5555555555555556`.
 * Reading such digits literally would keep the old rounding error forever; instead a number that
 * uses the full precision of a double is replaced by the simplest fraction that the double stands for.
 */
object LegacyNumbers {
    private const val FULL_PRECISION_DIGITS = 15
    private const val MAX_DENOMINATOR = 1_000_000L
    private const val MAX_STEPS = 40

    fun parse(text: String): Rational? {
        val exact = Rational.parseDecimal(text) ?: return null
        val significant = text.substringBefore('e').substringBefore('E').filter { it.isDigit() }.trimStart('0')
        if (significant.length < FULL_PRECISION_DIGITS) return exact
        val double = text.toDoubleOrNull() ?: return exact
        return simplestFraction(exact, double) ?: exact
    }

    /** Walks the continued fraction of [exact] and returns the first convergent that rounds to [double]. */
    private fun simplestFraction(exact: Rational, double: Double): Rational? {
        val negative = exact.isNegative
        var rest = exact.abs()
        var previousNumerator = 0L
        var numerator = 1L
        var previousDenominator = 1L
        var denominator = 0L
        repeat(MAX_STEPS) {
            val whole = (rest.numerator / rest.denominator).toString().toLongOrNull() ?: return null
            val nextNumerator = whole * numerator + previousNumerator
            val nextDenominator = whole * denominator + previousDenominator
            if (nextDenominator > MAX_DENOMINATOR || nextNumerator > MAX_SAFE_INTEGER || nextNumerator < 0) return null
            previousNumerator = numerator
            numerator = nextNumerator
            previousDenominator = denominator
            denominator = nextDenominator
            val candidate = numerator.toDouble() / denominator.toDouble()
            if ((if (negative) -candidate else candidate) == double) {
                val fraction = Rational.of(numerator, denominator)
                return if (negative) -fraction else fraction
            }
            val fractionalPart = rest - Rational.of(whole)
            if (fractionalPart.isZero) return null
            rest = Rational.ONE / fractionalPart
        }
        return null
    }

    private const val MAX_SAFE_INTEGER = 9_007_199_254_740_992L
}
