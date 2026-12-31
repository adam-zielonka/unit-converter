package pro.adamzielonka.converter.core.library

import kotlinx.serialization.Serializable
import pro.adamzielonka.converter.core.catalog.Catalog
import pro.adamzielonka.converter.core.model.Converter
import pro.adamzielonka.converter.core.model.ConverterDefinition

/** Everything the user changed about the list of converters; what is not mentioned stays as shipped. */
@Serializable
data class LibraryState(
    /** Converter ids in display order. Ids missing here (e.g. added by an app update) go last. */
    val order: List<String> = emptyList(),
    /** Built-in converters the user removed from the list. */
    val hidden: Set<String> = emptySet(),
    /** The user's converters by id. An entry with the id of a built-in converter replaces it. */
    val custom: Map<String, ConverterDefinition> = emptyMap(),
)

enum class EntryKind {
    /** Shipped with the app and untouched. */
    BuiltIn,

    /** Shipped with the app, then edited by the user. */
    Modified,

    /** Created or imported by the user. */
    Custom,
}

class LibraryEntry(val id: String, val converter: Converter, val kind: EntryKind)

/** The list of converters as the user sees it, plus the operations that change it. */
class Library(
    val state: LibraryState,
    private val builtIn: Map<String, Converter> = Catalog.converters,
) {
    /** Visible converters in display order. A custom converter that no longer validates is skipped. */
    val entries: List<LibraryEntry> = run {
        val all = linkedMapOf<String, LibraryEntry>()
        for ((id, converter) in builtIn) {
            if (id !in state.hidden && id !in state.custom) all[id] = LibraryEntry(id, converter, EntryKind.BuiltIn)
        }
        for ((id, definition) in state.custom) {
            val converter = Converter.ofOrNull(definition) ?: continue
            all[id] = LibraryEntry(id, converter, if (id in builtIn) EntryKind.Modified else EntryKind.Custom)
        }
        val ordered = state.order.mapNotNull { all[it] }
        ordered + all.values.filterNot { it in ordered }
    }

    /** Built-in converters the user removed, which can be brought back. */
    val hiddenEntries: List<LibraryEntry> =
        builtIn.filterKeys { it in state.hidden }.map { (id, converter) -> LibraryEntry(id, converter, EntryKind.BuiltIn) }

    operator fun get(id: String): LibraryEntry? = entries.firstOrNull { it.id == id }

    /** Stores [definition] under [id], or under a new id derived from its name when [id] is null. */
    fun save(id: String?, definition: ConverterDefinition): Pair<Library, String> {
        val target = id ?: newId(definition)
        val order = if (target in visibleOrder()) visibleOrder() else visibleOrder() + target
        return copy(state.copy(custom = state.custom + (target to definition), order = order, hidden = state.hidden - target)) to target
    }

    /**
     * Removes a converter from the list: a custom one is deleted, a modified built-in one
     * returns to its original definition and an untouched built-in one is hidden.
     */
    fun remove(id: String): Library = when {
        id in state.custom -> copy(state.copy(custom = state.custom - id, order = if (id in builtIn) state.order else state.order - id))
        id in builtIn -> copy(state.copy(hidden = state.hidden + id, order = visibleOrder() - id))
        else -> this
    }

    fun restore(id: String): Library =
        if (id in state.hidden) copy(state.copy(hidden = state.hidden - id, order = visibleOrder() + id)) else this

    /** Moves a converter by [offset] positions, clamped to the list. */
    fun move(id: String, offset: Int): Library {
        val order = visibleOrder().toMutableList()
        val from = order.indexOf(id)
        if (from < 0) return this
        val to = (from + offset).coerceIn(0, order.lastIndex)
        if (to == from) return this
        order.add(to, order.removeAt(from))
        return copy(state.copy(order = order))
    }

    /** Forgets every change: custom converters, edits, hidden entries and the order. */
    fun reset(): Library = copy(LibraryState())

    private fun visibleOrder(): List<String> = entries.map { it.id }

    private fun copy(state: LibraryState) = Library(state, builtIn)

    private fun newId(definition: ConverterDefinition): String {
        val slug = definition.name.get("en").lowercase()
            .map { if (it.isLetterOrDigit()) it else '-' }.joinToString("")
            .split('-').filter { it.isNotEmpty() }.joinToString("-")
            .take(MAX_SLUG_LENGTH).ifEmpty { "converter" }
        val taken = builtIn.keys + state.custom.keys
        return generateSequence(1) { it + 1 }
            .map { if (it == 1) "$CUSTOM_PREFIX$slug" else "$CUSTOM_PREFIX$slug-$it" }
            .first { it !in taken }
    }

    private companion object {
        const val CUSTOM_PREFIX = "custom-"
        const val MAX_SLUG_LENGTH = 40
    }
}
