package pro.adamzielonka.converter.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.testTag
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import pro.adamzielonka.converter.core.model.ConverterIcons
import pro.adamzielonka.converter.ui.icons.AppIcons

/** The one snackbar host of the app, so a message survives moving between screens. */
val LocalSnackbar = staticCompositionLocalOf { SnackbarHostState() }

/** Width at which the navigation stays on screen next to the content. */
val WIDE_LAYOUT = 840.dp

/** Keeps content readable on wide screens by centering it in a column of limited width. */
@Composable
fun CenteredContent(modifier: Modifier = Modifier, maxWidth: Dp = 720.dp, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Box(Modifier.widthIn(max = maxWidth).fillMaxWidth(), content = content)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(start = 4.dp, top = 24.dp, bottom = 8.dp).semantics { heading() },
    )
}

@Composable
fun AppIconButton(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    IconButton(onClick = onClick, modifier = modifier, enabled = enabled) {
        Icon(icon, contentDescription = description)
    }
}

/** An icon on a tinted disc, used wherever a converter is listed. */
@Composable
fun ConverterBadge(icon: String?, modifier: Modifier = Modifier, size: Dp = 40.dp, selected: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier.size(size).background(if (selected) colors.primary else colors.secondaryContainer, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            converterIcon(icon),
            contentDescription = null,
            tint = if (selected) colors.onPrimary else colors.onSecondaryContainer,
            modifier = Modifier.size(size * 0.55f),
        )
    }
}

fun converterIcon(name: String?): ImageVector = when (name) {
    "length" -> AppIcons.Straighten
    "area" -> AppIcons.AspectRatio
    "volume" -> AppIcons.WaterDrop
    "mass" -> AppIcons.Scale
    "temperature" -> AppIcons.DeviceThermostat
    "speed" -> AppIcons.Speed
    "time" -> AppIcons.Schedule
    "data" -> AppIcons.Database
    "power" -> AppIcons.Bolt
    "pressure" -> AppIcons.Compress
    "energy" -> AppIcons.BatteryChargingFull
    "force" -> AppIcons.FitnessCenter
    "angle" -> AppIcons.Architecture
    "frequency" -> AppIcons.GraphicEq
    "data-rate" -> AppIcons.NetworkCheck
    "fuel" -> AppIcons.LocalGasStation
    "science" -> AppIcons.Science
    "electricity" -> AppIcons.Power
    "light" -> AppIcons.Lightbulb
    "sound" -> AppIcons.VolumeUp
    "music" -> AppIcons.MusicNote
    "flow" -> AppIcons.Water
    "humidity" -> AppIcons.HumidityPercentage
    "weight" -> AppIcons.Weight
    "height" -> AppIcons.Height
    "geometry" -> AppIcons.SquareFoot
    "cube" -> AppIcons.DeployedCode
    "shapes" -> AppIcons.Category
    "calculator" -> AppIcons.Calculate
    "percent" -> AppIcons.Percent
    "microscope" -> AppIcons.Biotech
    "rocket" -> AppIcons.RocketLaunch
    "planet" -> AppIcons.Planet
    "earth" -> AppIcons.Public
    "gear" -> AppIcons.Settings
    "tools" -> AppIcons.Build
    "chip" -> AppIcons.Memory
    "screen" -> AppIcons.DesktopWindows
    "wireless" -> AppIcons.Wifi
    "text" -> AppIcons.TextFields
    "paper" -> AppIcons.Description
    "camera" -> AppIcons.PhotoCamera
    "color" -> AppIcons.Palette
    "sun" -> AppIcons.LightMode
    "cloud" -> AppIcons.Cloud
    "snow" -> AppIcons.AcUnit
    "fire" -> AppIcons.LocalFireDepartment
    "wind" -> AppIcons.Air
    "solar" -> AppIcons.SolarPower
    "leaf" -> AppIcons.Eco
    "tree" -> AppIcons.Park
    "mountain" -> AppIcons.Landscape
    "farm" -> AppIcons.Agriculture
    "pet" -> AppIcons.Pets
    "barrel" -> AppIcons.OilBarrel
    "plane" -> AppIcons.Flight
    "car" -> AppIcons.DirectionsCar
    "charging" -> AppIcons.EvStation
    "boat" -> AppIcons.Sailing
    "anchor" -> AppIcons.Anchor
    "train" -> AppIcons.Train
    "bicycle" -> AppIcons.DirectionsBike
    "truck" -> AppIcons.LocalShipping
    "map" -> AppIcons.Map
    "compass" -> AppIcons.Explore
    "running" -> AppIcons.DirectionsRun
    "ball" -> AppIcons.SportsSoccer
    "heart" -> AppIcons.Favorite
    "pulse" -> AppIcons.Cardiology
    "medicine" -> AppIcons.Pill
    "syringe" -> AppIcons.Syringe
    "blood" -> AppIcons.Bloodtype
    "baby" -> AppIcons.ChildCare
    "eye" -> AppIcons.Visibility
    "person" -> AppIcons.Person
    "shoe" -> AppIcons.Steps
    "home" -> AppIcons.Home
    "building" -> AppIcons.Apartment
    "clothing" -> AppIcons.Checkroom
    "diamond" -> AppIcons.Diamond
    "money" -> AppIcons.Payments
    "shopping" -> AppIcons.ShoppingCart
    "savings" -> AppIcons.Savings
    "exchange" -> AppIcons.CurrencyExchange
    "work" -> AppIcons.Work
    "school" -> AppIcons.School
    "book" -> AppIcons.MenuBook
    "game" -> AppIcons.SportsEsports
    "calendar" -> AppIcons.CalendarMonth
    "timer" -> AppIcons.Timer
    "box" -> AppIcons.Package2
    "kitchen" -> AppIcons.Restaurant
    "cooking" -> AppIcons.Skillet
    "coffee" -> AppIcons.LocalCafe
    "drink" -> AppIcons.LocalBar
    "glass" -> AppIcons.WaterFull
    "cake" -> AppIcons.Cake
    "fruit" -> AppIcons.Nutrition
    "star" -> AppIcons.Star
    else -> AppIcons.SwapHoriz
}

