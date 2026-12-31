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

/** Gives the keyboard to the app at once, so a number can be typed without clicking the page first. */
private fun focusApp(): Unit = js(
    """{
        setTimeout(() => {
            const find = (root) => {
                for (const element of root.querySelectorAll('*')) {
                    if (element.tagName === 'CANVAS') return element;
                    const inside = element.shadowRoot && find(element.shadowRoot);
                    if (inside) return inside;
                }
                return null;
            };
            const canvas = find(document.getElementById('app'));
            if (canvas) canvas.focus();
        }, 0);
    }""",
)
