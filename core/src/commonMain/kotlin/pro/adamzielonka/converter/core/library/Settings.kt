package pro.adamzielonka.converter.core.library

import kotlinx.serialization.Serializable
import pro.adamzielonka.converter.core.format.NumberFormat
import pro.adamzielonka.converter.core.model.TextFormat

@Serializable
enum class ThemeMode { System, Light, Dark }

@Serializable
enum class Palette {
    /** Colors of the device wallpaper; falls back to [Blue] where the system does not provide them. */
    Dynamic, Blue, Red, Green, Grey, Yellow
}

@Serializable
enum class DecimalSeparator { System, Dot, Comma }

@Serializable
data class Settings(
    val themeMode: ThemeMode = ThemeMode.System,
    val palette: Palette = Palette.Dynamic,
    /** A language code such as `pl`, or null to follow the system. */
    val language: String? = null,
    val decimalSeparator: DecimalSeparator = DecimalSeparator.System,
    val significantDigits: Int = NumberFormat.DEFAULT_SIGNIFICANT_DIGITS,
    val groupDigits: Boolean = true,
    /** The notation the editor shows a converter in when it is edited as text. */
    val textFormat: TextFormat = TextFormat.Json,
) {
    fun numberFormat(systemSeparator: Char): NumberFormat = NumberFormat(
        significantDigits = significantDigits.coerceIn(1, 30),
        decimalSeparator = when (decimalSeparator) {
            DecimalSeparator.System -> systemSeparator
            DecimalSeparator.Dot -> '.'
            DecimalSeparator.Comma -> ','
        },
        grouping = groupDigits,
    )
}
