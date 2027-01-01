@file:OptIn(ExperimentalTestApi::class)

package pro.adamzielonka.converter

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertContentDescriptionEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runDesktopComposeUiTest
import pro.adamzielonka.converter.core.model.TextFormat
import pro.adamzielonka.converter.i18n.Strings
import pro.adamzielonka.converter.platform.KeyValueStore
import pro.adamzielonka.converter.platform.MemoryStore
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** Drives the real screens through the same view model the apps use. */
class AppUiTest {

    private val phone = 412 to 915
    private val desktop = 1280 to 800

    /** A store with English texts and a dot as the separator, whatever the machine running the tests uses. */
    private fun store(settings: String = """{"language":"en","decimalSeparator":"Dot"}"""): MemoryStore =
        MemoryStore().also { it["settings"] = settings }

    private fun app(
        store: KeyValueStore = store(),
        size: Pair<Int, Int> = phone,
        legacy: () -> LegacyData? = { null },
        test: ComposeUiTest.(AppViewModel) -> Unit,
    ) = runDesktopComposeUiTest(width = size.first, height = size.second) {
        val viewModel = AppViewModel(store, legacy)
        setContent { AppContent(viewModel) }
        test(viewModel)
    }

    private fun ComposeUiTest.press(vararg tags: String) = tags.forEach { onNodeWithTag("key-$it").performClick() }
    private fun ComposeUiTest.top() = onNodeWithTag("value-top", useUnmergedTree = true)
    private fun ComposeUiTest.bottom() = onNodeWithTag("value-bottom", useUnmergedTree = true)
    private fun ComposeUiTest.symbol(card: String) = onNodeWithTag("symbol-$card", useUnmergedTree = true)

    private fun ComposeUiTest.openFromMenu(tag: String) {
        onNodeWithTag("open-menu").performClick()
        if (tag == "nav-library" || tag == "nav-settings") {
            // These two stay in view below the list of converters.
            onNodeWithTag(tag).assertIsDisplayed().performClick()
        } else {
            onNodeWithTag(tag).performScrollTo().performClick()
        }
        waitForIdle()
    }

    @Test
    fun typingConvertsWhileYouType() = app {
        onNodeWithTag("converter-title", useUnmergedTree = true).assertTextEquals("Length")
        symbol("top").assertTextEquals("km")
        symbol("bottom").assertTextEquals("mi")
        top().assertTextEquals("0")
        bottom().assertTextEquals("0")

        press("1", "6", "0", "9", "separator", "3", "4", "4")
        top().assertTextEquals("1609.344")
        bottom().assertTextEquals("1000")
    }

    @Test
    fun theKeypadEditsTheNumber() = app {
        press("1", "2", "separator", "5")
        top().assertTextEquals("12.5")
        press("sign")
        top().assertTextEquals("−12.5")
        press("backspace", "backspace")
        top().assertTextEquals("−12")
        press("clear")
        top().assertTextEquals("0")
    }

    @Test
    fun aHardwareKeyboardTypesToo() = app {
        onNodeWithTag("card-top").performKeyInput {
            pressKey(Key.Two)
            pressKey(Key.Period)
            pressKey(Key.NumPad5)
        }
        top().assertTextEquals("2.5")
        onNodeWithTag("card-top").performKeyInput { pressKey(Key.Backspace) }
        top().assertTextEquals("2.")
        onNodeWithTag("card-top").performKeyInput { pressKey(Key.Delete) }
        top().assertTextEquals("0")
    }

    @Test
    fun swappingExchangesTheUnits() = app {
        press("5")
        onNodeWithTag("swap").performClick()
        symbol("top").assertTextEquals("mi")
        symbol("bottom").assertTextEquals("km")
        top().assertTextEquals("5")
        bottom().assertTextEquals("8.04672")

        press("swap")
        symbol("top").assertTextEquals("km")
    }

    @Test
    fun tappingTheOtherValueContinuesFromTheResult() = app { viewModel ->
        press("1", "0")
        onNodeWithTag("card-bottom").performClick()
        assertTrue(!viewModel.conversion!!.topIsInput)
        // 10 km is 6.213711922 mi, which becomes the number being typed.
        bottom().assertTextEquals("6.213711922")
        press("clear", "1")
        bottom().assertTextEquals("1")
        top().assertTextEquals("1.609344")
    }

