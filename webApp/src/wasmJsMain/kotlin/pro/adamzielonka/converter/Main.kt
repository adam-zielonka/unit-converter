@file:OptIn(ExperimentalWasmJsInterop::class)

package pro.adamzielonka.converter

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.platform.Font
import androidx.compose.ui.window.ComposeViewport
import kotlinx.coroutines.launch
import pro.adamzielonka.converter.platform.LocalStorageStore
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport(viewportContainerId = "app") {
        LanguageNameFonts()
        App(LocalStorageStore())
    }
    hideLoadingIndicator()
    focusApp()
}

/**
 * The language list names Japanese, Chinese and Korean in their own scripts, which the built-in
 * font lacks. Compose would fetch such characters from Google Fonts; these three small fonts
 * (made by `tools/fonts/language-names.sh`) hold just those names, so that opening the settings
 * asks no other server for anything.
 */
@Composable
private fun LanguageNameFonts() {
    val resolver = LocalFontFamilyResolver.current
    val scope = rememberCoroutineScope()
    LaunchedEffect(resolver) {
        for (language in listOf("ja", "zh", "ko")) {
            fetchBytes("fonts/language-$language.otf") { bytes ->
                val data = ByteArray(byteCount(bytes)) { byteAt(bytes, it) }
                scope.launch { resolver.preload(FontFamily(Font("language-$language", data))) }
            }
        }
    }
}

/** Hands the file to [onBytes] as an `Int8Array`; a file that cannot be fetched is skipped. */
private fun fetchBytes(url: String, onBytes: (JsAny) -> Unit): Unit = js(
    """{
        fetch(url)
            .then((response) => (response.ok ? response.arrayBuffer() : null))
            .then((buffer) => { if (buffer) onBytes(new Int8Array(buffer)); })
            .catch(() => {});
    }""",
)

private fun byteCount(bytes: JsAny): Int = js("bytes.length")

private fun byteAt(bytes: JsAny, index: Int): Byte = js("bytes[index]")

private fun hideLoadingIndicator(): Unit = js("{ const element = document.getElementById('loading'); if (element) element.remove(); }")

/**
 * Gives the keyboard to the app at once, so a number can be typed without clicking the page first.
 * On a slow connection the canvas appears some time after the app has started, so this keeps trying
 * for a while, and stops as soon as anything has the keyboard.
 */
private fun focusApp(): Unit = js(
    """{
        const find = (root) => {
            for (const element of root.querySelectorAll('*')) {
                if (element.tagName === 'CANVAS') return element;
                const inside = element.shadowRoot && find(element.shadowRoot);
                if (inside) return inside;
            }
            return null;
        };
        const nothingFocused = () => !document.activeElement || document.activeElement === document.body;
        const started = Date.now();
        const attempt = () => {
            if (!nothingFocused()) return;
            const canvas = find(document.getElementById('app'));
            if (canvas) canvas.focus();
            if (nothingFocused() && Date.now() - started < 15000) setTimeout(attempt, 50);
        };
        setTimeout(attempt, 0);
    }""",
)
