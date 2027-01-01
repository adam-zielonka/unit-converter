@file:OptIn(ExperimentalWasmJsInterop::class)

package pro.adamzielonka.converter.platform

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.ClipEntry
import kotlin.js.ExperimentalWasmJsInterop

/** Browser local storage; every access is guarded because storage may be blocked or full. */
class LocalStorageStore(private val prefix: String = "unit-converter.") : KeyValueStore {
    override fun get(key: String): String? = storageGet(prefix + key)

    override fun set(key: String, value: String?) {
        if (value == null) storageRemove(prefix + key) else storageSet(prefix + key, value)
    }
}

private fun storageGet(key: String): String? =
    js("{ try { return window.localStorage.getItem(key); } catch (error) { return null; } }")

private fun storageSet(key: String, value: String): Unit =
    js("{ try { window.localStorage.setItem(key, value); } catch (error) { } }")

private fun storageRemove(key: String): Unit =
    js("{ try { window.localStorage.removeItem(key); } catch (error) { } }")

private fun localeDecimalSeparator(): String = js("(1.5).toLocaleString().charAt(1)")

private fun navigatorLanguage(): String = js("(navigator.language || 'en')")

private fun pickTextFile(maxBytes: Int, onText: (String) -> Unit, onError: () -> Unit): Unit = js(
    """{
        const input = document.createElement('input');
        input.type = 'file';
        input.accept = '.json,.yaml,.yml,application/json,application/yaml';
        input.onchange = () => {
            const file = input.files[0];
            if (!file) return;
            if (file.size > maxBytes) { onError(); return; }
            file.text().then((text) => onText(text), () => onError());
        };
        input.click();
    }""",
)

private fun downloadTextFile(fileName: String, content: String): Boolean = js(
    """{
        try {
            const link = document.createElement('a');
            link.href = URL.createObjectURL(new Blob([content], { type: 'application/json' }));
            link.download = fileName;
            link.click();
            setTimeout(() => URL.revokeObjectURL(link.href), 1000);
            return true;
        } catch (error) {
            return false;
        }
    }""",
)

actual fun systemDecimalSeparator(): Char = if (localeDecimalSeparator() == ",") ',' else '.'

actual fun systemLanguage(): String = navigatorLanguage().take(2).lowercase()

actual val dynamicColorAvailable: Boolean get() = false

@Composable
actual fun dynamicColorScheme(dark: Boolean): ColorScheme? = null

@Composable
actual fun rememberFileOpener(onResult: (FileResult) -> Unit): () -> Unit {
    val callback = rememberUpdatedState(onResult)
    return {
        pickTextFile(
            maxBytes = MAX_IMPORT_BYTES,
            onText = { callback.value(FileResult.Text(it)) },
            onError = { callback.value(FileResult.Failed) },
        )
    }
}

@Composable
actual fun rememberFileSaver(onResult: (saved: Boolean) -> Unit): (fileName: String, content: String) -> Unit {
    val callback = rememberUpdatedState(onResult)
    return { fileName, content -> callback.value(downloadTextFile(fileName, content)) }
}

actual fun plainTextClipEntry(text: String): ClipEntry = ClipEntry.withPlainText(text)

private fun applyPageTheme(dark: Boolean, color: String): Unit = js(
    """{
        document.documentElement.style.colorScheme = dark ? 'dark' : 'light';
        document.body.style.backgroundColor = color;
        const meta = document.querySelector('meta[name="theme-color"]');
        if (meta) meta.setAttribute('content', color);
    }""",
)

@Composable
actual fun PlatformThemeEffect(dark: Boolean, background: Long) {
    androidx.compose.runtime.LaunchedEffect(dark, background) {
        applyPageTheme(dark, "#" + (background and 0xFFFFFF).toString(16).padStart(6, '0'))
    }
}

// The browser's back button belongs to the page history; inside the app Escape goes back instead.
@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit
