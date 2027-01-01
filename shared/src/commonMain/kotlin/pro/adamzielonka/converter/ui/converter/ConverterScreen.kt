@file:OptIn(ExperimentalMaterial3Api::class)

package pro.adamzielonka.converter.ui.converter

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key as KeyboardKey
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import pro.adamzielonka.converter.AppViewModel
import pro.adamzielonka.converter.Conversion
import pro.adamzielonka.converter.Screen
import pro.adamzielonka.converter.core.model.ConverterUnit
import pro.adamzielonka.converter.i18n.LocalStrings
import pro.adamzielonka.converter.platform.PlatformBackHandler
import pro.adamzielonka.converter.platform.plainTextClipEntry
import pro.adamzielonka.converter.ui.components.AppIconButton
import pro.adamzielonka.converter.ui.components.INFINITY
import pro.adamzielonka.converter.ui.components.LocalSnackbar
import pro.adamzielonka.converter.ui.components.WIDE_LAYOUT
import pro.adamzielonka.converter.ui.components.numberText
import pro.adamzielonka.converter.ui.icons.AppIcons
import pro.adamzielonka.converter.ui.navigation.NavigationContent

/** Width from which the list of all units has a pane of its own. */
private val ALL_UNITS_PANE_FROM = 1160.dp
private val NAVIGATION_WIDTH = 300.dp
private val ALL_UNITS_WIDTH = 360.dp

/** Below this height the keypad goes next to the values instead of under them. */
private val SHORT_LAYOUT = 480.dp

/** In a tall window the values and the keypad stay together instead of stretching apart. */
private val MAX_CONTENT_HEIGHT = 880.dp

@Composable
fun ConverterScreen(viewModel: AppViewModel) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val wide = maxWidth >= WIDE_LAYOUT
        val allUnitsPane = maxWidth >= ALL_UNITS_PANE_FROM
        if (wide) {
            Row(Modifier.fillMaxSize()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.width(NAVIGATION_WIDTH).fillMaxHeight(),
                ) {
                    NavigationContent(
                        viewModel,
                        onNavigate = {},
                        modifier = Modifier.windowInsetsPadding(
                            WindowInsets.safeDrawing.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start),
                        ),
                    )
                }
                ConverterPane(viewModel, onMenu = null, allUnitsPane = allUnitsPane)
            }
        } else {
            val drawer = rememberDrawerState(DrawerValue.Closed)
            val scope = rememberCoroutineScope()
            PlatformBackHandler(enabled = drawer.isOpen) { scope.launch { drawer.close() } }
            ModalNavigationDrawer(
                drawerState = drawer,
                drawerContent = {
                    ModalDrawerSheet(drawerState = drawer) {
                        NavigationContent(viewModel, onNavigate = { scope.launch { drawer.close() } })
                    }
                },
            ) {
                ConverterPane(viewModel, onMenu = { scope.launch { drawer.open() } }, allUnitsPane = false)
            }
        }
    }
}

@Composable
private fun ConverterPane(viewModel: AppViewModel, onMenu: (() -> Unit)?, allUnitsPane: Boolean) {
    val strings = LocalStrings.current
    val conversion = viewModel.conversion
    var allUnitsSheet by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.surface,
        snackbarHost = { SnackbarHost(LocalSnackbar.current) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        conversion?.entry?.converter?.name?.get(viewModel.language) ?: strings.appName,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.testTag("converter-title"),
                    )
                },
                navigationIcon = {
                    if (onMenu != null) AppIconButton(AppIcons.Menu, strings.openMenu, onMenu, Modifier.testTag("open-menu"))
                },
                actions = {
                    if (conversion != null) {
                        if (!allUnitsPane) {
                            AppIconButton(AppIcons.FormatListBulleted, strings.allUnits, { allUnitsSheet = true }, Modifier.testTag("all-units"))
                        }
                        AppIconButton(AppIcons.Tune, strings.editThisConverter, { viewModel.editConverter(conversion.entry.id) })
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent),
            )
        },
    ) { padding ->
        if (conversion == null) {
            NoConverters(viewModel, Modifier.padding(padding))
        } else {
            Row(Modifier.padding(padding).fillMaxSize()) {
                ConversionArea(viewModel, conversion, Modifier.weight(1f).fillMaxHeight())
                if (allUnitsPane) {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(28.dp),
                        modifier = Modifier.width(ALL_UNITS_WIDTH).fillMaxHeight().padding(end = 16.dp, bottom = 16.dp),
                    ) {
                        AllUnitsList(viewModel, conversion, title = true, onPicked = {})
                    }
                }
            }
        }
    }

    if (allUnitsSheet && conversion != null && !allUnitsPane) {
        ModalBottomSheet(
            onDismissRequest = { allUnitsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            AllUnitsList(viewModel, conversion, title = true, onPicked = { allUnitsSheet = false })
        }
    }
}

