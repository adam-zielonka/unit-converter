@file:OptIn(ExperimentalLayoutApi::class)

package pro.adamzielonka.converter.ui.editor

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pro.adamzielonka.converter.i18n.Strings
import pro.adamzielonka.converter.ui.components.ConverterBadge
import pro.adamzielonka.converter.ui.components.selectableIcons
import pro.adamzielonka.converter.ui.icons.AppIcons

/** Rows of icons shown until the rest is asked for, so the list of units stays close. */
private const val COLLAPSED_ROWS = 2
private val BADGE = 44.dp
private val GAP = 8.dp

/**
 * The icons shown in [COLLAPSED_ROWS] rows of [columns] places, the last place being left for the button
 * that shows the rest. The [selected] icon is always among them. All [icons] are returned when they fit.
 */
internal fun collapsedIcons(icons: List<String>, selected: String?, columns: Int): List<String> {
    val places = columns * COLLAPSED_ROWS
    if (icons.size <= places) return icons
    val first = icons.take(places - 1)
    return if (selected in first || selected !in icons) first else first.dropLast(1) + selected!!
}

/**
 * Lets the user choose one of the [selectableIcons]; [selected] may be a name the app does not know.
 * The full list closes again once an icon is chosen.
 */
@Composable
fun IconPicker(selected: String?, strings: Strings, modifier: Modifier = Modifier, onSelect: (String) -> Unit) {
    var expanded by rememberSaveable { mutableStateOf(false) }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val columns = ((maxWidth + GAP) / (BADGE + GAP)).toInt().coerceAtLeast(2)
        val collapsed = collapsedIcons(selectableIcons, selected, columns)
        val collapsible = collapsed.size < selectableIcons.size
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(GAP),
            verticalArrangement = Arrangement.spacedBy(GAP),
            modifier = Modifier.animateContentSize().selectableGroup(),
        ) {
            for (icon in if (expanded) selectableIcons else collapsed) {
                key(icon) {
                    ConverterBadge(
                        icon,
                        selected = icon == selected,
                        size = BADGE,
                        modifier = Modifier
                            .clip(CircleShape)
                            .selectable(icon == selected, role = Role.RadioButton) {
                                onSelect(icon)
                                expanded = false
                            }
                            .testTag("icon-$icon")
                            .semantics { contentDescription = icon },
                    )
                }
            }
            if (collapsible) {
                val colors = MaterialTheme.colorScheme
                Box(
                    Modifier
                        .size(BADGE)
                        .clip(CircleShape)
                        .border(1.dp, colors.outlineVariant, CircleShape)
                        .clickable(role = Role.Button) { expanded = !expanded }
                        .testTag("icons-toggle")
                        .semantics { contentDescription = if (expanded) strings.fewerIcons else strings.moreIcons },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        if (expanded) AppIcons.KeyboardArrowUp else AppIcons.MoreHoriz,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
