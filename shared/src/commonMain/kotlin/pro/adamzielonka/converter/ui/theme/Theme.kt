package pro.adamzielonka.converter.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import pro.adamzielonka.converter.core.library.Palette
import pro.adamzielonka.converter.core.library.Settings
import pro.adamzielonka.converter.core.library.ThemeMode
import pro.adamzielonka.converter.platform.PlatformThemeEffect
import pro.adamzielonka.converter.platform.dynamicColorScheme

@Composable
fun AppTheme(settings: Settings, content: @Composable () -> Unit) {
    val dark = when (settings.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val colors = when (settings.palette) {
        Palette.Dynamic -> dynamicColorScheme(dark) ?: fixedColorScheme(Palette.Blue, dark)
        else -> fixedColorScheme(settings.palette, dark)
    }
    PlatformThemeEffect(dark, colors.surface.toArgb().toLong() and 0xFFFFFFFF)
    MaterialTheme(colorScheme = colors, typography = AppTypography, shapes = AppShapes, content = content)
}

internal fun fixedColorScheme(palette: Palette, dark: Boolean): ColorScheme = when (palette) {
    Palette.Dynamic, Palette.Blue -> if (dark) Palettes.BlueDark else Palettes.BlueLight
    Palette.Red -> if (dark) Palettes.RedDark else Palettes.RedLight
    Palette.Green -> if (dark) Palettes.GreenDark else Palettes.GreenLight
    Palette.Grey -> if (dark) Palettes.GreyDark else Palettes.GreyLight
    Palette.Yellow -> if (dark) Palettes.YellowDark else Palettes.YellowLight
}

/** The color that stands for a palette in the settings. */
internal fun paletteSeed(palette: Palette): Color = when (palette) {
    Palette.Dynamic, Palette.Blue -> Palettes.BlueSeed
    Palette.Red -> Palettes.RedSeed
    Palette.Green -> Palettes.GreenSeed
    Palette.Grey -> Palettes.GreySeed
    Palette.Yellow -> Palettes.YellowSeed
}

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

/** The default type scale with heavier headings; digits keep a fixed width so values do not jump while typing. */
private val AppTypography = Typography().run {
    val tabular = "tnum"
    copy(
        displayLarge = displayLarge.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = tabular, letterSpacing = (-1).sp),
        displayMedium = displayMedium.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = tabular, letterSpacing = (-0.5).sp),
        displaySmall = displaySmall.copy(fontWeight = FontWeight.Medium, fontFeatureSettings = tabular),
        headlineLarge = headlineLarge.copy(fontWeight = FontWeight.SemiBold),
        headlineMedium = headlineMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = tabular),
        headlineSmall = headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = titleMedium.copy(fontWeight = FontWeight.SemiBold, fontFeatureSettings = tabular),
        labelLarge = labelLarge.copy(fontWeight = FontWeight.SemiBold),
    )
}
