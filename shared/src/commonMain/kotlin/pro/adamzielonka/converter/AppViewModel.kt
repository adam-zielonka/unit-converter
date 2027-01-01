package pro.adamzielonka.converter

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import pro.adamzielonka.converter.core.format.FormattedNumber
import pro.adamzielonka.converter.core.format.NumberFormat
import pro.adamzielonka.converter.core.input.NumberInput
import pro.adamzielonka.converter.core.legacy.LegacyMigration
import pro.adamzielonka.converter.core.legacy.LegacyPreferences
import pro.adamzielonka.converter.core.library.Library
import pro.adamzielonka.converter.core.library.LibraryEntry
import pro.adamzielonka.converter.core.library.LibraryState
import pro.adamzielonka.converter.core.library.SessionState
import pro.adamzielonka.converter.core.library.Settings
import pro.adamzielonka.converter.core.library.UnitPair
import pro.adamzielonka.converter.core.model.Converter
import pro.adamzielonka.converter.core.model.ConverterDefinition
import pro.adamzielonka.converter.core.model.ConverterFormatException
import pro.adamzielonka.converter.core.model.ConverterIssue
import pro.adamzielonka.converter.core.model.ConverterJson
import pro.adamzielonka.converter.core.model.ConverterText
import pro.adamzielonka.converter.core.model.ConverterUnit
import pro.adamzielonka.converter.core.model.LocalizedText
import pro.adamzielonka.converter.i18n.Strings
import pro.adamzielonka.converter.platform.KeyValueStore
import pro.adamzielonka.converter.platform.systemDecimalSeparator
import pro.adamzielonka.converter.platform.systemLanguage

sealed interface Screen {
    data object Converter : Screen
    data object Settings : Screen
    data object Library : Screen
    data object Editor : Screen
}

/** Data left behind by Unit Converter 1.x, read once on the first launch after the update. */
class LegacyData(val measureFiles: List<String>, val preferences: LegacyPreferences)

/** A converter being created or edited; nothing reaches the library until it is saved. */
data class EditorState(
    /** Id of the converter being edited, or null for a new one. */
    val id: String?,
    val original: ConverterDefinition,
    val draft: ConverterDefinition,
    /** Language whose names the form shows and edits. */
    val language: String,
) {
    private val validation: Result<Converter> = try {
        Result.success(Converter.of(draft))
    } catch (exception: ConverterFormatException) {
        Result.failure(exception)
    }

    val isDirty: Boolean get() = draft != original
    val converter: Converter? get() = validation.getOrNull()
    val issues: List<ConverterIssue> get() = (validation.exceptionOrNull() as? ConverterFormatException)?.issues.orEmpty()
    val canSave: Boolean get() = converter != null && !draft.name.isEmpty
}

/** The two units on screen and what each of them shows. */
class Conversion(
    val entry: LibraryEntry,
    val top: ConverterUnit,
    val bottom: ConverterUnit,
    /** Whether the keypad edits the upper value; the other one shows the result. */
    val topIsInput: Boolean,
    val inputText: String,
    /** Null when the conversion divides by zero for the typed value, which is shown as infinity. */
    val result: FormattedNumber?,
) {
    val input: ConverterUnit get() = if (topIsInput) top else bottom
    val output: ConverterUnit get() = if (topIsInput) bottom else top
}