    @Test
    fun aUnitIsPickedFromTheSearchableList() = app {
        press("1")
        onNodeWithTag("unit-bottom").performClick()
        onNodeWithTag("unit-search").performTextInput("inch")
        onNodeWithTag("unit-option-in").performClick()
        waitForIdle()
        symbol("bottom").assertTextEquals("in")
        // 1 km in inches is a repeating decimal, so it is marked as rounded.
        bottom().assertTextEquals("39\u00A0370.07874")
        onNodeWithText("≈", useUnmergedTree = true).assertExists()
    }

    @Test
    fun pickingTheUnitOfTheOtherSideSwapsThem() = app {
        onNodeWithTag("unit-top").performClick()
        onNodeWithTag("unit-search").performTextInput("mi")
        onNodeWithTag("unit-option-mi").performClick()
        waitForIdle()
        symbol("top").assertTextEquals("mi")
        symbol("bottom").assertTextEquals("km")
    }

    @Test
    fun anotherConverterIsChosenFromTheMenu() = app {
        openFromMenu("nav-temperature")
        onNodeWithTag("converter-title", useUnmergedTree = true).assertTextEquals("Temperature")
        press("1", "0", "0")
        bottom().assertTextEquals("212")
        symbol("bottom").assertTextEquals("°F")
    }

    @Test
    fun aDivisionByZeroIsShownAsInfinity() = app {
        openFromMenu("nav-fuel")
        // 0 l/100 km is infinitely many miles per gallon.
        bottom().assertTextEquals("∞")
        bottom().assertContentDescriptionEquals("Infinity")
        press("8")
        bottom().assertTextEquals("29.40182292")

        // The other way round: the result becomes the typed value, and no miles per gallon is endless fuel.
        press("backspace")
        onNodeWithTag("card-bottom").performClick()
        top().assertTextEquals("∞")
    }

    @Test
    fun theListOfAllUnitsShowsInfinityToo() = app {
        openFromMenu("nav-fuel")
        onNodeWithTag("all-units").performClick()
        onNodeWithTag("result-l/100km").assertTextContains("0")
        onNodeWithTag("result-km/l").assertTextContains("∞")
    }

    @Test
    fun theListOfAllUnitsPicksTheResultUnit() = app {
        press("1")
        onNodeWithTag("all-units").performClick()
        onNodeWithTag("all-units-list").performScrollToNode(hasTestTag("result-ft"))
        onNodeWithTag("result-ft").performClick()
        waitForIdle()
        symbol("bottom").assertTextEquals("ft")
        bottom().assertTextEquals("3280.839895")
    }

    @Test
    fun veryLargeAndVerySmallResultsUseScientificNotation() = app { viewModel ->
        onNodeWithTag("unit-top").performClick()
        onNodeWithTag("unit-search").performTextInput("light")
        onNodeWithTag("unit-option-ly").performClick()
        waitForIdle()
        onNodeWithTag("unit-bottom").performClick()
        onNodeWithTag("unit-search").performTextInput("nm")
        onNodeWithTag("unit-option-nm").performClick()
        waitForIdle()
        press("1")
        // The exponent is drawn with raised ordinary digits, which every font has.
        bottom().assertTextEquals("9.460730473×1024")
        assertEquals("9.460730473×10²⁴", viewModel.conversion!!.result!!.text)
        assertEquals("9.460730473E24", viewModel.conversion!!.result!!.plain)
    }

    @Test
    fun aWideWindowShowsNavigationAndAllUnitsAtOnce() = app(size = desktop) {
        onNodeWithTag("open-menu").assertDoesNotExist()
        onNodeWithTag("nav-mass").assertExists()
        onNodeWithTag("all-units-list").assertExists()
        onNodeWithTag("nav-mass").performClick()
        press("1")
        symbol("bottom").assertTextEquals("lb")
        bottom().assertTextEquals("2.204622622")
    }

    @Test
    fun settingsChangeTheSeparatorPrecisionAndGrouping() = app { viewModel ->
        press("1", "2", "3", "4", "5", "separator", "5")
        top().assertTextEquals("12\u00A0345.5")
        openFromMenu("nav-settings")
        onNodeWithTag("separator-Comma").performScrollTo().performClick()
        onNodeWithTag("precision-6").performScrollTo().performClick()
        onNodeWithTag("group-digits").performScrollTo().performClick()
        onNodeWithTag("back").performClick()
        waitForIdle()
        top().assertTextEquals("12345,5")
        bottom().assertTextEquals("7671,14")
        onNodeWithText(",").assertExists()
        assertEquals(6, viewModel.settings.significantDigits)
    }

