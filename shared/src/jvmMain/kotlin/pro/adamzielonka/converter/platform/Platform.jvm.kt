package pro.adamzielonka.converter.platform

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ClipEntry
import java.awt.datatransfer.StringSelection
import java.text.DecimalFormatSymbols
import java.util.Locale

// The JVM target exists to run the interface tests quickly; it has no file dialogs.

actual fun systemDecimalSeparator(): Char = DecimalFormatSymbols.getInstance().decimalSeparator

actual fun systemLanguage(): String = Locale.getDefault().language

actual val dynamicColorAvailable: Boolean get() = false

@Composable
actual fun dynamicColorScheme(dark: Boolean): ColorScheme? = null

@Composable
actual fun rememberFileOpener(onResult: (FileResult) -> Unit): () -> Unit = { onResult(FileResult.Failed) }

@Composable
actual fun rememberFileSaver(onResult: (saved: Boolean) -> Unit): (fileName: String, content: String) -> Unit =
    { _, _ -> onResult(false) }

@OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
actual fun plainTextClipEntry(text: String): ClipEntry = ClipEntry(StringSelection(text))

@Composable
actual fun PlatformThemeEffect(dark: Boolean, background: Long) = Unit

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
