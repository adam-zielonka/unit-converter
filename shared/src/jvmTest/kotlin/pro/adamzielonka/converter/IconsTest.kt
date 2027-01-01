package pro.adamzielonka.converter

import pro.adamzielonka.converter.core.model.ConverterIcons
import pro.adamzielonka.converter.ui.components.converterIcon
import pro.adamzielonka.converter.ui.editor.collapsedIcons
import pro.adamzielonka.converter.ui.icons.AppIcons
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertSame

/** Every icon a converter file may name has its own picture, and the editor never hides the chosen one. */
class IconsTest {

    @Test
    fun everyIconNameHasItsOwnPicture() {
        val names = ConverterIcons.ALL
        assertEquals(names.distinct(), names)
        assertEquals(ConverterIcons.GENERIC, names.last())
        assertEquals(names.size, names.map { converterIcon(it).name }.distinct().size)
        for (name in names - ConverterIcons.GENERIC) assertNotEquals(AppIcons.SwapHoriz.name, converterIcon(name).name, name)
    }

    @Test
    fun unknownNamesGetTheGenericIcon() {
        for (name in listOf(null, "", "Length", "no-such-icon")) assertSame(AppIcons.SwapHoriz, converterIcon(name))
        assertSame(AppIcons.SwapHoriz, converterIcon(ConverterIcons.GENERIC))
    }

    @Test
    fun twoRowsOfIconsAreShownWithRoomForTheButton() {
        val icons = ('a'..'t').map { it.toString() }
        assertEquals(icons.take(13), collapsedIcons(icons, "a", columns = 7))
        assertEquals(icons.take(13), collapsedIcons(icons, "m", columns = 7))
        assertEquals(icons.take(3), collapsedIcons(icons, "c", columns = 2))
    }

    @Test
    fun theChosenIconTakesTheLastPlaceWhenItWouldBeHidden() {
        val icons = ('a'..'t').map { it.toString() }
        assertEquals(icons.take(12) + "n", collapsedIcons(icons, "n", columns = 7))
        assertEquals(icons.take(12) + "t", collapsedIcons(icons, "t", columns = 7))
        assertEquals(icons.take(13), collapsedIcons(icons, "no-such-icon", columns = 7))
        assertEquals(icons.take(13), collapsedIcons(icons, null, columns = 7))
    }

    @Test
    fun allIconsAreShownWhenTheyFit() {
        val icons = ('a'..'t').map { it.toString() }
        assertEquals(icons, collapsedIcons(icons, "t", columns = 10))
        assertEquals(icons, collapsedIcons(icons, "a", columns = 40))
        assertEquals(icons.take(17), collapsedIcons(icons, "a", columns = 9))
    }
}