    @Test
    fun theLanguageSwitchesAtOnce() = app {
        openFromMenu("nav-settings")
        onNodeWithText("Settings").assertExists()
        onNodeWithTag("language-pl").performScrollTo().performClick()
        onNodeWithText("Ustawienia").assertExists()
        onNodeWithTag("back").performClick()
        waitForIdle()
        onNodeWithTag("converter-title", useUnmergedTree = true).assertTextEquals("Długość")
    }

    @Test
    fun everyLanguageShowsItsOwnTextsAndUnitNames() = app { viewModel ->
        openFromMenu("nav-settings")
        for (strings in Strings.ALL) {
            val code = strings.languageCode
            onNodeWithTag("language-$code").performScrollTo().performClick()
            waitForIdle()
            assertEquals(code, viewModel.language)
            onNodeWithText(strings.settings).assertExists()
            onNodeWithTag("language-$code").assertTextEquals(strings.languageName)
        }

        onNodeWithTag("language-es").performScrollTo().performClick()
        onNodeWithTag("back").performClick()
        waitForIdle()
        onNodeWithTag("converter-title", useUnmergedTree = true).assertTextEquals("Longitud")
        onNodeWithTag("unit-top").assertContentDescriptionEquals("Seleccionar unidad: Kilómetro")
        onNodeWithTag("unit-bottom").assertContentDescriptionEquals("Seleccionar unidad: Milla")
    }

    @Test
    fun turkishNamesStartWithTheDottedCapital() = app(store("""{"language":"tr","decimalSeparator":"Dot"}""")) {
        onNodeWithTag("converter-title", useUnmergedTree = true).assertTextEquals("Uzunluk")
        onNodeWithTag("unit-bottom").performClick()
        onNodeWithTag("unit-option-in").performScrollTo().assertTextContains("İnç")
        onNodeWithTag("unit-option-ly").performScrollTo().assertTextContains("Işık yılı")
    }

    @Test
    fun stateSurvivesARestart() {
        val store = store()
        app(store) {
            openFromMenu("nav-mass")
            press("7", "5")
            onNodeWithTag("swap").performClick()
        }
        app(store) {
            onNodeWithTag("converter-title", useUnmergedTree = true).assertTextEquals("Mass")
            symbol("top").assertTextEquals("lb")
            top().assertTextEquals("75")
        }
    }

    @Test
    fun aConverterIsCreatedInTheEditor() = app { viewModel ->
        openFromMenu("nav-library")
        onNodeWithTag("new-converter").performClick()
        waitForIdle()
        onNodeWithTag("save").assertIsNotEnabled()

        onNodeWithTag("converter-name").performTextInput("Typography")
        // Only two rows of icons are shown at first. The rest can be shown and hidden again.
        onNodeWithTag("icon-generic").assertIsSelected()
        onNodeWithTag("icon-science").assertDoesNotExist()
        onNodeWithTag("icons-toggle").performScrollTo().assertContentDescriptionEquals("More icons").performClick()
        onNodeWithTag("icon-science").assertExists()
        onNodeWithTag("icons-toggle").performScrollTo().assertContentDescriptionEquals("Fewer icons").performClick()
        onNodeWithTag("icon-science").assertDoesNotExist()

        // Choosing an icon hides the rest, and the chosen one stays in view.
        onNodeWithTag("icons-toggle").performScrollTo().performClick()
        onNodeWithTag("icon-science").performScrollTo().performClick()
        onNodeWithTag("icons-toggle").performScrollTo().assertContentDescriptionEquals("More icons")
        onNodeWithTag("icon-science").assertIsSelected()
        onNodeWithTag("icon-generic").assertDoesNotExist()

        // The first unit becomes the base unit.
        onNodeWithTag("add-unit").performScrollTo().performClick()
        onNodeWithTag("unit-symbol").performTextInput("pt")
        onNodeWithTag("unit-name").performTextInput("point")
        onNodeWithTag("relation-Factor").assertDoesNotExist()
        onNodeWithTag("dialog-confirm").performClick()

        // The second one is defined by a factor, which is checked while it is typed.
        onNodeWithTag("add-unit").performScrollTo().performClick()
        onNodeWithTag("unit-symbol").performTextInput("pc")
        onNodeWithTag("unit-name").performTextInput("pica")
        onNodeWithTag("unit-factor").performTextInput("12 *")
        onNodeWithTag("dialog-confirm").assertIsNotEnabled()
        onNodeWithTag("unit-factor").performTextReplacement("12")
        onNodeWithTag("relation-check", useUnmergedTree = true).assertTextEquals("1 pc = 12 pt")
        onNodeWithTag("dialog-confirm").assertIsEnabled().performClick()

        onNodeWithTag("save").assertIsEnabled().performClick()
        waitForIdle()

        val entry = assertNotNull(viewModel.library.entries.firstOrNull { it.converter.name.get("en") == "Typography" })
        assertEquals(listOf("pt", "pc"), entry.converter.units.map { it.symbol })
        assertEquals("science", entry.converter.definition.icon)
        assertEquals(entry.id, viewModel.entry?.id)
        onNodeWithTag("back").performClick()
        waitForIdle()
        onNodeWithTag("converter-title", useUnmergedTree = true).assertTextEquals("Typography")
        press("2", "4")
        symbol("bottom").assertTextEquals("pc")
        bottom().assertTextEquals("2")
    }

