package pro.adamzielonka.converter.ui.converter

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import pro.adamzielonka.converter.i18n.LocalStrings
import pro.adamzielonka.converter.ui.icons.AppIcons

sealed interface Key {
    data class Digit(val digit: Char) : Key
    data object Separator : Key
    data object Sign : Key
    data object Backspace : Key
    data object Clear : Key
    data object Swap : Key
    data object Copy : Key
}

private enum class KeyStyle { Digit, Action, Emphasis }

/** Four rows of four keys: digits on the left, actions in the right column. */
@Composable
fun Keypad(decimalSeparator: Char, onKey: (Key) -> Unit, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val spacing = 8.dp

    @Composable
    fun androidx.compose.foundation.layout.RowScope.digit(char: Char) = KeyButton(char.toString(), null, char.toString(), "key-$char", KeyStyle.Digit) { onKey(Key.Digit(char)) }

    Column(modifier, verticalArrangement = Arrangement.spacedBy(spacing)) {
        val row = Modifier.fillMaxWidth().weight(1f)
        Row(row, horizontalArrangement = Arrangement.spacedBy(spacing)) {
            digit('7'); digit('8'); digit('9')
            KeyButton(null, AppIcons.Backspace, strings.keyBackspace, "key-backspace", KeyStyle.Action) { onKey(Key.Backspace) }
        }
        Row(row, horizontalArrangement = Arrangement.spacedBy(spacing)) {
            digit('4'); digit('5'); digit('6')
            KeyButton("C", null, strings.keyClear, "key-clear", KeyStyle.Emphasis) { onKey(Key.Clear) }
        }
        Row(row, horizontalArrangement = Arrangement.spacedBy(spacing)) {
            digit('1'); digit('2'); digit('3')
            KeyButton(null, AppIcons.SwapVert, strings.swapUnits, "key-swap", KeyStyle.Action) { onKey(Key.Swap) }
        }
        Row(row, horizontalArrangement = Arrangement.spacedBy(spacing)) {
            KeyButton("±", null, strings.keySign, "key-sign", KeyStyle.Digit) { onKey(Key.Sign) }
            digit('0')
            KeyButton(decimalSeparator.toString(), null, strings.keySeparator, "key-separator", KeyStyle.Digit) { onKey(Key.Separator) }
            KeyButton(null, AppIcons.ContentCopy, strings.copyResult, "key-copy", KeyStyle.Action) { onKey(Key.Copy) }
        }
    }
}

/** A key that is round at rest and squares off while pressed. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.KeyButton(
    label: String?,
    icon: ImageVector?,
    description: String,
    tag: String,
    style: KeyStyle,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val corner by animateDpAsState(if (pressed) 14.dp else 40.dp, spring(dampingRatio = 0.6f, stiffness = 900f))
    val (container, content) = when (style) {
        KeyStyle.Digit -> colors.surfaceContainerHigh to colors.onSurface
        KeyStyle.Action -> colors.secondaryContainer to colors.onSecondaryContainer
        KeyStyle.Emphasis -> colors.tertiaryContainer to colors.onTertiaryContainer
    }
    Surface(
        onClick = {
            haptics.performHapticFeedback(HapticFeedbackType.KeyboardTap)
            onClick()
        },
        modifier = Modifier.weight(1f).fillMaxHeight().testTag(tag).semantics {
            contentDescription = description
            role = Role.Button
        },
        shape = RoundedCornerShape(corner),
        color = container,
        contentColor = content,
        interactionSource = interaction,
    ) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
            } else {
                Text(label.orEmpty(), style = MaterialTheme.typography.headlineMedium, color = Color.Unspecified)
            }
        }
    }
}
