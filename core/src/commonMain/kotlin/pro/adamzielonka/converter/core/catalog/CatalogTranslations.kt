package pro.adamzielonka.converter.core.catalog

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive
import pro.adamzielonka.converter.core.model.ConverterDefinition
import pro.adamzielonka.converter.core.model.LocalizedText
import pro.adamzielonka.converter.core.model.Prefixes

/**
 * The names of the built-in converters, of their units and of the standard prefixes in one language,
 * as written in `converters/translations/<language>.json`. English and Polish are in the converter
 * files themselves; every other language of the app has one of these files.
 */
@Serializable
internal data class CatalogTranslation(
    val language: String,
    /** Prefix symbol to prefix name, e.g. `"k": "kilo"`. */
    val prefixes: Map<String, String> = emptyMap(),
    /** Keyed by the name of the converter file without `.json`. */
    val converters: Map<String, ConverterTranslation> = emptyMap(),
)

@Serializable
internal data class ConverterTranslation(
    val name: String = "",
    /** Keyed by unit symbol. */
    val units: Map<String, UnitTranslation> = emptyMap(),
)

/**
 * In a file either just the name (`"mile"`), or an object when a prefix needs another name on this
 * unit: `{"name": "metro", "prefixes": {"k": "kiló"}}` makes the Spanish kilometer `kilómetro`.
 */
@Serializable(with = UnitTranslationSerializer::class)
internal data class UnitTranslation(
    val name: String,
    val prefixes: Map<String, String> = emptyMap(),
)

internal object UnitTranslationSerializer : KSerializer<UnitTranslation> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("UnitTranslation")

    override fun deserialize(decoder: Decoder): UnitTranslation =
        when (val element = (decoder as JsonDecoder).decodeJsonElement()) {
            is JsonObject -> UnitTranslation(
                name = (element["name"] as? JsonPrimitive)?.content.orEmpty(),
                prefixes = (element["prefixes"] as? JsonObject).orEmpty()
                    .filterValues { it is JsonPrimitive }
                    .mapValues { it.value.jsonPrimitive.content },
            )
            else -> UnitTranslation(element.jsonPrimitive.content)
        }

    override fun serialize(encoder: Encoder, value: UnitTranslation) =
        throw UnsupportedOperationException("Translation files are only read")
}

object CatalogTranslations {
    private val json = Json { ignoreUnknownKeys = true }

    internal val all: List<CatalogTranslation> by lazy {
        BuiltInTranslationFiles.files.values
            .map { json.decodeFromString(CatalogTranslation.serializer(), it) }
            .sortedBy { it.language }
    }

    /** Codes of the languages that have a translation file. */
    val languages: List<String> get() = all.map { it.language }

    /** The name of the standard prefix [symbol] in every translated language. */
    fun prefixNames(symbol: String): Map<String, String> = buildMap {
        for (translation in all) translation.prefixes[symbol]?.let { put(translation.language, it) }
    }

    /** Adds the translated names to the built-in converter read from the file `<id>.json`. */
    fun translate(id: String, definition: ConverterDefinition): ConverterDefinition =
        all.fold(definition) { translated, translation ->
            val names = translation.converters[id] ?: return@fold translated
            translated.copy(
                name = translated.name.with(translation.language, names.name),
                units = translated.units.map { unit ->
                    val unitNames = names.units[unit.symbol] ?: return@map unit
                    unit.copy(
                        name = unit.name.with(translation.language, unitNames.name),
                        prefixes = unit.prefixes.map { prefix ->
                            val renamed = unitNames.prefixes[Prefixes.normalize(prefix.symbol)] ?: return@map prefix
                            prefix.copy(name = (prefix.name ?: LocalizedText.EMPTY).with(translation.language, renamed))
                        },
                    )
                },
            )
        }
}
