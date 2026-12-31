package pro.adamzielonka.converter.core

import kotlinx.serialization.json.Json
import pro.adamzielonka.converter.core.catalog.Catalog
import pro.adamzielonka.converter.core.library.EntryKind
import pro.adamzielonka.converter.core.library.Library
import pro.adamzielonka.converter.core.library.LibraryState
import pro.adamzielonka.converter.core.library.Settings
import pro.adamzielonka.converter.core.model.ConverterDefinition
import pro.adamzielonka.converter.core.model.LocalizedText
import pro.adamzielonka.converter.core.model.UnitDefinition
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class LibraryTest {

    private val builtInIds = Catalog.converters.keys.toList()

    private fun definition(name: String, vararg symbols: String = arrayOf("a", "b")) = ConverterDefinition(
        name = LocalizedText.of("en" to name),
        units = symbols.mapIndexed { index, symbol -> UnitDefinition(symbol, factor = if (index == 0) null else "${index + 1}") },
    )

    private fun Library.ids() = entries.map { it.id }

    @Test
    fun startsWithTheBuiltInConvertersInCatalogOrder() {
        val library = Library(LibraryState())
        assertEquals(builtInIds, library.ids())
        assertTrue(library.entries.all { it.kind == EntryKind.BuiltIn })
        assertEquals(emptyList(), library.hiddenEntries.map { it.id })
    }

    @Test
    fun aNewConverterGetsAnIdFromItsNameAndGoesLast() {
        val (library, id) = Library(LibraryState()).save(null, definition("My  Böx: size!"))
        assertEquals("custom-my-böx-size", id)
        assertEquals(builtInIds + id, library.ids())
        assertEquals(EntryKind.Custom, library[id]?.kind)
    }

    @Test
    fun idsStayUnique() {
        val (first, firstId) = Library(LibraryState()).save(null, definition("Same"))
        val (second, secondId) = first.save(null, definition("Same"))
        val (_, thirdId) = second.save(null, definition("Same"))
        assertEquals(listOf("custom-same", "custom-same-2", "custom-same-3"), listOf(firstId, secondId, thirdId))
        assertEquals("custom-converter", Library(LibraryState()).save(null, definition("")).second)
    }

    @Test
    fun savingUnderAnExistingIdReplacesInPlace() {
        val (created, id) = Library(LibraryState()).save(null, definition("One"))
        val moved = created.move(id, -100)
        val (updated, sameId) = moved.save(id, definition("Two"))
        assertEquals(id, sameId)
        assertEquals(id, updated.ids().first())
        assertEquals("Two", updated[id]?.converter?.name?.get("en"))
    }

    @Test
    fun editingABuiltInConverterMarksItModifiedAndKeepsItsPlace() {
        val (library, id) = Library(LibraryState()).save("mass", definition("Mass, my way"))
        assertEquals("mass", id)
        assertEquals(builtInIds, library.ids())
        assertEquals(EntryKind.Modified, library["mass"]?.kind)
        assertEquals("Mass, my way", library["mass"]?.converter?.name?.get("en"))
    }

    @Test
    fun removingAModifiedBuiltInConverterRestoresTheOriginal() {
        val library = Library(LibraryState()).save("mass", definition("Mass, my way")).first.remove("mass")
        assertEquals(EntryKind.BuiltIn, library["mass"]?.kind)
        assertEquals("Mass", library["mass"]?.converter?.name?.get("en"))
        assertEquals(builtInIds, library.ids())
    }

    @Test
    fun removingABuiltInConverterHidesItAndRestoreBringsItBack() {
        val hidden = Library(LibraryState()).remove("fuel")
        assertNull(hidden["fuel"])
        assertEquals(listOf("fuel"), hidden.hiddenEntries.map { it.id })
        val restored = hidden.restore("fuel")
        assertEquals("fuel", restored.ids().last())
        assertEquals(emptyList(), restored.hiddenEntries.map { it.id })
    }

    @Test
    fun removingACustomConverterDeletesIt() {
        val (library, id) = Library(LibraryState()).save(null, definition("Mine"))
        val removed = library.remove(id)
        assertEquals(builtInIds, removed.ids())
        assertEquals(emptyMap(), removed.state.custom)
        assertEquals(removed.ids(), removed.remove("no-such-id").ids())
    }

    @Test
    fun movingReordersAndClampsToTheList() {
        val library = Library(LibraryState())
        assertEquals(listOf("area", "length"), library.move("length", 1).ids().take(2))
        assertEquals("length", library.move("length", 1000).ids().last())
        assertEquals("fuel", library.move("fuel", -1000).ids().first())
        assertEquals(builtInIds, library.move("length", -1).ids())
        assertEquals(builtInIds, library.move("no-such-id", 1).ids())
    }

    @Test
    fun convertersAddedByAnAppUpdateAppearAfterTheSavedOrder() {
        val library = Library(LibraryState(order = listOf("mass", "length", "gone")))
        assertEquals(listOf("mass", "length"), library.ids().take(2))
        assertEquals(builtInIds.toSet(), library.ids().toSet())
    }

    @Test
    fun aCustomConverterThatNoLongerValidatesIsSkippedNotFatal() {
        val state = LibraryState(custom = mapOf("custom-broken" to ConverterDefinition(), "custom-ok" to definition("Ok")))
        assertEquals(builtInIds + "custom-ok", Library(state).ids())
    }

    @Test
    fun resetForgetsEverything() {
        val (library, _) = Library(LibraryState()).remove("fuel").move("mass", -5).save(null, definition("Mine"))
        assertEquals(LibraryState(), library.reset().state)
    }

    @Test
    fun stateSurvivesSerialization() {
        val (library, _) = Library(LibraryState()).remove("fuel").save(null, definition("Mine"))
        val json = Json.encodeToString(LibraryState.serializer(), library.state)
        assertEquals(library.state, Json.decodeFromString(LibraryState.serializer(), json))
    }

    @Test
    fun settingsBuildTheNumberFormat() {
        val format = Settings(significantDigits = 6, groupDigits = false).numberFormat(systemSeparator = ',')
        assertEquals("3,14159", format.format(rational("3.14159265")).text)
        val dot = Settings(decimalSeparator = pro.adamzielonka.converter.core.library.DecimalSeparator.Dot).numberFormat(',')
        assertEquals("0.5", dot.format(rational("0.5")).text)
    }
}