/** Icons offered in the editor, in the order of [ConverterIcons.ALL]. */
val selectableIcons: List<String> get() = ConverterIcons.ALL

/** The app's mark: two overlapping set squares, as on the launcher icon. Its colors do not follow the theme. */
@Composable
fun AppLogo(modifier: Modifier = Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        // The artwork is defined in a 512 x 512 space, like the launcher icon.
        val scale = size.minDimension / 512f
        fun path(vararg points: Float) = androidx.compose.ui.graphics.Path().apply {
            moveTo(points[0] * scale, points[1] * scale)
            for (index in 2 until points.size step 2) lineTo(points[index] * scale, points[index + 1] * scale)
            close()
        }
        fun triangle(fill: Color, outline: Color, vararg points: Float) {
            val shape = path(*points)
            drawPath(shape, fill)
            drawPath(shape, outline, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 26f * scale))
        }
        fun ticks(color: Color, width: Float, vararg lines: Float) {
            for (index in lines.indices step 4) {
                drawLine(
                    color,
                    androidx.compose.ui.geometry.Offset(lines[index] * scale, lines[index + 1] * scale),
                    androidx.compose.ui.geometry.Offset(lines[index + 2] * scale, lines[index + 3] * scale),
                    strokeWidth = width * scale,
                )
            }
        }
        val blue = Color(0xFF1565C0)
        val green = Color(0xFF2E7D32)
        triangle(Color(0xFF64B5F6), blue, 168f, 34f, 42f, 476f, 462f, 366f)
        ticks(blue, 18f, 118f, 264f, 196f, 286f, 110f, 316f, 266f, 358f, 94f, 372f, 168f, 390f)
        triangle(Color(0xFF77D478), green, 48f, 168f, 430f, 64f, 470f, 474f)
        ticks(green, 22f, 166f, 240f, 204f, 186f, 214f, 274f, 292f, 162f, 266f, 306f, 300f, 256f, 312f, 342f, 392f, 232f, 364f, 380f, 402f, 328f)
    }
}

/**
 * What a conversion shows at the value where it divides by zero: 0 l/100 km is infinitely many
 * miles per gallon.
 */
const val INFINITY = "∞"

/**
 * Prepares a formatted number for display: an exponent written with superscript characters
 * (`×10⁻¹²`) is drawn with raised ordinary digits, because not every font has those characters.
 */
