package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.activeHintPairs
import dev.droidtop.shell.gamepad.input.themedGameListHints
import dev.droidtop.shell.gamepad.pc.handleGamingLibraryEntryAction
import dev.droidtop.shell.gamepad.theme.handleEsDeGameListFaceAction
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GamingGameOptionsInputTest {
    @Test
    fun libraryOptionsAreDistinctFromOpenAndPlay() {
        val actions = mutableListOf<String>()
        assertTrue(handleGamingLibraryEntryAction(
            GamepadAction.L2,
            onOpen = { actions += "open" },
            onPlay = { actions += "play" },
            onOptions = { actions += "options" },
        ))
        assertEquals(listOf("options"), actions)
        assertFalse(handleGamingLibraryEntryAction(GamepadAction.L2, onOpen = { error("Unexpected open") }))
    }

    @Test
    fun themedOptionsAreDistinctFromInfoAndFavorite() {
        val actions = mutableListOf<String>()
        assertTrue(handleEsDeGameListFaceAction(
            GamepadAction.L2,
            showInfo = { actions += "info" },
            toggleFavorite = { actions += "favorite" },
            showOptions = { actions += "options" },
        ))
        assertEquals(listOf("options"), actions)
        assertFalse(handleEsDeGameListFaceAction(
            GamepadAction.L2,
            showInfo = { error("Unexpected info") },
            toggleFavorite = { error("Unexpected favorite") },
        ))
    }

    @Test
    fun themedOptionsHintFollowsTheFocusedGame() {
        var focused = false
        val hints = themedGameListHints(gameUnderCursor = { focused })
        assertFalse(activeHintPairs(hints).any { it.first == GamepadAction.L2 })

        focused = true
        assertTrue(GamepadAction.L2 to "Game options" in activeHintPairs(hints))
    }
}
