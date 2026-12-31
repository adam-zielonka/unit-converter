@file:OptIn(ExperimentalLayoutApi::class)

package pro.adamzielonka.converter.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.toMutableStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pro.adamzielonka.converter.AppViewModel
import pro.adamzielonka.converter.EditorState
import pro.adamzielonka.converter.core.model.Converter
import pro.adamzielonka.converter.core.model.ConverterDefinition
import pro.adamzielonka.converter.core.model.ConverterFileException
import pro.adamzielonka.converter.core.model.ConverterJson
import pro.adamzielonka.converter.core.model.ConverterUnit
import pro.adamzielonka.converter.core.model.UnitDefinition
import pro.adamzielonka.converter.i18n.LocalStrings
import pro.adamzielonka.converter.i18n.Strings
import pro.adamzielonka.converter.platform.PlatformBackHandler
import pro.adamzielonka.converter.ui.components.AppIconButton
import pro.adamzielonka.converter.ui.components.CenteredContent
import pro.adamzielonka.converter.ui.components.ConfirmDialog
import pro.adamzielonka.converter.ui.components.ConverterBadge
import pro.adamzielonka.converter.ui.components.FormDialog
import pro.adamzielonka.converter.ui.components.Group
import pro.adamzielonka.converter.ui.components.SectionTitle
import pro.adamzielonka.converter.ui.components.SubScreen
import pro.adamzielonka.converter.ui.components.selectableIcons
import pro.adamzielonka.converter.ui.icons.AppIcons

/** A dialog opened from the editor. */
private sealed interface EditorDialog {
    /** [index] is null for a unit that is being added. */
    data class Unit(val index: Int?) : EditorDialog
    data object Order : EditorDialog
    data object Json : EditorDialog
    data object Language : EditorDialog
    data object Discard : EditorDialog
}