@Composable
private fun NoConverters(viewModel: AppViewModel, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    Column(
        modifier.fillMaxSize().padding(32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(strings.noConvertersTitle, style = MaterialTheme.typography.headlineSmall)
        Text(
            strings.noConvertersText,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        FilledTonalButton(onClick = { viewModel.open(Screen.Library) }) { Text(strings.manageConverters) }
    }
}

/** The two values and the keypad, arranged for the space there is. */
@Composable
private fun ConversionArea(viewModel: AppViewModel, conversion: Conversion, modifier: Modifier = Modifier) {
    val strings = LocalStrings.current
    val snackbar = LocalSnackbar.current
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var pickingTop by remember { mutableStateOf<Boolean?>(null) }
    val focus = remember { FocusRequester() }
    val separator = viewModel.numberFormat.decimalSeparator

    val copy: () -> Unit = {
        val result = conversion.result
        if (result != null) {
            // What is copied can be pasted into a calculation: no grouping spaces, and `1.5E15` instead of `1.5×10¹⁵`.
            val number = if ('×' in result.text) result.plain.replace('.', separator) else result.text.replace("\u00A0", "")
            scope.launch {
                clipboard.setClipEntry(plainTextClipEntry(number))
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar(strings.copied("$number ${conversion.output.symbol}"))
            }
        }
    }
    val onKey: (Key) -> Unit = { key ->
        when (key) {
            is Key.Digit -> viewModel.type { it.appendDigit(key.digit) }
            Key.Separator -> viewModel.type { it.appendSeparator() }
            Key.Sign -> viewModel.type { it.toggleSign() }
            Key.Backspace -> viewModel.type { it.backspace() }
            Key.Clear -> viewModel.type { it.clear() }
            Key.Swap -> viewModel.swapUnits()
            Key.Copy -> copy()
        }
    }

    LaunchedEffect(Unit) { focus.requestFocus() }

    BoxWithConstraints(
        modifier
            .focusRequester(focus)
            .focusable()
            .onPreviewKeyEvent { event -> keyFor(event)?.let { onKey(it); true } ?: false },
        contentAlignment = Alignment.Center,
    ) {
        val short = maxHeight < SHORT_LAYOUT && maxWidth > maxHeight
        val values: @Composable (Modifier) -> Unit = { valuesModifier ->
            Values(
                conversion,
                onActivate = viewModel::activate,
                onPickUnit = { pickingTop = it },
                onSwap = viewModel::swapUnits,
                compact = short,
                modifier = valuesModifier,
            )
        }
        if (short) {
            Row(
                Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                values(Modifier.weight(1f).fillMaxHeight())
                Keypad(separator, onKey, Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            val keypadHeight = min(maxHeight * 0.54f, 400.dp)
            Column(
                Modifier.widthIn(max = 560.dp).heightIn(max = MAX_CONTENT_HEIGHT).fillMaxSize().padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                values(Modifier.weight(1f).fillMaxWidth())
                Keypad(separator, onKey, Modifier.fillMaxWidth().height(keypadHeight))
            }
        }
    }

    pickingTop?.let { top ->
        UnitPicker(
            units = conversion.entry.converter.units,
            selected = if (top) conversion.top else conversion.bottom,
            language = viewModel.language,
            onPick = {
                viewModel.setUnit(top, it.symbol)
                pickingTop = null
            },
            onDismiss = { pickingTop = null },
        )
    }
}

/** Maps a hardware key to the keypad key that does the same. */
private fun keyFor(event: KeyEvent): Key? {
    if (event.type != KeyEventType.KeyDown || event.isCtrlPressed || event.isAltPressed || event.isMetaPressed) return null
    return when (event.key) {
        KeyboardKey.Zero, KeyboardKey.NumPad0 -> Key.Digit('0')
        KeyboardKey.One, KeyboardKey.NumPad1 -> Key.Digit('1')
        KeyboardKey.Two, KeyboardKey.NumPad2 -> Key.Digit('2')
        KeyboardKey.Three, KeyboardKey.NumPad3 -> Key.Digit('3')
        KeyboardKey.Four, KeyboardKey.NumPad4 -> Key.Digit('4')
        KeyboardKey.Five, KeyboardKey.NumPad5 -> Key.Digit('5')
        KeyboardKey.Six, KeyboardKey.NumPad6 -> Key.Digit('6')
        KeyboardKey.Seven, KeyboardKey.NumPad7 -> Key.Digit('7')
        KeyboardKey.Eight, KeyboardKey.NumPad8 -> Key.Digit('8')
        KeyboardKey.Nine, KeyboardKey.NumPad9 -> Key.Digit('9')
        KeyboardKey.Period, KeyboardKey.Comma, KeyboardKey.NumPadDot, KeyboardKey.NumPadComma -> Key.Separator
        KeyboardKey.Minus, KeyboardKey.NumPadSubtract -> Key.Sign
        KeyboardKey.Backspace -> Key.Backspace
        KeyboardKey.Delete -> Key.Clear
        else -> null
    }
}

@Composable
private fun Values(
    conversion: Conversion,
    onActivate: (top: Boolean) -> Unit,
    onPickUnit: (top: Boolean) -> Unit,
    onSwap: () -> Unit,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val colors = MaterialTheme.colorScheme
    val gap = 8.dp
    Box(modifier, contentAlignment = Alignment.Center) {
        Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(gap)) {
            for (top in listOf(true, false)) {
                val isInput = top == conversion.topIsInput
                ValueCard(
                    tag = if (top) "top" else "bottom",
                    unit = if (top) conversion.top else conversion.bottom,
                    text = if (isInput) conversion.inputText else conversion.result?.text ?: INFINITY,
                    approximate = !isInput && conversion.result?.exact == false,
                    isInput = isInput,
                    compact = compact,
                    onActivate = { onActivate(top) },
                    onPickUnit = { onPickUnit(top) },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                )
            }
        }
        // The swap button sits on the seam between the cards, with a ring in the background color.
        Surface(
            onClick = onSwap,
            shape = CircleShape,
            color = colors.tertiaryContainer,
            contentColor = colors.onTertiaryContainer,
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 20.dp)
                .size(52.dp)
                .border(4.dp, colors.surface, CircleShape)
                .testTag("swap")
                .semantics { contentDescription = strings.swapUnits },
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(AppIcons.SwapVert, contentDescription = null, modifier = Modifier.size(26.dp))
            }
        }
    }
}

@Composable
private fun ValueCard(
    tag: String,
    unit: ConverterUnit,
    text: String,
    approximate: Boolean,
    isInput: Boolean,
    compact: Boolean,
    onActivate: () -> Unit,
    onPickUnit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val strings = LocalStrings.current
    val colors = MaterialTheme.colorScheme
    val language = LocalStrings.current.languageCode
    val container by animateColorAsState(if (isInput) colors.primaryContainer else colors.surfaceContainerLow)
    val content by animateColorAsState(if (isInput) colors.onPrimaryContainer else colors.onSurface)
    val padding: Dp = if (compact) 14.dp else 20.dp

    Surface(
        onClick = onActivate,
        shape = RoundedCornerShape(32.dp),
        color = container,
        contentColor = content,
        modifier = modifier.testTag("card-$tag"),
    ) {
        Column(Modifier.fillMaxSize().padding(PaddingValues(start = padding, end = padding, top = padding, bottom = padding))) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                UnitChip(
                    name = unit.name.label(language).ifEmpty { unit.symbol },
                    highlighted = isInput,
                    onClick = onPickUnit,
                    modifier = Modifier.weight(1f, fill = false).testTag("unit-$tag"),
                )
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (approximate) {
                    Text(
                        "≈",
                        style = MaterialTheme.typography.headlineSmall,
                        color = content.copy(alpha = 0.6f),
                        modifier = Modifier.padding(bottom = 6.dp).semantics { contentDescription = strings.approximately },
                    )
                }
                Text(
                    numberText(text),
                    style = MaterialTheme.typography.displayMedium,
                    maxLines = 1,
                    softWrap = false,
                    autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = if (compact) 36.sp else 48.sp, stepSize = 2.sp),
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .testTag("value-$tag")
                        .semantics { if (text == INFINITY) contentDescription = strings.infinity },
                )
                Text(
                    unit.symbol,
                    style = MaterialTheme.typography.titleLarge,
                    color = content.copy(alpha = 0.7f),
                    maxLines = 1,
                    modifier = Modifier.padding(bottom = 6.dp).testTag("symbol-$tag"),
                )
            }
        }
    }
}

/** The name of a unit as a button that opens the unit list. */
@Composable
private fun UnitChip(name: String, highlighted: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val strings = LocalStrings.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = if (highlighted) colors.primary else colors.secondaryContainer,
        contentColor = if (highlighted) colors.onPrimary else colors.onSecondaryContainer,
        modifier = modifier.semantics { contentDescription = "${strings.selectUnit}: $name" },
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 10.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                name,
                style = MaterialTheme.typography.labelLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(AppIcons.ExpandMore, contentDescription = null, modifier = Modifier.size(20.dp))
        }
    }
}
