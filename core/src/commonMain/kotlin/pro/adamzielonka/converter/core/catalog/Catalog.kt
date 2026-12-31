package pro.adamzielonka.converter.core.catalog

import pro.adamzielonka.converter.core.model.Converter
import pro.adamzielonka.converter.core.model.ConverterJson

/**
 * The converters that ship with the app, read from the `converters/` directory of the repository
 * and named in every language of `converters/translations/`.
 */
object Catalog {
    /** Display order of the built-in converters; a file not listed here is appended alphabetically. */
    private val ORDER = listOf(
        "length", "area", "volume", "mass", "temperature", "speed", "time", "data",
        "data-rate", "power", "energy", "pressure", "force", "angle", "frequency", "fuel",
    )

    val converters: Map<String, Converter> by lazy {
        val ids = ORDER.filter { it in BuiltInConverterFiles.files } + (BuiltInConverterFiles.files.keys - ORDER.toSet()).sorted()
        ids.associateWithTo(linkedMapOf()) { id ->
            Converter.of(CatalogTranslations.translate(id, ConverterJson.decodeUnchecked(BuiltInConverterFiles.files.getValue(id))))
        }
    }
}
