package pro.adamzielonka.converter.platform

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.ClipEntry

/** Small persistent storage: shared preferences on Android, local storage in a browser. */
interface KeyValueStore {
    operator fun get(key: String): String?

    /** Stores [value], or removes the key when it is null. */
    operator fun set(key: String, value: String?)
}

class MemoryStore(private val values: MutableMap<String, String> = mutableMapOf()) : KeyValueStore {
    override fun get(key: String): String? = values[key]

    override fun set(key: String, value: String?) {
        if (value == null) values.remove(key) else values[key] = value
    }
}

sealed interface FileResult {
    data class Text(val content: String) : FileResult

    /** The file could not be read, or is far too large to be a converter. */
    data object Failed : FileResult
}

/** Files larger than this are refused before they are read into memory. */
const val MAX_IMPORT_BYTES = 1_000_000

expect fun systemDecimalSeparator(): Char

/** Two-letter code of the language the system is set to, e.g. `pl`. */
expect fun systemLanguage(): String

/** Whether the system can provide colors derived from the wallpaper. */
expect val dynamicColorAvailable: Boolean

@Composable
expect fun dynamicColorScheme(dark: Boolean): ColorScheme?

/** Returns a function that lets the user pick a text file; nothing is reported when they cancel. */
@Composable
expect fun rememberFileOpener(onResult: (FileResult) -> Unit): () -> Unit

/** Returns a function that saves text under a suggested file name, in a place the user chooses. */
@Composable
expect fun rememberFileSaver(onResult: (saved: Boolean) -> Unit): (fileName: String, content: String) -> Unit

expect fun plainTextClipEntry(text: String): ClipEntry

/** Tells the surrounding system (status bar, browser chrome) whether the app is drawn dark. */
@Composable
expect fun PlatformThemeEffect(dark: Boolean, background: Long)

/** Runs [onBack] instead of leaving the app when the system back gesture is used. */
@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)
