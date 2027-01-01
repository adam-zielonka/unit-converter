package pro.adamzielonka.converter.core.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/** The notations a converter can be written in. Both describe the same properties. */
@Serializable
enum class TextFormat(val label: String) {
    Json("JSON"),
    Yaml("YAML"),
}

/** Reads and writes a converter as text in either [TextFormat]. */
object ConverterText {

    fun encode(definition: ConverterDefinition, format: TextFormat): String = when (format) {
        TextFormat.Json -> ConverterJson.encode(definition)
        TextFormat.Yaml -> Yaml.print(ConverterJson.json.encodeToJsonElement(ConverterDefinition.serializer(), definition))
    }

    /**
     * Reads a converter file, whichever notation it is written in, and checks that it can actually be used.
     *
     * @throws ConverterFileException with the reason the file was rejected.
     */
    fun decode(text: String): ConverterDefinition = ConverterJson.checked(decodeUnchecked(text, detect(text)))

    /** Like [decode] for a known [format], but without validating units and formulas. */
    fun decodeUnchecked(text: String, format: TextFormat): ConverterDefinition = ConverterJson.decodeRoot(parse(text, format))

    /**
     * Rewrites [text] from one notation to the other. Properties the app does not know are kept;
     * comments are not, because the two notations place them differently.
     *
     * @throws ConverterFileException when [text] cannot be read.
     */
    fun convert(text: String, from: TextFormat, to: TextFormat): String {
        if (from == to) return text
        val root = parse(text, from)
        return when (to) {
            TextFormat.Json -> ConverterJson.json.encodeToString(JsonElement.serializer(), root)
            TextFormat.Yaml -> Yaml.print(root)
        }
    }

    /** JSON starts with a brace, possibly after comments; everything else is read as YAML. */
    fun detect(text: String): TextFormat {
        val start = text.removePrefix("\uFEFF").trimStart()
        return if (start.startsWith("{") || start.startsWith("//") || start.startsWith("/*")) TextFormat.Json else TextFormat.Yaml
    }

    private fun parse(text: String, format: TextFormat): JsonElement {
        ConverterJson.checkLength(text)
        return when (format) {
            TextFormat.Json -> ConverterJson.parseRoot(text)
            TextFormat.Yaml -> try {
                Yaml.parse(text.removePrefix("\uFEFF"))
            } catch (exception: YamlException) {
                throw ConverterFileException(ConverterFileError.NotAConverter(exception.message.orEmpty()))
            }
        }
    }
}
