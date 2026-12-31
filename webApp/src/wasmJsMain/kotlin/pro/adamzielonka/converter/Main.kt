@file:OptIn(ExperimentalWasmJsInterop::class)

package pro.adamzielonka.converter

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import pro.adamzielonka.converter.platform.LocalStorageStore
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeViewport(viewportContainerId = "app") {
        App(LocalStorageStore())
    }
    hideLoadingIndicator()
    focusApp()
}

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