@Composable
fun EditorScreen(viewModel: AppViewModel) {
    // The screen may still be on its way out after the draft was saved or discarded.
    val editor = viewModel.editor ?: return
    val strings = LocalStrings.current
    val draft = editor.draft
    val language = editor.language
    var dialog by remember { mutableStateOf<EditorDialog?>(null) }

    val leave = { if (editor.isDirty) dialog = EditorDialog.Discard else viewModel.back() }
    PlatformBackHandler(enabled = editor.isDirty) { dialog = EditorDialog.Discard }

    SubScreen(
        title = if (editor.id == null) strings.newConverter else strings.editConverter,
        onBack = leave,
        backIcon = AppIcons.Close,
        backDescription = strings.close,
        actions = {
            AppIconButton(AppIcons.Code, strings.editAsJson, { dialog = EditorDialog.Json }, Modifier.testTag("edit-json"))
            Button(
                onClick = { viewModel.saveDraft() },
                enabled = editor.canSave,
                modifier = Modifier.padding(start = 4.dp, end = 12.dp).testTag("save"),
            ) { Text(strings.save) }
        },
    ) { padding ->
        CenteredContent(Modifier.padding(padding).imePadding()) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
                if (editor.issues.isNotEmpty() && (draft.units.isNotEmpty() || editor.isDirty)) {
                    Issues(editor.issues.map(strings::issue))
                }

                OutlinedTextField(
                    value = draft.name.exact(language).orEmpty(),
                    onValueChange = { text -> viewModel.updateDraft { it.copy(name = it.name.with(language, text)) } },
                    label = { Text(strings.converterName) },
                    placeholder = { Text(draft.name.get(language)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp).testTag("converter-name"),
                )

                SectionTitle(strings.namesLanguage)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (code in (draft.languages + language).distinct()) {
                        FilterChip(
                            selected = code == language,
                            onClick = { viewModel.setEditorLanguage(code) },
                            label = { Text(languageLabel(code)) },
                            modifier = Modifier.testTag("names-$code"),
                        )
                    }
                    AssistChip(
                        onClick = { dialog = EditorDialog.Language },
                        label = { Text(strings.addLanguage) },
                        leadingIcon = { Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("add-language"),
                    )
                }

                SectionTitle(strings.icon)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (icon in selectableIcons) {
                        val selected = (draft.icon ?: selectableIcons.last()) == icon
                        ConverterBadge(
                            icon,
                            selected = selected,
                            size = 44.dp,
                            modifier = Modifier
                                .clip(CircleShape)
                                .selectable(selected, role = Role.RadioButton) { viewModel.updateDraft { it.copy(icon = icon) } }
                                .testTag("icon-$icon")
                                .semantics { contentDescription = icon },
                        )
                    }
                }

                SectionTitle(strings.units)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    draft.units.forEachIndexed { index, unit ->
                        UnitCard(unit, draft.baseSymbol, language, strings, Modifier.testTag("unit-$index")) { dialog = EditorDialog.Unit(index) }
                    }
                    FilledTonalButton(onClick = { dialog = EditorDialog.Unit(null) }, modifier = Modifier.testTag("add-unit")) {
                        Icon(AppIcons.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(strings.addUnit, Modifier.padding(start = 8.dp))
                    }
                }

                val converter = editor.converter
                if (converter != null && converter.units.size > 1) {
                    SectionTitle(strings.defaultUnits)
                    Group {
                        val first = converter.units[converter.defaultFrom]
                        val second = converter.units[converter.defaultTo]
                        UnitDropdown(strings.firstUnit, first, converter.units, language, "default-first") { picked ->
                            viewModel.updateDraft { it.copy(defaults = listOf(picked.symbol, second.symbol)) }
                        }
                        UnitDropdown(strings.secondUnit, second, converter.units, language, "default-second") { picked ->
                            viewModel.updateDraft { it.copy(defaults = listOf(first.symbol, picked.symbol)) }
                        }
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) { dialog = EditorDialog.Order }
                                .padding(horizontal = 20.dp, vertical = 14.dp)
                                .testTag("unit-order"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(strings.unitOrder, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Icon(AppIcons.FormatListBulleted, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    when (val current = dialog) {
        is EditorDialog.Unit -> UnitEditorDialog(
            definition = draft,
            index = current.index,
            language = language,
            numberFormat = viewModel.numberFormat,
            onApply = { updated ->
                viewModel.updateDraft { updated }
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        EditorDialog.Order -> editor.converter?.let { converter ->
            OrderDialog(
                units = converter.units,
                language = language,
                onApply = { order ->
                    viewModel.updateDraft { it.copy(order = order) }
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
        }
        EditorDialog.Json -> JsonDialog(
            definition = draft,
            onApply = { updated ->
                viewModel.updateDraft { updated.withLanguage(language) }
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        EditorDialog.Language -> LanguageDialog(
            onApply = { code ->
                viewModel.setEditorLanguage(code)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        EditorDialog.Discard -> ConfirmDialog(
            title = strings.discardChangesTitle,
            text = strings.discardChangesText,
            confirmText = strings.discard,
            dismissText = strings.keepEditing,
            onConfirm = {
                dialog = null
                viewModel.back()
            },
            onDismiss = { dialog = null },
        )
        null -> Unit
    }
}

/** The name of a language in that language when the app knows it, or else its code. */
private fun languageLabel(code: String): String =
    Strings.ALL.firstOrNull { it.languageCode == code }?.languageName ?: code

@Composable
private fun Issues(messages: List<String>) {
    val colors = MaterialTheme.colorScheme
    Surface(
        color = colors.errorContainer,
        contentColor = colors.onErrorContainer,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp).testTag("issues"),
    ) {
        Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(AppIcons.Error, contentDescription = null)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (message in messages) Text(message, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun UnitCard(unit: UnitDefinition, base: String?, language: String, strings: Strings, modifier: Modifier, onClick: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val isBase = unit.symbol == base && unit.factor.isNullOrBlank() && unit.formula.isNullOrBlank()
    Surface(onClick = onClick, color = colors.surfaceContainerLow, shape = MaterialTheme.shapes.large, modifier = modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .defaultMinSize(minWidth = 56.dp)
                    .background(if (isBase) colors.primary else colors.surfaceContainerHighest, RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    unit.symbol.ifEmpty { "?" },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isBase) colors.onPrimary else colors.onSurface,
                    maxLines = 1,
                )
            }
            Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                Text(
                    unit.name.get(language).replace("{prefix}", "").replaceFirstChar { it.uppercase() }.ifEmpty { strings.unnamed },
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    relationSummary(unit, base, isBase, strings),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (unit.prefixes.isNotEmpty()) {
                    Text(
                        unit.prefixes.joinToString("  ") { it.symbol + unit.symbol },
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(AppIcons.Edit, contentDescription = strings.editUnit, tint = colors.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

private fun relationSummary(unit: UnitDefinition, base: String?, isBase: Boolean, strings: Strings): String = when {
    !unit.formula.isNullOrBlank() -> unit.formula.orEmpty()
    !unit.factor.isNullOrBlank() -> "1 ${unit.symbol} = ${unit.factor} ${base.orEmpty()}".trim()
    isBase -> strings.baseUnitBadge
    else -> "1 ${unit.symbol} = 1 ${base.orEmpty()}".trim()
}

@Composable
private fun UnitDropdown(
    label: String,
    selected: ConverterUnit,
    units: List<ConverterUnit>,
    language: String,
    tag: String,
    onSelect: (ConverterUnit) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    fun describe(unit: ConverterUnit) = "${unit.name.get(language).replaceFirstChar { it.uppercase() }} (${unit.symbol})"
    Box {
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.DropdownList) { open = true }.padding(horizontal = 20.dp, vertical = 14.dp).testTag(tag),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(describe(selected), style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            Icon(AppIcons.ExpandMore, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (unit in units) {
                DropdownMenuItem(
                    text = { Text(describe(unit)) },
                    onClick = {
                        open = false
                        onSelect(unit)
                    },
                    modifier = Modifier.testTag("$tag-${unit.symbol}"),
                )
            }
        }
    }
}

@Composable
private fun OrderDialog(units: List<ConverterUnit>, language: String, onApply: (List<String>) -> Unit, onDismiss: () -> Unit) {
    val strings = LocalStrings.current
    val order = remember { units.map { it.symbol }.toMutableStateList() }
    val names = remember(units, language) { units.associate { it.symbol to it.name.get(language) } }
    FormDialog(
        title = strings.unitOrder,
        onDismiss = onDismiss,
        confirmText = strings.apply,
        onConfirm = { onApply(order.toList()) },
        dismissText = strings.cancel,
        scrollable = false,
    ) {
        val list = rememberLazyListState()
        // A list follows its first visible item by default; moving that item must not scroll the list away.
        fun move(from: Int, to: Int) {
            list.requestScrollToItem(list.firstVisibleItemIndex, list.firstVisibleItemScrollOffset)
            order.add(to, order.removeAt(from))
        }
        LazyColumn(Modifier.heightIn(max = 420.dp), state = list) {
            itemsIndexed(order, key = { _, symbol -> symbol }) { index, symbol ->
                Row(Modifier.fillMaxWidth().animateItem(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(symbol, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                        Text(
                            names[symbol].orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    AppIconButton(
                        AppIcons.KeyboardArrowUp, "${strings.moveUp}: $symbol",
                        { move(index, index - 1) },
                        Modifier.testTag("order-up-$symbol"), enabled = index > 0,
                    )
                    AppIconButton(
                        AppIcons.KeyboardArrowDown, "${strings.moveDown}: $symbol",
                        { move(index, index + 1) },
                        Modifier.testTag("order-down-$symbol"), enabled = index < order.lastIndex,
                    )
                }
            }
        }
    }
}

@Composable
private fun JsonDialog(definition: ConverterDefinition, onApply: (ConverterDefinition) -> Unit, onDismiss: () -> Unit) {
    val strings = LocalStrings.current
    var text by remember { mutableStateOf(ConverterJson.encode(definition)) }
    var error by remember { mutableStateOf<String?>(null) }
    FormDialog(
        title = strings.editAsJson,
        onDismiss = onDismiss,
        confirmText = strings.apply,
        onConfirm = {
            try {
                onApply(ConverterJson.decodeUnchecked(text))
            } catch (exception: ConverterFileException) {
                error = strings.fileError(exception.error)
            }
        },
        dismissText = strings.cancel,
        scrollable = false,
    ) {
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                error = null
            },
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            isError = error != null,
            supportingText = error?.let { message -> { Text(message) } },
            modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 420.dp).testTag("json"),
        )
    }
}

@Composable
private fun LanguageDialog(onApply: (String) -> Unit, onDismiss: () -> Unit) {
    val strings = LocalStrings.current
    var code by remember { mutableStateOf("") }
    val normalized = code.trim().lowercase()
    FormDialog(
        title = strings.addLanguage,
        onDismiss = onDismiss,
        confirmText = strings.apply,
        onConfirm = { onApply(normalized) },
        confirmEnabled = LANGUAGE_CODE.matches(normalized),
        dismissText = strings.cancel,
    ) {
        OutlinedTextField(
            value = code,
            onValueChange = { code = it.take(MAX_LANGUAGE_CODE_LENGTH) },
            label = { Text(strings.languageCodeLabel) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("language-code"),
        )
    }
}

private val LANGUAGE_CODE = Regex("[a-z]{2,3}(-[a-z0-9]{2,8})?")
private const val MAX_LANGUAGE_CODE_LENGTH = 12
