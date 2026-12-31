package pro.adamzielonka.converter.core.legacy

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonObject
import pro.adamzielonka.converter.core.library.DecimalSeparator
import pro.adamzielonka.converter.core.library.Palette
import pro.adamzielonka.converter.core.library.Settings
import pro.adamzielonka.converter.core.model.Converter
import pro.adamzielonka.converter.core.model.ConverterDefinition
import pro.adamzielonka.converter.core.model.ConverterFormatException
import pro.adamzielonka.converter.core.model.ConverterIssue
import pro.adamzielonka.converter.core.model.ConverterJson

/** The settings Unit Converter 1.x kept in shared preferences; null where nothing was stored. */
data class LegacyPreferences(
    /** 0 blue, 1 red, 2 green, 3 grey, 4 yellow. */
    val theme: Int? = null,
    val decimalSeparator: String? = null,
    /** Empty for the system language. */
    val language: String? = null,
)

class LegacyImport(val converters: List<ConverterDefinition>, val settings: Settings)

/** Carries the user's own converters and settings over from Unit Converter 1.x. */
object LegacyMigration {

    private val shipped: List<LegacyMeasure> by lazy {
        LegacyConverterFiles.files.values.mapNotNull(::parse)
    }

    /**
     * @param measureFiles contents of the `user_*.json` files the old app kept for each converter.
     * A file that still equals a converter shipped with 1.x is dropped, because the corrected
     * built-in converter takes its place; anything the user created or edited is kept.
     */
    fun migrate(measureFiles: List<String>, preferences: LegacyPreferences, settings: Settings = Settings()): LegacyImport {
        val converters = measureFiles
            .mapNotNull(::parse)
            .filterNot { it in shipped }
            .mapNotNull { usable(LegacyConverter.toDefinition(it)) }
        return LegacyImport(converters, migrate(preferences, settings))
    }

    private fun migrate(preferences: LegacyPreferences, settings: Settings): Settings = settings.copy(
        palette = when (preferences.theme) {
            1 -> Palette.Red
            2 -> Palette.Green
            3 -> Palette.Grey
            4 -> Palette.Yellow
            else -> settings.palette
        },
        decimalSeparator = when (preferences.decimalSeparator) {
            "." -> DecimalSeparator.Dot
            "," -> DecimalSeparator.Comma
            else -> settings.decimalSeparator
        },
        language = preferences.language?.takeIf { it.isNotEmpty() } ?: settings.language,
    )

    private fun parse(text: String): LegacyMeasure? = try {
        (ConverterJson.json.parseToJsonElement(text) as? JsonObject)?.let(LegacyConverter::parse)
    } catch (_: SerializationException) {
        null
    }

    /**
     * The old app accepted units the current one rejects (an empty symbol, a zero factor).
     * Rather than losing the whole converter, such units are left out.
     */
    private fun usable(definition: ConverterDefinition): ConverterDefinition? {
        var current = definition
        repeat(MAX_REPAIRS) {
            try {
                Converter.of(current)
                return current
            } catch (exception: ConverterFormatException) {
                val broken = exception.issues.mapNotNull(::symbolOf).toSet()
                val emptyIndexes = exception.issues.filterIsInstance<ConverterIssue.EmptySymbol>().map { it.unitIndex }.toSet()
                val duplicates = exception.issues.filterIsInstance<ConverterIssue.DuplicateSymbol>().map { it.symbol }.toSet()
                val seen = mutableSetOf<String>()
                val units = current.units.filterIndexed { index, unit ->
                    index !in emptyIndexes && unit.symbol !in broken && (unit.symbol !in duplicates || seen.add(unit.symbol))
                }.map { unit ->
                    // A prefixed variant may be what collides; drop the prefixes of the affected units.
                    if (unit.prefixes.any { (it.symbol + unit.symbol) in duplicates }) unit.copy(prefixes = emptyList()) else unit
                }
                if (units == current.units || units.isEmpty()) return null
                current = current.copy(units = units)
            }
        }
        return null
    }

    private fun symbolOf(issue: ConverterIssue): String? = when (issue) {
        is ConverterIssue.FactorAndFormula -> issue.symbol
        is ConverterIssue.InvalidFactor -> issue.symbol
        is ConverterIssue.InvalidFormula -> issue.symbol
        is ConverterIssue.InvalidPrefixFactor -> issue.symbol
        is ConverterIssue.InvalidPrefixPower -> issue.symbol
        is ConverterIssue.UnknownPrefix -> issue.symbol
        is ConverterIssue.DuplicateSymbol, is ConverterIssue.EmptySymbol, ConverterIssue.NoUnits -> null
    }

    private const val MAX_REPAIRS = 5
}
