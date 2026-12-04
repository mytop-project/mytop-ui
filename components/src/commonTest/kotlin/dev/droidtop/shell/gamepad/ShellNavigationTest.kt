package dev.droidtop.shell.gamepad

import androidx.compose.runtime.saveable.SaverScope
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.Test

/**
 * The shell's three levels and what B means at each (see [ShellBackStack]).
 * Build 542: B from a PC game's detail landed on the system carousel, at
 * the top, instead of the grid it was opened from.
 */
class ShellNavigationTest {

    @Test
    fun `the system view starts on the system the person came from, by id`() {
        val keys = listOf("collection:all", "system:gb", "system:snes")
        assertEquals(2, restoredFocusIndex(keys, "system:snes"))
        // A rescan that adds a system ahead of it moves the index, not the system.
        assertEquals(3, restoredFocusIndex(listOf("collection:all", "system:atari2600", "system:gb", "system:snes"), "system:snes"))
    }

    @Test
    fun `the system view starts on the first card with nothing to return to`() {
        val keys = listOf("collection:all", "system:gb")
        assertEquals(0, restoredFocusIndex(keys, null))
        assertEquals(0, restoredFocusIndex(keys, "system:gone"))
    }

    @Test
    fun desktopReturnsToAllGamesWhenTheFocusedSystemDisappears() {
        val systems = listOf(null, "gb", "snes")
        assertEquals(2, restoredFocusIndex(systems, "snes"))
        assertEquals(0, restoredFocusIndex(systems, "removed"))
        assertEquals(0, restoredFocusIndex(systems, null))
    }

    @Test
    fun shellBackReturnsToHomeOnlyWhenHomeIsAvailable() {
        val nav = stack()
        assertFalse(nav.backToHome(homeAvailable = false))
        assertEquals(ShellPlace.Section(GamingSection.GAMES), nav.place)
        assertTrue(nav.backToHome())
        assertEquals(ShellPlace.Section(GamingSection.HOME), nav.place)
        assertFalse(nav.backToHome())
    }

    private fun stack() = ShellBackStack(GamingSection.GAMES)

    // listSaver's save asks its SaverScope what may be stored; this one
    // stores anything, which is all the round-trip tests need.
    private val saverScope = object : SaverScope {
        override fun canBeSaved(value: Any) = true
    }

    @Test
    fun backFromADetailReturnsToTheGroupItWasOpenedFrom() {
        val nav = stack()
        nav.openGroup("system:snes")
        nav.rememberFocus("game-42")
        nav.openDetail("game-42")

        assertEquals(ShellPlace.Detail("game-42"), nav.place)
        assertEquals(ShellPlace.Group("system:snes"), nav.under)

        assertEquals(ShellPlace.Group("system:snes"), nav.back())
        assertEquals("game-42", nav.focusHere)
    }

    @Test
    fun backFromAGroupSOptionsScreenReturnsToThatGroup() {
        val nav = stack()
        nav.openGroup("system:snes")
        nav.rememberFocus("astroneer")
        nav.openOptions()

        assertEquals(ShellPlace.Options("system:snes"), nav.place)
        assertEquals(ShellPlace.Group("system:snes"), nav.under)

        assertEquals(ShellPlace.Group("system:snes"), nav.back())
        assertFalse(nav.optionsOpen)
        assertEquals("system:snes", nav.groupKey)
        assertEquals("astroneer", nav.focusHere)
    }

    @Test
    fun leavingTheGroupClosesItsOptionsScreenWithIt() {
        val nav = stack()
        nav.openGroup("system:snes")
        nav.openOptions()
        nav.openGroup(null)
        assertFalse(nav.optionsOpen)
        assertEquals(ShellPlace.Section(GamingSection.GAMES), nav.place)
    }

    @Test
    fun thereIsNoOptionsScreenWithoutAGroupUnderIt() {
        val nav = stack()
        nav.openOptions()
        assertFalse(nav.optionsOpen)
        assertFalse(nav.canGoBack)
    }

    @Test
    fun backFromAGroupReturnsToTheSection() {
        val nav = stack()
        nav.openGroup("system:snes")
        assertEquals(ShellPlace.Section(GamingSection.GAMES), nav.back())
        assertNull(nav.groupKey)
    }

    @Test
    fun backAtTheTopOfTheShellGoesNowhere() {
        val nav = stack()
        assertFalse(nav.canGoBack)
        assertNull(nav.back())
        assertEquals(ShellPlace.Section(GamingSection.GAMES), nav.place)
    }

    @Test
    fun openingAnotherVersionOfTheSameGameIsSidewaysNotDeeper() {
        val nav = stack()
        nav.openGroup("system:snes")
        nav.openDetail("fetish-locator-week-1")
        nav.openDetail("fetish-locator-week-2")

        assertEquals(ShellPlace.Group("system:snes"), nav.back())
        assertNull(nav.detailId)
        assertEquals("system:snes", nav.groupKey)
    }

    @Test
    fun eachPlaceRemembersWhatWasFocusedInIt() {
        val nav = stack()
        nav.openGroup("system:gb")
        nav.rememberFocus("gb-game")
        nav.openGroup("system:snes")
        nav.rememberFocus("snes-game")

        assertEquals("gb-game", nav.focusIn(ShellPlace.Group("system:gb")))
        assertEquals("snes-game", nav.focusIn(ShellPlace.Group("system:snes")))
        nav.openGroup("system:snes")
        assertEquals("snes-game", nav.focusHere)
    }

