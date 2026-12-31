package pro.adamzielonka.converter.ui.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pro.adamzielonka.converter.AppViewModel
import pro.adamzielonka.converter.Screen
import pro.adamzielonka.converter.i18n.LocalStrings
import pro.adamzielonka.converter.ui.components.AppLogo
import pro.adamzielonka.converter.ui.components.converterIcon
import pro.adamzielonka.converter.ui.icons.AppIcons

/** The list of converters and the way to the other screens; shown in a drawer or as a side pane. */
@Composable
fun NavigationContent(viewModel: AppViewModel, onNavigate: () -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val current = viewModel.entry?.id
    val itemColors = NavigationDrawerItemDefaults.colors(unselectedContainerColor = Color.Transparent)

    Column(modifier.padding(horizontal = 12.dp, vertical = 12.dp)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            AppLogo(Modifier.size(36.dp))
            Text(strings.appName, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        // Only the converters scroll; the way to the other screens stays in view.
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).testTag("nav-converters")) {
            for (entry in viewModel.library.entries) {
                NavigationDrawerItem(
                    label = { Text(entry.converter.name.get(viewModel.language).ifEmpty { strings.unnamed }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                    icon = { Icon(converterIcon(entry.converter.definition.icon), contentDescription = null) },
                    selected = entry.id == current,
                    onClick = {
                        if (entry.id != current) viewModel.select(entry.id)
                        onNavigate()
                    },
                    colors = itemColors,
                    modifier = Modifier.testTag("nav-${entry.id}"),
                )
            }
        }
        HorizontalDivider(Modifier.padding(horizontal = 12.dp).padding(bottom = 8.dp))
        NavigationDrawerItem(
            label = { Text(strings.manageConverters) },
            icon = { Icon(AppIcons.Tune, contentDescription = null) },
            selected = false,
            onClick = {
                onNavigate()
                viewModel.open(Screen.Library)
            },
            colors = itemColors,
            modifier = Modifier.testTag("nav-library"),
        )
        NavigationDrawerItem(
            label = { Text(strings.settings) },
            icon = { Icon(AppIcons.Settings, contentDescription = null) },
            selected = false,
            onClick = {
                onNavigate()
                viewModel.open(Screen.Settings)
            },
            colors = itemColors,
            modifier = Modifier.testTag("nav-settings"),
        )
    }
}
