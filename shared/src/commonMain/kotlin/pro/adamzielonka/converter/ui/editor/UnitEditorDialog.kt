@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package pro.adamzielonka.converter.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import pro.adamzielonka.converter.core.expr.Expression
import pro.adamzielonka.converter.core.expr.FormulaError
import pro.adamzielonka.converter.core.expr.FormulaException
import pro.adamzielonka.converter.core.format.NumberFormat
import pro.adamzielonka.converter.core.math.Rational
import pro.adamzielonka.converter.core.model.ConverterDefinition
import pro.adamzielonka.converter.core.model.PrefixDefinition
import pro.adamzielonka.converter.core.model.Prefixes
import pro.adamzielonka.converter.core.model.UnitDefinition
import pro.adamzielonka.converter.core.model.addUnit
import pro.adamzielonka.converter.core.model.rebase
import pro.adamzielonka.converter.core.model.removeUnit
import pro.adamzielonka.converter.core.model.replaceUnit
import pro.adamzielonka.converter.i18n.LocalStrings
import pro.adamzielonka.converter.ui.components.FormDialog
import pro.adamzielonka.converter.ui.components.numberText
import pro.adamzielonka.converter.ui.icons.AppIcons

private enum class Relation { Base, Factor, Formula }

/** The outcome of checking a factor or a formula while it is typed. */
private sealed interface Check {
    /** Nothing typed yet. */
    data object Empty : Check
    data class Valid(val oneUnitInBase: Rational?) : Check
    data class Invalid(val error: FormulaError) : Check
}

/** Prefixes offered at first; the rest appear after choosing to see all of them. */
private val COMMON_PREFIXES = listOf("G", "M", "k", "h", "da", "d", "c", "m", Prefixes.MICRO, "n")
private val ALL_PREFIXES = Prefixes.SI + Prefixes.BINARY

/**
 * Edits one unit of [definition], or a new one when [index] is null, and hands back the
 * whole definition so that changes reaching beyond the unit (a renamed symbol, a new base) stay consistent.
 */