    @Test
    fun mistakesInTheEditorAreExplainedAndBlockSaving() = app {
        openFromMenu("nav-library")
        onNodeWithTag("entry-length").performClick()
        waitForIdle()
        onNodeWithTag("issues").assertDoesNotExist()

        // A second unit with the symbol of an existing one.
        onNodeWithTag("add-unit").performScrollTo().performClick()
        onNodeWithTag("unit-symbol").performTextInput("ft")
        onNodeWithTag("unit-factor").performTextInput("1")
        onNodeWithTag("dialog-confirm").performClick()
        onNodeWithTag("issues").assertExists()
        onNodeWithText("The symbol ft is used more than once.").assertExists()
        onNodeWithTag("save").assertIsNotEnabled()

        // Leaving asks before the changes are thrown away.
        onNodeWithTag("back").performClick()
        onNodeWithText("Discard changes?").assertExists()
        onNodeWithTag("confirm").performClick()
        waitForIdle()
        onNodeWithTag("entry-length").assertExists()
    }

    @Test
    fun changingTheBaseUnitKeepsTheConversions() = app { viewModel ->
        val before = viewModel.library["length"]!!.converter
        openFromMenu("nav-library")
        onNodeWithTag("entry-length").performClick()
        waitForIdle()
        val feet = before.definition.units.indexOfFirst { it.symbol == "ft" }
        onNodeWithTag("unit-$feet").performScrollTo().performClick()
        onNodeWithTag("relation-Base").performClick()
        onNodeWithTag("dialog-confirm").performClick()
        onNodeWithTag("save").assertIsEnabled().performClick()
        waitForIdle()

        val after = viewModel.library["length"]!!.converter
        assertEquals("ft", after.baseSymbol)
        val one = pro.adamzielonka.converter.core.math.Rational.ONE
        for (from in before.units) for (to in before.units) {
            assertEquals(
                before.convert(one, from, to),
                after.convert(one, after.units[after.indexOf(from.symbol)], after.units[after.indexOf(to.symbol)]),
                "${from.symbol} -> ${to.symbol}",
            )
        }
    }

    @Test
    fun theLibraryReordersHidesAndRestoresConverters() = app { viewModel ->
        openFromMenu("nav-library")
        assertEquals("length", viewModel.library.entries.first().id)
        onNodeWithTag("up-length").assertIsNotEnabled()
        onNodeWithTag("down-length").performClick()
        assertEquals(listOf("area", "length"), viewModel.library.entries.take(2).map { it.id })
        // The list must stay where it is, with the item that moved up still in view.
        onNodeWithTag("up-area").assertIsNotEnabled()
        onNodeWithTag("up-length").assertIsEnabled()

        onNodeWithTag("menu-area").performClick()
        waitForIdle()
        onNodeWithTag("remove").performClick()
        waitForIdle()
        assertNull(viewModel.library["area"])
        onAllNodesWithTag("entry-area").fetchSemanticsNodes().let { assertTrue(it.isEmpty()) }

        onNodeWithTag("menu-length").performClick()
        onNodeWithTag("duplicate").performClick()
        waitForIdle()
        assertTrue(viewModel.library.entries.any { it.converter.name.get("en") == "Length (copy)" })

        onNodeWithTag("library-menu").performClick()
        onNodeWithTag("restore-defaults").performClick()
        onNodeWithTag("confirm").performClick()
        waitForIdle()
        assertEquals("length", viewModel.library.entries.first().id)
        assertNotNull(viewModel.library["area"])
    }