class AppViewModel(
    private val store: KeyValueStore,
    legacy: () -> LegacyData? = { null },
) : ViewModel() {

    var settings: Settings by mutableStateOf(load(KEY_SETTINGS, Settings.serializer()) ?: Settings())
        private set
    var library: Library by mutableStateOf(Library(load(KEY_LIBRARY, LibraryState.serializer()) ?: LibraryState()))
        private set
    private var session: SessionState by mutableStateOf(load(KEY_SESSION, SessionState.serializer()) ?: SessionState())
    var input: NumberInput by mutableStateOf(NumberInput.parse(session.input) ?: NumberInput())
        private set
    private var topIsInput: Boolean by mutableStateOf(true)

    var editor: EditorState? by mutableStateOf(null)
        private set

    private val backStack = mutableStateListOf<Screen>(Screen.Converter)
    val screen: Screen get() = backStack.last()
    val canGoBack: Boolean get() = backStack.size > 1

    init {
        if (store[KEY_MIGRATED] == null) {
            legacy()?.let(::importLegacy)
            store[KEY_MIGRATED] = "1"
        }
    }

    // region Settings

    val language: String get() = settings.language ?: systemLanguage()
    val strings: Strings get() = Strings.forLanguage(language)
    val numberFormat: NumberFormat get() = settings.numberFormat(systemDecimalSeparator())

    fun update(settings: Settings) {
        this.settings = settings
        save(KEY_SETTINGS, Settings.serializer(), settings)
    }

    // endregion

    // region Navigation

    fun open(screen: Screen) {
        if (this.screen != screen) backStack += screen
    }

    fun back() {
        if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
        if (screen != Screen.Editor) editor = null
    }

    // endregion

    // region Converting

    val entry: LibraryEntry? get() = library[session.converterId.orEmpty()] ?: library.entries.firstOrNull()

    val conversion: Conversion?
        get() {
            val entry = entry ?: return null
            val converter = entry.converter
            val (top, bottom) = unitsOf(entry)
            val from = if (topIsInput) top else bottom
            val to = if (topIsInput) bottom else top
            val result = converter.convert(input.value, from, to)
            return Conversion(entry, top, bottom, topIsInput, numberFormat.formatInput(input.text), result?.let(numberFormat::format))
        }

    /** The typed value in every unit of the current converter. */
    val allResults: List<Pair<ConverterUnit, FormattedNumber?>>
        get() {
            val conversion = conversion ?: return emptyList()
            val converter = conversion.entry.converter
            return converter.units.map { unit ->
                unit to converter.convert(input.value, conversion.input, unit)?.let(numberFormat::format)
            }
        }

    fun select(converterId: String) {
        updateSession(session.copy(converterId = converterId))
        topIsInput = true
        replaceInput(NumberInput())
    }

    fun type(action: (NumberInput) -> NumberInput) = replaceInput(action(input))

    /** Makes the other value the one the keypad edits, continuing from the result shown there. */
    fun activate(top: Boolean) {
        if (top == topIsInput) return
        val shown = conversion?.result?.plain
        topIsInput = top
        replaceInput(shown?.let(NumberInput::parse) ?: NumberInput())
    }

    fun swapUnits() {
        val entry = entry ?: return
        val (top, bottom) = unitsOf(entry)
        setUnits(entry, bottom.symbol, top.symbol)
    }

    fun setUnit(top: Boolean, symbol: String) {
        val entry = entry ?: return
        val (currentTop, currentBottom) = unitsOf(entry)
        when {
            // Picking the unit of the other side swaps them, so the two sides never show the same unit by accident.
            top && symbol == currentBottom.symbol -> setUnits(entry, symbol, currentTop.symbol)
            !top && symbol == currentTop.symbol -> setUnits(entry, currentBottom.symbol, symbol)
            top -> setUnits(entry, symbol, currentBottom.symbol)
            else -> setUnits(entry, currentTop.symbol, symbol)
        }
    }

    /** Sets the unit of the result side, e.g. from the list of all units. */
    fun setOutputUnit(symbol: String) = setUnit(top = !topIsInput, symbol = symbol)

    private fun unitsOf(entry: LibraryEntry): Pair<ConverterUnit, ConverterUnit> {
        val converter = entry.converter
        val saved = session.units[entry.id]
        val top = saved?.let { converter.units.getOrNull(converter.indexOf(it.from)) } ?: converter.units[converter.defaultFrom]
        val bottom = saved?.let { converter.units.getOrNull(converter.indexOf(it.to)) } ?: converter.units[converter.defaultTo]
        return top to bottom
    }

    private fun setUnits(entry: LibraryEntry, top: String, bottom: String) =
        updateSession(session.copy(units = session.units + (entry.id to UnitPair(top, bottom))))

    private fun replaceInput(value: NumberInput) {
        input = value
        updateSession(session.copy(input = value.text))
    }

    private fun updateSession(value: SessionState) {
        session = value
        save(KEY_SESSION, SessionState.serializer(), value)
    }

    // endregion

    // region Library

    fun moveConverter(id: String, offset: Int) = updateLibrary(library.move(id, offset))

    fun removeConverter(id: String) = updateLibrary(library.remove(id))

    fun restoreConverter(id: String) = updateLibrary(library.restore(id))

    fun restoreDefaults() = updateLibrary(library.reset())

    fun duplicateConverter(id: String): String? {
        val entry = library[id] ?: return null
        val definition = entry.converter.definition
        val name = definition.name.map { _, text -> strings.copyOf(text) }
        return addConverter(definition.copy(name = name))
    }

    /** Reads a converter file, JSON or YAML, and adds it to the list; returns the name it was added under. */
    fun importConverter(text: String): String {
        val definition = ConverterText.decode(text)
        addConverter(definition)
        return definition.name.get(language).ifEmpty { strings.unnamed }
    }

    fun exportConverter(id: String): Pair<String, String>? {
        val entry = library[id] ?: return null
        val name = entry.converter.name.get(LocalizedText.FALLBACK).lowercase()
            .map { if (it.isLetterOrDigit()) it else '-' }.joinToString("").trim('-').ifEmpty { "converter" }
        return "$name.json" to ConverterJson.encode(entry.converter.definition)
    }

    private fun addConverter(definition: ConverterDefinition): String {
        val (updated, id) = library.save(null, definition)
        updateLibrary(updated)
        return id
    }

    private fun updateLibrary(value: Library) {
        library = value
        save(KEY_LIBRARY, LibraryState.serializer(), value.state)
    }

    private fun importLegacy(data: LegacyData) {
        val imported = LegacyMigration.migrate(data.measureFiles, data.preferences, settings)
        update(imported.settings)
        imported.converters.forEach(::addConverter)
    }

    // endregion

    // region Editing a converter

    fun editConverter(id: String?) {
        val existing = id?.let { library[it] }
        val definition = (existing?.converter?.definition ?: ConverterDefinition()).withLanguage(language)
        editor = EditorState(existing?.id, definition, definition, editorLanguage(definition))
        open(Screen.Editor)
    }

    fun updateDraft(transform: (ConverterDefinition) -> ConverterDefinition) {
        editor = editor?.let { it.copy(draft = transform(it.draft)) }
    }

    fun setEditorLanguage(language: String) {
        editor = editor?.copy(language = language)
    }

    /** Saves the draft and shows the converter; returns false when the draft is not valid yet. */
    fun saveDraft(): Boolean {
        val state = editor ?: return false
        if (!state.canSave) return false
        val (updated, id) = library.save(state.id, state.draft)
        updateLibrary(updated)
        editor = null
        backStack.remove(Screen.Editor)
        select(id)
        return true
    }

    private fun editorLanguage(definition: ConverterDefinition): String = when {
        definition.name.exact(language) != null || definition.name.languages.isEmpty() -> language
        else -> definition.name.languages.first()
    }

    // endregion

    private fun <T> load(key: String, serializer: KSerializer<T>): T? = try {
        store[key]?.let { json.decodeFromString(serializer, it) }
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }

    private fun <T> save(key: String, serializer: KSerializer<T>, value: T) {
        store[key] = json.encodeToString(serializer, value)
    }

    private companion object {
        const val KEY_SETTINGS = "settings"
        const val KEY_LIBRARY = "library"
        const val KEY_SESSION = "session"
        const val KEY_MIGRATED = "migrated-from-v1"
        val json = Json { ignoreUnknownKeys = true }
    }
}
