package pro.adamzielonka.converter.i18n

import androidx.compose.runtime.staticCompositionLocalOf
import pro.adamzielonka.converter.core.expr.FormulaError
import pro.adamzielonka.converter.core.library.Palette
import pro.adamzielonka.converter.core.model.ConverterFileError
import pro.adamzielonka.converter.core.model.ConverterIssue

/**
 * Every text of the interface. To add a language, implement this interface, list the new object
 * in [Strings.ALL] and add `converters/translations/<code>.json` with the names of the built-in
 * converters and units; `docs/translating.md` has the details.
 */
interface Strings {
    val languageCode: String
    val languageName: String

    val appName: String
    val tagline: String

    val converters: String
    val manageConverters: String
    val settings: String
    val openMenu: String
    val back: String
    val moreOptions: String
    val close: String
    val cancel: String
    val save: String
    val delete: String
    val search: String

    val selectUnit: String
    val searchUnits: String
    val nothingFound: String
    val allUnits: String
    val swapUnits: String
    val copyResult: String
    fun copied(text: String): String
    /** How a screen reader says `∞`, the result at a value where the conversion divides by zero. */
    val infinity: String
    val approximately: String
    val keyBackspace: String
    val keyClear: String
    val keySign: String
    val keySeparator: String
    val editThisConverter: String
    val noConvertersTitle: String
    val noConvertersText: String

    val appearance: String
    val theme: String
    val themeSystem: String
    val themeLight: String
    val themeDark: String
    val colors: String
    fun paletteName(palette: Palette): String
    val numbers: String
    val decimalSeparator: String
    val separatorSystem: String
    val separatorDot: String
    val separatorComma: String
    val precision: String
    fun significantDigits(count: Int): String
    val groupDigits: String
    val groupDigitsDescription: String
    val language: String
    val languageSystem: String
    val about: String
    val version: String
    val website: String
    val sourceCode: String
    val webVersion: String

    val newConverter: String
    val importFromFile: String
    val moveUp: String
    val moveDown: String
    val edit: String
    val duplicate: String
    val exportToFile: String
    val removeFromList: String
    val restoreOriginal: String
    val kindCustom: String
    val kindModified: String
    fun unitCount(count: Int): String
    val hiddenConverters: String
    val restore: String
    val restoreDefaults: String
    val restoreDefaultsText: String
    fun deleteConverterTitle(name: String): String
    fun restoreOriginalTitle(name: String): String
    val restoreOriginalText: String
    val deleteConverterText: String
    fun copyOf(name: String): String
    fun imported(name: String): String
    fun exported(name: String): String
    val exportFailed: String
    val fileUnreadable: String

    val editConverter: String
    val converterName: String
    val namesLanguage: String
    val addLanguage: String
    val languageCodeLabel: String
    val icon: String
    val moreIcons: String
    val fewerIcons: String
    val units: String
    val addUnit: String
    val unitOrder: String
    val defaultUnits: String
    val firstUnit: String
    val secondUnit: String
    /** [format] is the name of a notation, such as JSON. */
    fun editAs(format: String): String
    val apply: String
    val discardChangesTitle: String
    val discardChangesText: String
    val discard: String
    val keepEditing: String
    val unnamed: String

    val editUnit: String
    val symbol: String
    val unitName: String
    val prefixPlaceholderHint: String
    val relation: String
    val relationBase: String
    val relationFactor: String
    val relationFormula: String
    val relationBaseDescription: String
    fun factorLabel(symbol: String, base: String): String
    val factorHint: String
    val formulaLabel: String
    fun formulaHint(symbol: String, base: String): String
    val prefixes: String
    val allPrefixes: String
    val customPrefix: String
    val prefixPower: String
    val prefixPowerLinear: String
    val prefixPowerSquare: String
    val prefixPowerCubic: String
    val deleteUnit: String
    val baseUnitBadge: String

    fun issue(issue: ConverterIssue): String
    fun formulaError(error: FormulaError): String
    fun fileError(error: ConverterFileError): String

    companion object {
        /** In the order of the language list: by the language's own name, Latin script first. */
        val ALL: List<Strings> = listOf(
            CzechStrings,
            GermanStrings,
            EnglishStrings,
            SpanishStrings,
            FrenchStrings,
            ItalianStrings,
            DutchStrings,
            PolishStrings,
            PortugueseStrings,
            SlovakStrings,
            SwedishStrings,
            TurkishStrings,
            UkrainianStrings,
            JapaneseStrings,
            ChineseStrings,
            KoreanStrings,
        )

        /** The strings for [languageCode], English when the language is not translated. */
        fun forLanguage(languageCode: String): Strings = ALL.firstOrNull { it.languageCode == languageCode } ?: EnglishStrings
    }
}

val LocalStrings = staticCompositionLocalOf<Strings> { EnglishStrings }