    @Test
    fun theOrderOfUnitsIsChangedInTheEditor() = app { viewModel ->
        openFromMenu("nav-library")
        onNodeWithTag("entry-temperature").performScrollTo().performClick()
        waitForIdle()
        onNodeWithTag("unit-order").performScrollTo().performClick()
        onNodeWithTag("order-down-°C").performClick()
        onNodeWithTag("order-up-°C").assertIsEnabled()
        onNodeWithTag("dialog-confirm").performClick()
        onNodeWithTag("default-second").performScrollTo().performClick()
        onNodeWithTag("default-second-K").performClick()
        onNodeWithTag("save").performClick()
        waitForIdle()

        val temperature = viewModel.library["temperature"]!!
        assertEquals(pro.adamzielonka.converter.core.library.EntryKind.Modified, temperature.kind)
        assertEquals(listOf("°F", "°C", "K"), temperature.converter.units.take(3).map { it.symbol })
        assertEquals("K", temperature.converter.units[temperature.converter.defaultTo].symbol)

        // An edited built-in converter can go back to what was shipped.
        onNodeWithTag("menu-temperature").performScrollTo().performClick()
        onNodeWithTag("remove").performClick()
        onNodeWithTag("confirm").performClick()
        waitForIdle()
        assertEquals(pro.adamzielonka.converter.core.library.EntryKind.BuiltIn, viewModel.library["temperature"]!!.kind)
    }

    private fun ComposeUiTest.editedText(): String =
        onNodeWithTag("json").fetchSemanticsNode().config[androidx.compose.ui.semantics.SemanticsProperties.EditableText].text

    @Test
    fun aConverterIsEditedAsJson() = app { viewModel ->
        openFromMenu("nav-library")
        onNodeWithTag("new-converter").performClick()
        waitForIdle()
        onNodeWithTag("edit-json").assertContentDescriptionEquals("Edit as JSON").performClick()
        onNodeWithText("Edit as JSON").assertExists()
        onNodeWithTag("format-Json").assertIsSelected()
        onNodeWithTag("json").performTextReplacement("{ not json")
        onNodeWithTag("dialog-confirm").performClick()
        onNodeWithTag("text-error", useUnmergedTree = true).assertTextContains("This file is not a converter.", substring = true)
        onNodeWithTag("text-error", useUnmergedTree = true).assertTextContains("Unexpected JSON token", substring = true)
        onNodeWithTag("json").performTextReplacement(
            """{ "format": 2, "name": "Bytes", "units": [ { "symbol": "B", "name": "byte", "prefixes": ["k", "Ki"] } ] }""",
        )
        onNodeWithTag("text-error", useUnmergedTree = true).assertDoesNotExist()
        onNodeWithTag("dialog-confirm").performClick()
        onNodeWithTag("save").assertIsEnabled().performClick()
        waitForIdle()
        val bytes = assertNotNull(viewModel.library.entries.firstOrNull { it.converter.name.get("en") == "Bytes" })
        assertEquals(listOf("B", "kB", "KiB"), bytes.converter.units.map { it.symbol })
    }

