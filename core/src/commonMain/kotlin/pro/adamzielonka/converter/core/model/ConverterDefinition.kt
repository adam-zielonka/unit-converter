package pro.adamzielonka.converter.core.model

import kotlinx.serialization.EncodeDefault
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonPrimitive

/**
 * A converter as it is written in a file: a named list of units and how each relates to the base unit.
 * See `docs/converter-format.md` for the format reference.
 */
@OptIn(ExperimentalSerializationApi::class)
@Serializable
data class ConverterDefinition(
    @EncodeDefault val format: Int = FORMAT,
    val name: LocalizedText = LocalizedText.EMPTY,
    /** One of [ConverterIcons.ALL]; unknown names fall back to a generic icon. */
    val icon: String? = null,
    @Serializable(with = StringListSerializer::class)
    val author: List<String> = emptyList(),
    /** Symbol of the base unit. Defaults to the first unit without `factor` and `formula`. */
    val base: String? = null,
    /** Symbols of the two units shown when the converter is opened for the first time. */
    val defaults: List<String> = emptyList(),
    /** Symbols in display order. Units left out keep their natural order after the listed ones. */
    val order: List<String> = emptyList(),
    val units: List<UnitDefinition> = emptyList(),
) {
    /** The declared base unit, or else the first unit that has neither a factor nor a formula. */
    val baseSymbol: String?
        get() = base?.takeIf { it.isNotEmpty() }
            ?: units.firstOrNull { it.factor == null && it.formula == null && it.symbol.isNotEmpty() }?.symbol

    /** Every language that at least one name is written in. */
    val languages: Set<String>
        get() = buildSet {
            addAll(name.languages)
            for (unit in units) {
                addAll(unit.name.languages)
                for (prefix in unit.prefixes) prefix.name?.let { addAll(it.languages) }
            }
        }

    /** Files with a single language may leave it unnamed (`"name": "Length"`); this assigns it to [language]. */
    fun withLanguage(language: String): ConverterDefinition = copy(
        name = name.withLanguage(language),
        units = units.map { unit ->
            unit.copy(
                name = unit.name.withLanguage(language),
                prefixes = unit.prefixes.map { prefix -> prefix.copy(name = prefix.name?.withLanguage(language)) },
            )
        },
    )

    companion object {
        const val FORMAT = 2
    }
}

@Serializable
data class UnitDefinition(
    val symbol: String = "",
    /** May contain `{prefix}` to mark where a prefix name goes, e.g. `square {prefix}meter`. */
    val name: LocalizedText = LocalizedText.EMPTY,
    /** How many base units one of this unit is. A number or an expression such as `1852/3600`. */
    @Serializable(with = NumberOrStringSerializer::class)
    val factor: String? = null,
    /** For units that need more than a factor, e.g. `°C = (°F - 32) * 5/9`. */
    val formula: String? = null,
    /** Variants of this unit, e.g. `["k", "c", "m"]` for km, cm and mm. */
    val prefixes: List<PrefixDefinition> = emptyList(),
    /** 2 for square and 3 for cubic units, so that `k` on `m²` means 1000². Applies to standard prefixes. */
    val prefixPower: Int = 1,
)

/**
 * A reference to a standard prefix (written in a file as just its symbol, `"k"`),
 * a standard prefix with another name for this unit (`{"symbol": "k", "name": {"es": "kiló"}}`,
 * so that the Spanish kilometer is `kilómetro`), or a custom prefix with its own name and factor.
 */
@Serializable(with = PrefixDefinitionSerializer::class)
data class PrefixDefinition(
    val symbol: String,
    val name: LocalizedText? = null,
    val factor: String? = null,
) {
    /** Written as a bare symbol: both the name and the factor come from the standard prefix. */
    val isStandardReference: Boolean get() = name == null && factor == null

    /** Takes its factor from the standard prefix of this symbol, which it may rename. */
    val isStandard: Boolean get() = factor == null && (name == null || Prefixes.find(symbol) != null)
}

/** Accepts both `"0.3048"` and `0.3048`; the digits are kept as written so nothing is lost to a double. */
internal object NumberOrStringSerializer : KSerializer<String?> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("NumberOrString")

    override fun deserialize(decoder: Decoder): String? =
        ((decoder as JsonDecoder).decodeJsonElement() as? JsonPrimitive)?.content

    override fun serialize(encoder: Encoder, value: String?) {
        if (value == null) encoder.encodeNull() else encoder.encodeString(value)
    }
}

/** Accepts both `"Ada"` and `["Ada", "Grace"]`. */
internal object StringListSerializer : KSerializer<List<String>> {
    private val delegate = ListSerializer(String.serializer())
    override val descriptor: SerialDescriptor = delegate.descriptor

    override fun deserialize(decoder: Decoder): List<String> =
        when (val element = (decoder as JsonDecoder).decodeJsonElement()) {
            is JsonArray -> element.filterIsInstance<JsonPrimitive>().map { it.content }
            is JsonPrimitive -> listOf(element.content)
            else -> emptyList()
        }

    override fun serialize(encoder: Encoder, value: List<String>) = delegate.serialize(encoder, value)
}

internal object PrefixDefinitionSerializer : KSerializer<PrefixDefinition> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("PrefixDefinition")

    override fun deserialize(decoder: Decoder): PrefixDefinition {
        val json = decoder as JsonDecoder
        return when (val element = json.decodeJsonElement()) {
            is JsonObject -> PrefixDefinition(
                symbol = (element["symbol"] as? JsonPrimitive)?.content.orEmpty(),
                name = element["name"]?.let { json.json.decodeFromJsonElement(LocalizedTextSerializer, it) },
                factor = (element["factor"] as? JsonPrimitive)?.content,
            )
            else -> PrefixDefinition(element.jsonPrimitive.content)
        }
    }

    override fun serialize(encoder: Encoder, value: PrefixDefinition) {
        val json = encoder as JsonEncoder
        if (value.isStandardReference) {
            json.encodeJsonElement(JsonPrimitive(value.symbol))
        } else {
            json.encodeJsonElement(
                buildJsonObject {
                    put("symbol", JsonPrimitive(value.symbol))
                    value.name?.let { put("name", json.json.encodeToJsonElement(LocalizedTextSerializer, it)) }
                    value.factor?.let { put("factor", JsonPrimitive(it)) }
                },
            )
        }
    }
}