fun numberText(text: String): androidx.compose.ui.text.AnnotatedString {
    if (text.none { it in SUPERSCRIPTS }) return androidx.compose.ui.text.AnnotatedString(text)
    val raised = androidx.compose.ui.text.SpanStyle(
        baselineShift = androidx.compose.ui.text.style.BaselineShift.Superscript,
        fontSize = androidx.compose.ui.unit.TextUnit(0.62f, androidx.compose.ui.unit.TextUnitType.Em),
    )
    return androidx.compose.ui.text.buildAnnotatedString {
        for (char in text) {
            val index = SUPERSCRIPTS.indexOf(char)
            if (index < 0) {
                append(char)
            } else {
                pushStyle(raised)
                append(ORDINARY[index])
                pop()
            }
        }
    }
}

private const val SUPERSCRIPTS = "⁰¹²³⁴⁵⁶⁷⁸⁹⁻"
private const val ORDINARY = "0123456789\u2212"

/** The frame of every screen but the first: a title, a way back and room for actions. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun SubScreen(
    title: String,
    onBack: () -> Unit,
    backIcon: ImageVector = AppIcons.ArrowBack,
    backDescription: String,
    actions: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit = {},
    floatingActionButton: @Composable () -> Unit = {},
    content: @Composable (androidx.compose.foundation.layout.PaddingValues) -> Unit,
) {
    val scroll = androidx.compose.material3.TopAppBarDefaults.pinnedScrollBehavior()
    androidx.compose.material3.Scaffold(
        modifier = Modifier.nestedScroll(scroll.nestedScrollConnection),
        snackbarHost = { androidx.compose.material3.SnackbarHost(LocalSnackbar.current) },
        floatingActionButton = floatingActionButton,
        topBar = {
            androidx.compose.material3.TopAppBar(
                title = { Text(title, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                navigationIcon = { AppIconButton(backIcon, backDescription, onBack, Modifier.testTag("back")) },
                actions = actions,
                scrollBehavior = scroll,
            )
        },
        content = content,
    )
}

/** A group of related rows on one rounded surface. */
@Composable
fun Group(modifier: Modifier = Modifier, content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    androidx.compose.material3.Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        modifier = modifier.fillMaxWidth(),
    ) {
        androidx.compose.foundation.layout.Column(Modifier.padding(vertical = 8.dp), content = content)
    }
}

/** A row of options of which exactly one is chosen. */
@Composable
fun <T> Choice(options: List<T>, selected: T, label: (T) -> String, tag: (T) -> String, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { index, option ->
            SegmentedButton(
                selected = option == selected,
                onClick = { onSelect(option) },
                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                icon = {},
                modifier = Modifier.testTag(tag(option)),
            ) {
                Text(label(option), maxLines = 1)
            }
        }
    }
}

/** A dialog for forms: a title, scrolling content and buttons that stay in view. */
@Composable
fun FormDialog(
    title: String,
    onDismiss: () -> Unit,
    confirmText: String,
    onConfirm: () -> Unit,
    confirmEnabled: Boolean = true,
    dismissText: String,
    extraAction: @Composable (() -> Unit)? = null,
    scrollable: Boolean = true,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit,
) {
    androidx.compose.ui.window.Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
    ) {
        androidx.compose.material3.Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.padding(16.dp).widthIn(max = 560.dp).fillMaxWidth().testTag("dialog"),
        ) {
            androidx.compose.foundation.layout.Column(Modifier.padding(top = 24.dp, bottom = 16.dp)) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.padding(horizontal = 24.dp).semantics { heading() },
                )
                val body = Modifier.weight(1f, fill = false).padding(horizontal = 24.dp).padding(top = 16.dp)
                androidx.compose.foundation.layout.Column(
                    if (scrollable) body.verticalScroll(androidx.compose.foundation.rememberScrollState()) else body,
                    content = content,
                )
                androidx.compose.foundation.layout.Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    extraAction?.invoke()
                    androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                    androidx.compose.material3.TextButton(onClick = onDismiss, modifier = Modifier.testTag("dialog-dismiss")) { Text(dismissText) }
                    androidx.compose.material3.TextButton(onClick = onConfirm, enabled = confirmEnabled, modifier = Modifier.testTag("dialog-confirm")) {
                        Text(confirmText)
                    }
                }
            }
        }
    }
}

/** A yes/no question about something that cannot be undone. */
@Composable
fun ConfirmDialog(title: String, text: String, confirmText: String, dismissText: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onConfirm, modifier = Modifier.testTag("confirm")) { Text(confirmText) }
        },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text(dismissText) } },
    )
}
