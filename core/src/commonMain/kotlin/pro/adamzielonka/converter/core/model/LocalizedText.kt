package pro.adamzielonka.converter.core.model

import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.descriptors.buildClassSerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonPrimitive

/**
 * A text in one or more languages, keyed by language code (`en`, `pl`).
 * In a file it is either an object (`{"en": "Length", "pl": "Długość"}`) or, for a single
 * language, just a string (`"Length"`, stored under the empty key).
 */
@Serializable(with = LocalizedTextSerializer::class)
data class LocalizedText(val values: Map<String, String> = emptyMap()) {

    val isEmpty: Boolean get() = values.values.all { it.isEmpty() }
    val languages: Set<String> get() = values.keys - UNSPECIFIED

    /** The text in [language], falling back to English, the language-neutral text and then anything available. */
    fun get(language: String): String =
        values[language] ?: values[FALLBACK] ?: values[UNSPECIFIED] ?: values.values.firstOrNull().orEmpty()

    /**
     * The text for [language] as a label, with its first letter in upper case. The letter is raised
     * by the rules of the language the text is in: the Turkish `inç` becomes `İnç`.
     */
    fun label(language: String): String {
        val text = get(language)
        return when {
            language == TURKISH && language in values && text.startsWith('i') -> "İ" + text.substring(1)
            else -> text.replaceFirstChar { it.uppercase() }
        }
    }

    /** The text exactly in [language], or null when it would be a fallback. */
    fun exact(language: String): String? = values[language]

    fun with(language: String, text: String): LocalizedText {
        val updated = if (text.isEmpty()) values - language else values + (language to text)
        return LocalizedText(updated)
    }

    /** Moves the language-neutral text to [language], unless that language already has one. */
    fun withLanguage(language: String): LocalizedText {
        val neutral = values[UNSPECIFIED] ?: return this
        val rest = values - UNSPECIFIED
        return LocalizedText(if (language in rest) rest else linkedMapOf(language to neutral) + rest)
    }

    fun map(transform: (language: String, text: String) -> String): LocalizedText =
        LocalizedText(values.mapValues { (language, text) -> transform(language, text) })

    companion object {
        const val FALLBACK = "en"
        const val UNSPECIFIED = ""
        private const val TURKISH = "tr"
        val EMPTY = LocalizedText()

        fun of(vararg pairs: Pair<String, String>) = LocalizedText(linkedMapOf(*pairs))
    }
}

internal object LocalizedTextSerializer : KSerializer<LocalizedText> {
    override val descriptor: SerialDescriptor = buildClassSerialDescriptor("LocalizedText")

    override fun deserialize(decoder: Decoder): LocalizedText {
        val element = (decoder as JsonDecoder).decodeJsonElement()
        return when (element) {
            is JsonObject -> LocalizedText(
                element.entries
                    .filter { it.value is JsonPrimitive }
                    .associateTo(linkedMapOf()) { it.key to it.value.jsonPrimitive.content },
            )
            is JsonPrimitive -> LocalizedText(linkedMapOf(LocalizedText.UNSPECIFIED to element.content))
            else -> LocalizedText.EMPTY
        }
    }

    override fun serialize(encoder: Encoder, value: LocalizedText) {
        val json = encoder as JsonEncoder
        val only = value.values.entries.singleOrNull()
        if (only != null && only.key == LocalizedText.UNSPECIFIED) {
            json.encodeJsonElement(JsonPrimitive(only.value))
        } else {
            json.encodeJsonElement(JsonObject(value.values.mapValues { JsonPrimitive(it.value) }))
        }
    }
}
