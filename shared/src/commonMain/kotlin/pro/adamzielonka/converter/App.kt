package pro.adamzielonka.converter

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import pro.adamzielonka.converter.i18n.LocalStrings
import pro.adamzielonka.converter.platform.KeyValueStore
import pro.adamzielonka.converter.platform.PlatformBackHandler
import pro.adamzielonka.converter.ui.components.LocalSnackbar
import pro.adamzielonka.converter.ui.converter.ConverterScreen
import pro.adamzielonka.converter.ui.editor.EditorScreen
import pro.adamzielonka.converter.ui.library.LibraryScreen
import pro.adamzielonka.converter.ui.settings.SettingsScreen
import pro.adamzielonka.converter.ui.theme.AppTheme

/** Addresses the app links to. */
object Links {
    const val SOURCE_CODE = "https://github.com/adam-zielonka/unit-converter"
    const val WEB_VERSION = "https://adam-zielonka.github.io/unit-converter/"
}

/**
 * The whole application. [store] keeps settings and converters between launches;
 * [legacy] reads what version 1 left behind and is called at most once.
 */
@Composable
fun App(store: KeyValueStore, legacy: () -> LegacyData? = { null }) {
    AppContent(viewModel { AppViewModel(store, legacy) })
}

@Composable
fun AppContent(viewModel: AppViewModel) {
    val snackbar = remember { SnackbarHostState() }
    CompositionLocalProvider(LocalStrings provides viewModel.strings, LocalSnackbar provides snackbar) {
        AppTheme(viewModel.settings) {
            PlatformBackHandler(enabled = viewModel.canGoBack) { viewModel.back() }
            Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
                AnimatedContent(
                    targetState = viewModel.screen,
                    transitionSpec = {
                        val forward = targetState.depth >= initialState.depth
                        val enter = fadeIn(tween(220, delayMillis = 60)) +
                            slideInHorizontally(tween(280)) { width -> (if (forward) width else -width) / 12 }
                        enter togetherWith fadeOut(tween(120))
                    },
                ) { screen ->
                    when (screen) {
                        Screen.Converter -> ConverterScreen(viewModel)
                        Screen.Settings -> SettingsScreen(viewModel)
                        Screen.Library -> LibraryScreen(viewModel)
                        Screen.Editor -> EditorScreen(viewModel)
                    }
                }
            }
        }
    }
}

/** How far a screen is from the start screen, to pick the direction of the transition. */
private val Screen.depth: Int
    get() = when (this) {
        Screen.Converter -> 0
        Screen.Settings, Screen.Library -> 1
        Screen.Editor -> 2
    }
