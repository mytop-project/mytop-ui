package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.activeHintPairs
import dev.droidtop.shell.gamepad.pc.GamingPageActions
import dev.droidtop.shell.gamepad.pc.PageButton
import dev.droidtop.shell.gamepad.pc.gamePageHints
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GamePageActionsTest {
    @Test
    fun playFavouriteAndTabShortcutsDispatchToThePageCallbacks() {
        val actions = mutableListOf<String>()
        val page = GamingPageActions(
            onPrimary = { actions += "play" },
            onFavourite = { actions += "favourite" },
            onOptions = { actions += "options" },
            onRunWith = { actions += "run with" },
        )
        val stepTab: (Int) -> Unit = { actions += "tab $it" }

        page.press(PageButton.PRIMARY)
        assertTrue(page.shortcut(GamepadAction.X, stepTab))
        assertTrue(page.shortcut(GamepadAction.Y, stepTab))
        assertTrue(page.shortcut(GamepadAction.L, stepTab))
        assertTrue(page.shortcut(GamepadAction.R, stepTab))
        assertFalse(page.shortcut(GamepadAction.A, stepTab))
        assertEquals(listOf("play", "play", "favourite", "tab -1", "tab 1"), actions)
    }

    @Test
    fun rowOptionsOverrideSelectAndLeaveTheGameOptionsShortcutAvailable() {
        val actions = mutableListOf<String>()
        val page = GamingPageActions(
            onPrimary = {},
            onFavourite = {},
            onOptions = { actions += "button options" },
            onRunWith = {},
        )
        val menu: () -> Unit = { actions += "game options" }
        val row: () -> Unit = { actions += "row options" }

        page.press(PageButton.OPTIONS)
        assertTrue(page.shortcut(GamepadAction.SELECT, {}, menu, row))
        assertTrue(page.shortcut(GamepadAction.L2, {}, menu, row))
        assertEquals(listOf("button options", "row options", "game options"), actions)
    }
    @Test
    fun disabledPrimaryConsumesTheShortcutWithoutLaunchingUnlessTheHostAllowsIt() {
        val actions = mutableListOf<String>()
        for (shortcutAvailable in listOf(false, true)) {
            val page = GamingPageActions(
                onPrimary = { actions += "choose runner" },
                onFavourite = {},
                onOptions = {},
                onRunWith = {},
                primaryAvailable = false,
                primaryShortcutAvailable = shortcutAvailable,
            )
            page.press(PageButton.PRIMARY)
            assertTrue(page.shortcut(GamepadAction.X, {}))
            assertEquals(if (shortcutAvailable) listOf("choose runner") else emptyList(), actions)
        }
    }

    @Test
    fun disabledSecondaryActionsDoNotRunOrAppearInTheFooter() {
        val page = GamingPageActions(
            onPrimary = {},
            onFavourite = { error("Favourite should be disabled") },
            onOptions = { error("Options should be disabled") },
            onRunWith = { error("Run with should be disabled") },
            secondaryAvailable = false,
        )

        page.press(PageButton.RUN_WITH)
        assertTrue(page.shortcut(GamepadAction.Y, {}))
        assertTrue(page.shortcut(GamepadAction.L2, {}))
        assertTrue(page.shortcut(GamepadAction.SELECT, {}, onSelectedRowOptions = { error("Row options should be disabled") }))
        val hints = activeHintPairs(gamePageHints(
            primaryVerb = "Play",
            primaryAvailable = { false },
            confirmAvailable = { false },
            rowOptionsAvailable = { true },
            secondaryAvailable = { page.secondaryAvailable },
        ))
        assertEquals(listOf(GamepadAction.B to "Back"), hints)
    }
}
