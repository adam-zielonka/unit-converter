@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package pro.adamzielonka.converter.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pro.adamzielonka.converter.AppViewModel
import pro.adamzielonka.converter.BuildInfo
import pro.adamzielonka.converter.Links
import pro.adamzielonka.converter.core.format.NumberFormat
import pro.adamzielonka.converter.core.library.DecimalSeparator
import pro.adamzielonka.converter.core.library.Palette
import pro.adamzielonka.converter.core.library.ThemeMode
import pro.adamzielonka.converter.i18n.LocalStrings
import pro.adamzielonka.converter.i18n.Strings
import pro.adamzielonka.converter.platform.dynamicColorAvailable
import pro.adamzielonka.converter.ui.components.CenteredContent
import pro.adamzielonka.converter.ui.components.Group
import pro.adamzielonka.converter.ui.components.SectionTitle
import pro.adamzielonka.converter.ui.components.SubScreen
import pro.adamzielonka.converter.ui.icons.AppIcons
import pro.adamzielonka.converter.ui.theme.paletteSeed

@Composable
fun SettingsScreen(viewModel: AppViewModel) {
    val strings = LocalStrings.current
    val settings = viewModel.settings
    val uriHandler = LocalUriHandler.current

    SubScreen(title = strings.settings, onBack = viewModel::back, backDescription = strings.back) { padding ->
        CenteredContent(Modifier.padding(padding)) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 32.dp)) {
                SectionTitle(strings.appearance, Modifier.padding(top = 0.dp))
                Group {
                    Setting(strings.theme) {
                        Choice(
                            options = ThemeMode.entries,
                            selected = settings.themeMode,
                            label = {
                                when (it) {
                                    ThemeMode.System -> strings.themeSystem
                                    ThemeMode.Light -> strings.themeLight
                                    ThemeMode.Dark -> strings.themeDark
                                }
                            },
                            tag = { "theme-${it.name}" },
                            onSelect = { viewModel.update(settings.copy(themeMode = it)) },
                        )
                    }
                    Setting(strings.colors) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (palette in Palette.entries) {
                                if (palette == Palette.Dynamic && !dynamicColorAvailable) continue
                                // Without wallpaper colors the automatic choice is the blue palette.
                                val selected = settings.palette == palette ||
                                    (palette == Palette.Blue && settings.palette == Palette.Dynamic && !dynamicColorAvailable)
                                Swatch(palette, strings.paletteName(palette), selected) { viewModel.update(settings.copy(palette = palette)) }
                            }
                        }
                    }
                }

                SectionTitle(strings.numbers)
                Group {
                    Setting(strings.decimalSeparator) {
                        Choice(
                            options = DecimalSeparator.entries,
                            selected = settings.decimalSeparator,
                            label = {
                                when (it) {
                                    DecimalSeparator.System -> strings.separatorSystem
                                    DecimalSeparator.Dot -> "${strings.separatorDot} ( . )"
                                    DecimalSeparator.Comma -> "${strings.separatorComma} ( , )"
                                }
                            },
                            tag = { "separator-${it.name}" },
                            onSelect = { viewModel.update(settings.copy(decimalSeparator = it)) },
                        )
                    }
                    Setting(strings.precision, strings.significantDigits(settings.significantDigits)) {
                        Choice(
                            options = NumberFormat.SIGNIFICANT_DIGITS_OPTIONS,
                            selected = settings.significantDigits,
                            label = { it.toString() },
                            tag = { "precision-$it" },
                            onSelect = { viewModel.update(settings.copy(significantDigits = it)) },
                        )
                    }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .toggleable(settings.groupDigits, role = Role.Switch) { viewModel.update(settings.copy(groupDigits = it)) }
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                            .testTag("group-digits"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(strings.groupDigits, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                strings.groupDigitsDescription,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = settings.groupDigits, onCheckedChange = null)
                    }
                }

                SectionTitle(strings.language)
                Group {
                    FlowRow(
                        Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        LanguageChip(strings.languageSystem, settings.language == null, "language-system") {
                            viewModel.update(settings.copy(language = null))
                        }
                        for (language in Strings.ALL) {
                            LanguageChip(language.languageName, settings.language == language.languageCode, "language-${language.languageCode}") {
                                viewModel.update(settings.copy(language = language.languageCode))
                            }
                        }
                    }
                }

                SectionTitle(strings.about)
                Group {
                    Link(strings.appName, "${strings.version} ${BuildInfo.VERSION}", null)
                    Link(strings.webVersion, Links.WEB_VERSION.removePrefix("https://").trimEnd('/')) { uriHandler.openUri(Links.WEB_VERSION) }
                    Link(strings.sourceCode, Links.SOURCE_CODE.removePrefix("https://")) { uriHandler.openUri(Links.SOURCE_CODE) }
                }
            }
        }
    }
}

@Composable
private fun Setting(title: String, value: String? = null, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            if (value != null) {
                Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        content()
    }
}

@Composable
private fun <T> Choice(options: List<T>, selected: T, label: (T) -> String, tag: (T) -> String, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                icon = {},
                modifier = Modifier.testTag(tag(option)),
            ) {
                Text(label(option), maxLines = 1)
            }
        }
    }
}

@Composable
private fun Swatch(palette: Palette, name: String, selected: Boolean, onSelect: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val fill = if (palette == Palette.Dynamic) {
        Brush.sweepGradient(listOf(Color(0xFF4285F4), Color(0xFF34A853), Color(0xFFFBBC05), Color(0xFFEA4335), Color(0xFF4285F4)))
    } else {
        Brush.linearGradient(listOf(paletteSeed(palette), paletteSeed(palette)))
    }
    Box(
        Modifier
            .size(52.dp)
            .border(if (selected) 3.dp else 0.dp, if (selected) colors.primary else Color.Transparent, CircleShape)
            .padding(6.dp)
            .background(fill, CircleShape)
            .selectable(selected, role = Role.RadioButton, onClick = onSelect)
            .testTag("palette-${palette.name}")
            .semantics { contentDescription = name },
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Icon(AppIcons.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun LanguageChip(label: String, selected: Boolean, tag: String, onSelect: () -> Unit) {
    FilterChip(selected = selected, onClick = onSelect, label = { Text(label) }, modifier = Modifier.testTag(tag))
}

@Composable
private fun Link(title: String, subtitle: String, onClick: (() -> Unit)?) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (onClick != null) {
            Icon(AppIcons.OpenInNew, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}
