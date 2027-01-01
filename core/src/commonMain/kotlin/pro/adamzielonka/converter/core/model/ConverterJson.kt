package pro.adamzielonka.converter.core.model

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import pro.adamzielonka.converter.core.legacy.LegacyConverter

/** Why a file could not be read as a converter. */
sealed interface ConverterFileError {
    /** The text is neither JSON nor YAML, or its structure is not a converter. [detail] is in English. */
    data class NotAConverter(val detail: String) : ConverterFileError

    /** The file was written by a newer version of the app. */
    data class UnsupportedFormat(val format: Int) : ConverterFileError

    data class Invalid(val issues: List<ConverterIssue>) : ConverterFileError
}

class ConverterFileException(val error: ConverterFileError) : IllegalArgumentException(error.toString())

object ConverterJson {

    /** Hand-written files may contain comments and trailing commas. */
    @OptIn(ExperimentalSerializationApi::class)
    val json: Json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        prettyPrintIndent = "  "
        encodeDefaults = false
        explicitNulls = false
        allowComments = true
        allowTrailingComma = true
    }

    fun encode(definition: ConverterDefinition): String =
        json.encodeToString(ConverterDefinition.serializer(), definition)

    /**
     * Reads a JSON converter file in the current format or in the format of Unit Converter 1.x,
     * and checks that it can actually be used. [ConverterText.decode] also reads YAML.
     *
     * @throws ConverterFileException with the reason the file was rejected.
     */
    fun decode(text: String): ConverterDefinition = checked(decodeUnchecked(text))

    /** Like [decode], but without validating units and formulas. */
    fun decodeUnchecked(text: String): ConverterDefinition {
        checkLength(text)
        return decodeRoot(parseRoot(text))
    }

    internal fun checked(definition: ConverterDefinition): ConverterDefinition {
        try {
            Converter.of(definition)
        } catch (exception: ConverterFormatException) {
            throw ConverterFileException(ConverterFileError.Invalid(exception.issues))
        }
        return definition
    }

    internal fun checkLength(text: String) {
        if (text.length > MAX_FILE_LENGTH) throw notAConverter("File is too large")
    }

    internal fun parseRoot(text: String): JsonElement = try {
        json.parseToJsonElement(text.removePrefix("\uFEFF"))
    } catch (exception: SerializationException) {
        throw notAConverter(exception.message.orEmpty().lineSequence().first())
    }

    /** Turns what a file holds, read from JSON or from YAML, into a definition. */
    internal fun decodeRoot(root: JsonElement): ConverterDefinition {
        if (root !is JsonObject) throw notAConverter("Expected an object with the properties of a converter")
        if (LegacyConverter.isLegacy(root)) return LegacyConverter.toDefinition(LegacyConverter.parse(root))

        val definition = try {
            json.decodeFromJsonElement(ConverterDefinition.serializer(), root)
        } catch (exception: SerializationException) {
            throw notAConverter(exception.message.orEmpty().lineSequence().first())
        } catch (exception: IllegalArgumentException) {
            throw notAConverter(exception.message.orEmpty().lineSequence().first())
        }
        if (definition.format > ConverterDefinition.FORMAT) {
            throw ConverterFileException(ConverterFileError.UnsupportedFormat(definition.format))
        }
        return definition.copy(format = ConverterDefinition.FORMAT)
    }

    private fun notAConverter(detail: String) = ConverterFileException(ConverterFileError.NotAConverter(detail))

    private const val MAX_FILE_LENGTH = 1_000_000
}