@Composable
fun UnitEditorDialog(
    definition: ConverterDefinition,
    index: Int?,
    language: String,
    numberFormat: NumberFormat,
    onApply: (ConverterDefinition) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    val original = index?.let { definition.units.getOrNull(it) }
    val base = definition.baseSymbol
    val isCurrentBase = original != null && original.symbol == base && original.factor.isNullOrBlank() && original.formula.isNullOrBlank()
    // The first unit of a converter is its base unit; there is nothing to relate it to yet.
    val mustBeBase = isCurrentBase || (original == null && base == null)

    var unit by remember { mutableStateOf(original ?: UnitDefinition()) }
    var relation by remember {
        mutableStateOf(
            when {
                mustBeBase -> Relation.Base
                !original?.formula.isNullOrBlank() -> Relation.Formula
                else -> Relation.Factor
            },
        )
    }
    val symbol = unit.symbol.trim()
    val shownBase = if (relation == Relation.Base) symbol else base.orEmpty()
    val check = when (relation) {
        Relation.Base -> Check.Valid(Rational.ONE)
        Relation.Factor -> checkFactor(unit.factor.orEmpty())
        Relation.Formula -> checkFormula(unit.formula.orEmpty(), symbol, base)
    }
    val standardSelected = unit.prefixes.filter { it.isStandard }.map { Prefixes.normalize(it.symbol) }

    fun result(): ConverterDefinition {
        val cleaned = unit.copy(
            symbol = symbol,
            factor = unit.factor?.trim()?.takeIf { relation == Relation.Factor && it.isNotEmpty() },
            formula = unit.formula?.trim()?.takeIf { relation == Relation.Formula && it.isNotEmpty() },
        )
        return when {
            original == null || index == null -> definition.addUnit(cleaned).let { if (relation == Relation.Base) it.copy(base = symbol) else it }
            // The unit keeps its old relation until `rebase` has used it to rewrite the other units.
            relation == Relation.Base && !isCurrentBase ->
                definition.replaceUnit(index, cleaned.copy(factor = original.factor, formula = original.formula)).rebase(index)
            else -> definition.replaceUnit(index, cleaned)
        }
    }

    FormDialog(
        title = if (original == null) strings.addUnit else strings.editUnit,
        onDismiss = onDismiss,
        confirmText = strings.apply,
        onConfirm = { onApply(result()) },
        confirmEnabled = symbol.isNotEmpty() && check !is Check.Invalid && !(relation == Relation.Formula && check is Check.Empty),
        dismissText = strings.cancel,
        extraAction = if (index != null && original != null) {
            {
                TextButton(onClick = { onApply(definition.removeUnit(index)) }, modifier = Modifier.testTag("delete-unit")) {
                    Text(strings.deleteUnit, color = MaterialTheme.colorScheme.error)
                }
            }
        } else {
            null
        },
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(
                value = unit.symbol,
                onValueChange = { unit = unit.copy(symbol = it) },
                label = { Text(strings.symbol) },
                singleLine = true,
                modifier = Modifier.width(120.dp).testTag("unit-symbol"),
            )
            OutlinedTextField(
                value = unit.name.exact(language).orEmpty(),
                onValueChange = { unit = unit.copy(name = unit.name.with(language, it)) },
                label = { Text(strings.unitName) },
                placeholder = { Text(unit.name.get(language)) },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("unit-name"),
            )
        }
        if (unit.prefixes.isNotEmpty()) {
            Text(
                strings.prefixPlaceholderHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp),
            )
        }

        Label(strings.relation)
        if (mustBeBase) {
            Text(
                "${strings.relationBase}. ${strings.relationBaseDescription}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            val options = listOfNotNull(Relation.Factor, Relation.Formula, Relation.Base.takeIf { original != null })
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                options.forEachIndexed { position, option ->
                    SegmentedButton(
                        selected = relation == option,
                        onClick = { relation = option },
                        shape = SegmentedButtonDefaults.itemShape(position, options.size),
                        icon = {},
                        modifier = Modifier.testTag("relation-${option.name}"),
                    ) {
                        Text(
                            when (option) {
                                Relation.Base -> strings.relationBase
                                Relation.Factor -> strings.relationFactor
                                Relation.Formula -> strings.relationFormula
                            },
                            maxLines = 1,
                        )
                    }
                }
            }
            val preview = (check as? Check.Valid)?.let { valid ->
                val value = valid.oneUnitInBase?.let(numberFormat::format)
                when {
                    value == null -> null
                    value.exact -> "1 $symbol = ${value.text} $shownBase"
                    else -> "1 $symbol ≈ ${value.text} $shownBase"
                }
            }
            val error = (check as? Check.Invalid)?.let { strings.formulaError(it.error) }
            when (relation) {
                Relation.Base -> Text(
                    strings.relationBaseDescription,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 8.dp),
                )
                Relation.Factor -> OutlinedTextField(
                    value = unit.factor.orEmpty(),
                    onValueChange = { unit = unit.copy(factor = it) },
                    label = { Text(strings.factorLabel(symbol.ifEmpty { "…" }, base ?: "…")) },
                    isError = error != null,
                    supportingText = { Text(numberText(error ?: preview ?: strings.factorHint), Modifier.testTag("relation-check")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("unit-factor"),
                )
                Relation.Formula -> OutlinedTextField(
                    value = unit.formula.orEmpty(),
                    onValueChange = { unit = unit.copy(formula = it) },
                    label = { Text(strings.formulaLabel) },
                    isError = error != null,
                    supportingText = {
                        Text(numberText(error ?: preview ?: strings.formulaHint(symbol.ifEmpty { "x" }, base ?: "y")), Modifier.testTag("relation-check"))
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("unit-formula"),
                )
            }
        }

        Label(strings.prefixes)
        var allPrefixes by remember { mutableStateOf(standardSelected.any { it !in COMMON_PREFIXES }) }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (prefix in ALL_PREFIXES) {
                val selected = prefix.symbol in standardSelected
                if (!allPrefixes && !selected && prefix.symbol !in COMMON_PREFIXES) continue
                FilterChip(
                    selected = selected,
                    onClick = { unit = unit.copy(prefixes = toggled(unit.prefixes, prefix.symbol)) },
                    label = { Text("${prefix.symbol}  ${prefix.name.get(language)}") },
                    modifier = Modifier.testTag("prefix-${prefix.symbol}"),
                )
            }
            for (custom in unit.prefixes.filterNot { it.isStandard }) {
                InputChip(
                    selected = true,
                    onClick = { unit = unit.copy(prefixes = unit.prefixes - custom) },
                    label = { Text("${custom.symbol}  (${strings.customPrefix})") },
                    trailingIcon = { Icon(AppIcons.Close, contentDescription = strings.delete, modifier = Modifier.size(18.dp)) },
                )
            }
            if (!allPrefixes) {
                TextButton(onClick = { allPrefixes = true }, modifier = Modifier.testTag("all-prefixes")) { Text(strings.allPrefixes) }
            }
        }

        if (standardSelected.isNotEmpty()) {
            Label(strings.prefixPower)
            val powers = listOf(1 to strings.prefixPowerLinear, 2 to strings.prefixPowerSquare, 3 to strings.prefixPowerCubic)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                powers.forEachIndexed { position, (power, label) ->
                    SegmentedButton(
                        selected = unit.prefixPower == power,
                        onClick = { unit = unit.copy(prefixPower = power) },
                        shape = SegmentedButtonDefaults.itemShape(position, powers.size),
                        icon = {},
                        modifier = Modifier.testTag("prefix-power-$power"),
                    ) { Text(label, maxLines = 1) }
                }
            }
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 20.dp, bottom = 8.dp),
    )
}

/** Adds or removes a standard prefix, keeping standard prefixes from the largest to the smallest. */
private fun toggled(prefixes: List<PrefixDefinition>, symbol: String): List<PrefixDefinition> {
    val standard = prefixes.filter { it.isStandard }.associateBy { Prefixes.normalize(it.symbol) }
    val updated = if (symbol in standard) standard.keys - symbol else standard.keys + symbol
    val sorted = updated.sortedBy { selected -> ALL_PREFIXES.indexOfFirst { it.symbol == selected } }
    // A standard prefix may carry another name for this unit; that name stays with it.
    return sorted.map { standard[it] ?: PrefixDefinition(it) } + prefixes.filterNot { it.isStandard }
}

private fun checkFactor(text: String): Check {
    if (text.isBlank()) return Check.Empty
    return try {
        val value = Expression.constant(text)
        if (value.isZero) Check.Invalid(FormulaError.NotInvertible) else Check.Valid(value)
    } catch (exception: FormulaException) {
        Check.Invalid(exception.error)
    }
}

private fun checkFormula(text: String, symbol: String, base: String?): Check {
    if (text.isBlank()) return Check.Empty
    return try {
        Check.Valid(Expression.unitToBase(text, symbol, base).apply(Rational.ONE))
    } catch (exception: FormulaException) {
        Check.Invalid(exception.error)
    }
}