    @Test
    fun backFromASystemSGamelistReturnsToTheSystemViewOnThatSystem() {
        val nav = stack()
        nav.openGroup("system:snes")
        assertEquals(ShellPlace.Section(GamingSection.GAMES), nav.back())

        assertNull(nav.groupKey)
        assertEquals("system:snes", nav.focusHere)
    }

    @Test
    fun quickSystemSelectMovesTheSystemViewSFocusWithIt() {
        val nav = stack()
        nav.openGroup("system:gb")
        nav.openGroup("system:snes")
        nav.back()

        assertEquals("system:snes", nav.focusHere)
    }

    @Test
    fun theSystemThePersonCameFromSurvivesARecreate() {
        val nav = stack()
        nav.openGroup("system:snes")
        nav.back()
        val saved = with(ShellBackStack.Saver) { saverScope.save(nav) }
        val restored = ShellBackStack.Saver.restore(saved!!)!!

        assertEquals("system:snes", restored.focusHere)
    }

    @Test
    fun aGroupThisSessionHasNotBeenInHasNothingToReturnTo() {
        val nav = stack()
        nav.openGroup("system:gc")
        assertNull(nav.focusHere)
    }

    @Test
    fun switchingSectionsLeavesNoGroupOrDetailOpen() {
        val nav = stack()
        nav.openGroup("system:snes")
        nav.openDetail("game-1")
        nav.openSection(GamingSection.SETTINGS)

        assertEquals(GamingSection.SETTINGS, nav.section)
        assertNull(nav.groupKey)
        assertNull(nav.detailId)
        assertFalse(nav.canGoBack)
    }

    @Test
    fun movingSidewaysBetweenGroupsClosesTheOpenDetail() {
        val nav = stack()
        nav.openGroup("system:snes")
        nav.openDetail("game-1")
        nav.openGroup("system:snes")
        assertNull(nav.detailId)
        assertTrue(nav.canGoBack)
    }

    @Test
    fun theSaverRoundTripsTheWholePlace() {
        val nav = stack()
        nav.openGroup("system:snes")
        nav.rememberFocus("snes-game")
        nav.openOptions()
        nav.openSection(GamingSection.SETTINGS)

        val saved = with(ShellBackStack.Saver) { saverScope.save(nav) }
        val restored = ShellBackStack.Saver.restore(saved!!)

        assertEquals(GamingSection.SETTINGS, restored!!.section)
        assertNull(restored.groupKey)
        assertNull(restored.detailId)
        assertFalse(restored.optionsOpen)
        // The focus saved in a place the section switch left survives:
        // returning to that console system lands on the game that was on it.
        assertEquals("snes-game", restored.focusIn(ShellPlace.Group("system:snes")))
        assertEquals(ShellPlace.Section(GamingSection.SETTINGS), restored.place)
    }

    @Test
    fun theSaverRoundTripsAnOpenDetailAndPerPlaceFocus() {
        val nav = stack()
        nav.openGroup("system:snes")
        nav.rememberFocus("snes-game")
        nav.openDetail("snes-game")

        val saved = with(ShellBackStack.Saver) { saverScope.save(nav) }
        val restored = ShellBackStack.Saver.restore(saved!!)

        assertEquals("system:snes", restored!!.groupKey)
        assertEquals("snes-game", restored.detailId)
        assertEquals(ShellPlace.Detail("snes-game"), restored.place)
        assertEquals(ShellPlace.Group("system:snes"), restored.under)
        // B out of the restored detail lands on the game it was opened
        // from, same as it did before the save.
        assertEquals(ShellPlace.Group("system:snes"), restored.back())
        assertEquals("snes-game", restored.focusHere)
    }

    @Test
    fun theSaverSavesAndRestoresTheTopLevelOfTheShell() {
        val saved = with(ShellBackStack.Saver) { saverScope.save(stack()) }
        val restored = ShellBackStack.Saver.restore(saved!!)

        assertEquals(GamingSection.GAMES, restored!!.section)
        assertNull(restored.groupKey)
        assertNull(restored.detailId)
        assertFalse(restored.optionsOpen)
        assertNull(restored.back())
    }

    @Test
    fun theSaverRefusesASaveItCannotReadBack() {
        assertNull(ShellBackStack.Saver.restore(emptyList<Any>()))
        assertNull(ShellBackStack.Saver.restore(listOf("not-a-section")))
    }

    @Test
    fun aSavedPlaceForTheRemovedPCSystemFallsBackToRetroGamesRoot() {
        val restored = ShellBackStack.Saver.restore(
            listOf("GAMES", "system:pc", "old-game", true, "group:system:pc", "old-game"),
        )

        assertEquals(GamingSection.GAMES, restored!!.section)
        assertEquals(ShellPlace.Section(GamingSection.GAMES), restored.place)
        assertNull(restored.groupKey)
        assertNull(restored.detailId)
        assertFalse(restored.optionsOpen)
        assertNull(restored.focusIn(ShellPlace.Group("system:pc")))
    }

    @Test
    fun adjacentGroupWrapsInBothDirections() {
        val groups = listOf("all", "pc", "nes")
        assertEquals("nes", adjacentGamingGroup(groups, "all", -1))
        assertEquals("all", adjacentGamingGroup(groups, "nes", 1))
        assertEquals(null, adjacentGamingGroup(groups, "removed", 1))
        assertEquals(null, adjacentGamingGroup(listOf("all"), "all", 1))
    }
}
