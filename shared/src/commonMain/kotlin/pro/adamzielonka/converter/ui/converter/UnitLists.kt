@file:OptIn(ExperimentalMaterial3Api::class)

package pro.adamzielonka.converter.ui.converter

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pro.adamzielonka.converter.AppViewModel
import pro.adamzielonka.converter.Conversion
import pro.adamzielonka.converter.core.model.ConverterUnit
import pro.adamzielonka.converter.i18n.LocalStrings
import pro.adamzielonka.converter.ui.components.INFINITY
import pro.adamzielonka.converter.ui.components.numberText
import pro.adamzielonka.converter.ui.icons.AppIcons

/** Converters with more units than this get a search field in the unit list. */
private const val SEARCH_FROM = 8

/** A sheet with the units of the converter, searchable by name and symbol. */
@Composable
fun UnitPicker(
    units: List<ConverterUnit>,
    selected: ConverterUnit,
    language: String,
    onPick: (ConverterUnit) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    var query by remember { mutableStateOf("") }
    val matches = remember(units, query, language) { search(units, query, language) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().testTag("unit-picker")) {
            Text(
                strings.selectUnit,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() },
            )
            if (units.size > SEARCH_FROM) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text(strings.searchUnits) },
                    leadingIcon = { Icon(AppIcons.Search, contentDescription = null) },
                    singleLine = true,
                    shape = CircleShape,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 12.dp).testTag("unit-search"),
                )
            }
            if (matches.isEmpty()) {
                Text(
                    strings.nothingFound,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                )
            }
            LazyColumn(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 24.dp)) {
                items(matches, key = { it.symbol }) { unit ->
                    UnitRow(
                        unit = unit,
                        language = language,
                        selected = unit.symbol == selected.symbol,
                        trailing = null,
                        onClick = { onPick(unit) },
                        modifier = Modifier.testTag("unit-option-${unit.symbol}"),
                    )
                }
            }
        }
    }
}

/** Units whose symbol or name contains [query]; exact symbol matches come first. */
internal fun search(units: List<ConverterUnit>, query: String, language: String): List<ConverterUnit> {
    val needle = query.trim()
    if (needle.isEmpty()) return units
    val matching = units.filter {
        it.symbol.contains(needle, ignoreCase = true) || it.name.get(language).contains(needle, ignoreCase = true)
    }
    return matching.sortedByDescending { it.symbol.equals(needle, ignoreCase = true) }
}

/** The typed value in every unit; picking a row makes it the result unit. */
@Composable
fun AllUnitsList(viewModel: AppViewModel, conversion: Conversion, title: Boolean, onPicked: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val results = viewModel.allResults
    LazyColumn(modifier.testTag("all-units-list"), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 24.dp)) {
        if (title) {
            item(key = "\u0000title") {
                Text(
                    strings.allUnits,
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 8.dp).semantics { heading() },
                )
            }
        }
        items(results, key = { it.first.symbol }) { (unit, result) ->
            UnitRow(
                unit = unit,
                language = viewModel.language,
                selected = unit.symbol == conversion.output.symbol,
                trailing = when {
                    result == null -> INFINITY
                    result.exact -> result.text
                    else -> "≈ ${result.text}"
                },
                onClick = {
                    viewModel.setOutputUnit(unit.symbol)
                    onPicked()
                },
                modifier = Modifier.testTag("result-${unit.symbol}"),
            )
        }
    }
}

@Composable
private fun UnitRow(
    unit: ConverterUnit,
    language: String,
    selected: Boolean,
    trailing: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val infinity = LocalStrings.current.infinity
    val name = unit.name.label(language)
    val content = if (selected) colors.onSecondaryContainer else colors.onSurface
    Row(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) colors.secondaryContainer else androidx.compose.ui.graphics.Color.Transparent)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            Modifier
                .defaultMinSize(minWidth = 52.dp)
                .background(if (selected) colors.primary else colors.surfaceContainerHighest, RoundedCornerShape(12.dp))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                unit.symbol,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) colors.onPrimary else colors.onSurface,
                maxLines = 1,
            )
        }
        if (trailing != null) {
            // A value can be long, so it gets a line of its own above the name of the unit.
            Column(Modifier.weight(1f)) {
                Text(
                    numberText(trailing),
                    style = MaterialTheme.typography.titleMedium,
                    color = content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.semantics { if (trailing == INFINITY) contentDescription = infinity },
                )
                Text(
                    name,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selected) content else colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Text(name, style = MaterialTheme.typography.bodyLarge, color = content, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (selected) Icon(AppIcons.Check, contentDescription = null, tint = content, modifier = Modifier.size(22.dp))
        }
    }
}
