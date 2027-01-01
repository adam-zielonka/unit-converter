package pro.adamzielonka.converter.ui.editor

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import pro.adamzielonka.converter.core.model.ConverterDefinition
import pro.adamzielonka.converter.core.model.ConverterFileError
import pro.adamzielonka.converter.core.model.ConverterFileException
import pro.adamzielonka.converter.core.model.ConverterText
import pro.adamzielonka.converter.core.model.TextFormat
import pro.adamzielonka.converter.i18n.LocalStrings
import pro.adamzielonka.converter.ui.components.Choice
import pro.adamzielonka.converter.ui.components.FormDialog

/**
 * Edits the whole converter as text, in JSON or in YAML. Switching rewrites the text in the other
 * notation, which is only possible while the text can be read; [onFormat] is told what was chosen.
 */
@Composable
fun TextDialog(
    definition: ConverterDefinition,
    initialFormat: TextFormat,
    onFormat: (TextFormat) -> Unit,
    onApply: (ConverterDefinition) -> Unit,
    onDismiss: () -> Unit,
) {
    val strings = LocalStrings.current
    var format by remember { mutableStateOf(initialFormat) }
    var text by remember { mutableStateOf(ConverterText.encode(definition, initialFormat)) }
    var error by remember { mutableStateOf<ConverterFileError?>(null) }
    val colors = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) SyntaxColors.Dark else SyntaxColors.Light

    FormDialog(
        title = strings.editAs(format.label),
        onDismiss = onDismiss,
        confirmText = strings.apply,
        onConfirm = {
            try {
                onApply(ConverterText.decodeUnchecked(text, format))
            } catch (exception: ConverterFileException) {
                error = exception.error
            }
        },
        dismissText = strings.cancel,
        scrollable = false,
    ) {
        Choice(
            options = TextFormat.entries,
            selected = format,
            label = { it.label },
            tag = { "format-${it.name}" },
            onSelect = { target ->
                try {
                    text = ConverterText.convert(text, format, target)
                    format = target
                    error = null
                    onFormat(target)
                } catch (exception: ConverterFileException) {
                    error = exception.error
                }
            },
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = text,
            onValueChange = {
                text = it
                error = null
            },
            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
            visualTransformation = remember(format, colors) { SyntaxHighlight(format, colors) },
            // A keyboard that corrects words or turns quotes into typographic ones breaks the text.
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.None, autoCorrectEnabled = false),
            isError = error != null,
            supportingText = error?.let { problem -> { Text(describe(problem, strings.fileError(problem)), Modifier.testTag("text-error")) } },
            modifier = Modifier.fillMaxWidth().heightIn(min = 200.dp, max = 420.dp).testTag("json"),
        )
    }
}

/** What the reader said goes under the translated message: it names the line, which is what helps. */
private fun describe(error: ConverterFileError, message: String): String =
    if (error is ConverterFileError.NotAConverter && error.detail.isNotBlank()) "$message\n${error.detail}" else message