    @Test
    fun theTextOfAConverterSwitchesBetweenJsonAndYaml() = app { viewModel ->
        openFromMenu("nav-library")
        onNodeWithTag("new-converter").performClick()
        waitForIdle()
        onNodeWithTag("edit-json").performClick()

        // Text that cannot be read stays as it is, with the reason.
        onNodeWithTag("json").performTextReplacement("{ \"format\": 2, ")
        onNodeWithTag("format-Yaml").performClick()
        onNodeWithTag("format-Json").assertIsSelected()
        onNodeWithTag("text-error", useUnmergedTree = true).assertTextContains("This file is not a converter.", substring = true)
        assertEquals("{ \"format\": 2, ", editedText())

        onNodeWithTag("json").performTextReplacement(
            """{ "format": 2, "name": "Bytes", "units": [ { "symbol": "B", "name": "byte", "prefixes": ["k", "Ki"] } ] }""",
        )
        onNodeWithTag("format-Yaml").performClick()
        onNodeWithTag("format-Yaml").assertIsSelected()
        onNodeWithText("Edit as YAML").assertExists()
        onNodeWithTag("text-error", useUnmergedTree = true).assertDoesNotExist()
        assertEquals("format: 2\nname: Bytes\nunits:\n  - symbol: B\n    name: byte\n    prefixes: [k, Ki]\n", editedText())
        assertEquals(TextFormat.Yaml, viewModel.settings.textFormat)

        // A mistake in YAML is reported with its line, and the way back to JSON keeps what was typed.
        onNodeWithTag("json").performTextReplacement("format: 2\nname: Bytes\nname: Bits\n")
        onNodeWithTag("dialog-confirm").performClick()
        onNodeWithTag("text-error", useUnmergedTree = true).assertTextContains("Line 3: Duplicate key 'name'", substring = true)
        onNodeWithTag("json").performTextReplacement(
            "# Sizes of files.\nformat: 2\nname: Bytes\nunits:\n  - symbol: B\n    name: byte\n    prefixes: [k, M]\n  - {symbol: bit, name: bit, factor: 1/8}\n",
        )
        onNodeWithTag("format-Json").performClick()
        onNodeWithText("Edit as JSON").assertExists()
        assertTrue("\"factor\": \"1/8\"" in editedText(), editedText())
        onNodeWithTag("format-Yaml").performClick()
        onNodeWithTag("dialog-confirm").performClick()
        onNodeWithTag("save").assertIsEnabled().performClick()
        waitForIdle()
        val bytes = assertNotNull(viewModel.library.entries.firstOrNull { it.converter.name.get("en") == "Bytes" })
        assertEquals(listOf("B", "kB", "MB", "bit"), bytes.converter.units.map { it.symbol })

        // The notation is remembered for the next converter.
        viewModel.editConverter(bytes.id)
        waitForIdle()
        onNodeWithTag("edit-json").assertContentDescriptionEquals("Edit as YAML").performClick()
        onNodeWithTag("format-Yaml").assertIsSelected()
        assertTrue(editedText().startsWith("format: 2\nname:\n  en: Bytes\nunits:\n  - symbol: B\n"), editedText())
    }

    @Test
    fun aYamlFileIsImported() = app { viewModel ->
        val name = viewModel.importConverter("# Typography\nformat: 2\nname: {en: Typography}\nunits:\n  - {symbol: pt, name: point}\n  - {symbol: pc, name: pica, factor: 12}\n")
        assertEquals("Typography", name)
        val entry = assertNotNull(viewModel.library.entries.firstOrNull { it.converter.name.get("en") == "Typography" })
        assertEquals(listOf("pt", "pc"), entry.converter.units.map { it.symbol })
        // Files are still written as JSON.
        val (file, text) = assertNotNull(viewModel.exportConverter(entry.id))
        assertEquals("typography.json", file)
        assertEquals(entry.converter.definition, pro.adamzielonka.converter.core.model.ConverterJson.decode(text))
    }

    @Test
    fun convertersAndSettingsOfVersionOneAreCarriedOver() {
        val own = """
            {"global":"en","name":{"en":"Paper"},"author":["me"],"units":[
            {"symbol":"sheet","descriptionPrefix":{},"description":{"en":"sheet"},"position":0,"expBase":10.0,"one":1.0,"shift":0.0,"shift2":0.0,"prefixes":[]},
            {"symbol":"ream","descriptionPrefix":{},"description":{"en":"ream"},"position":0,"expBase":10.0,"one":500.0,"shift":0.0,"shift2":0.0,"prefixes":[]}],
            "displayFrom":1,"displayTo":0}
        """.trimIndent()
        val legacy = LegacyData(listOf(own), pro.adamzielonka.converter.core.legacy.LegacyPreferences(theme = 2, decimalSeparator = ",", language = "en"))
        val store = MemoryStore()
        app(store, legacy = { legacy }) { viewModel ->
            assertEquals(pro.adamzielonka.converter.core.library.Palette.Green, viewModel.settings.palette)
            assertEquals(pro.adamzielonka.converter.core.library.DecimalSeparator.Comma, viewModel.settings.decimalSeparator)
            val paper = assertNotNull(viewModel.library.entries.firstOrNull { it.converter.name.get("en") == "Paper" })
            openFromMenu("nav-${paper.id}")
            press("2")
            symbol("top").assertTextEquals("ream")
            bottom().assertTextEquals("1000")
        }
        // The import happens once: a second start must not add the converter again.
        app(store, legacy = { legacy }) { viewModel ->
            assertEquals(1, viewModel.library.entries.count { it.converter.name.get("en") == "Paper" })
        }
    }
}
