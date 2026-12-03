package dev.droidtop.shell.gamepad

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GamingLibraryJumpMenuTest {
    @Test
    fun letterActionJumpsToFirstVisibleMatchAndDismisses() {
        val menu = GamingLibraryJumpMenu()
        val events = mutableListOf<String>()
        val jump: (Int) -> Unit = { events.add("jump $it") }
        val dismiss: () -> Unit = { events.add("dismiss") }
        menu.focus.intValue = 3
        menu.gameActions(3, jump, dismiss).first().onSelect?.invoke()
        assertTrue(menu.pickingLetter)
        assertEquals(0, menu.focus.intValue)

        val targets = gamingLibraryLetterTargets(listOf("Beta", "Alpha", "Another")) { it }
        val letters = menu.letterActions(targets, jump, dismiss)
        assertEquals(listOf("A", "B"), letters.map { it.title })
        letters.first().onSelect?.invoke()
        assertEquals(listOf("jump 1", "dismiss"), events)
    }

    @Test
    fun backLeavesLetterPageBeforeDismissing() {
        val menu = GamingLibraryJumpMenu()
        var dismissed = 0
        val dismiss: () -> Unit = { dismissed++ }
        assertTrue(menu.gameActions(0, {}, dismiss).isEmpty())
        menu.focus.intValue = 3
        menu.gameActions(1, {}, dismiss).first().onSelect?.invoke()
        menu.focus.intValue = 1
        menu.back(dismiss)
        assertFalse(menu.pickingLetter)
        assertEquals(3, menu.focus.intValue)
        assertEquals(0, dismissed)
        menu.back(dismiss)
        assertEquals(1, dismissed)
    }

    @Test
    fun refreshKeepsHighlightedLetterAndLeavesAnEmptyPicker() {
        val menu = GamingLibraryJumpMenu()
        menu.gameActions(3, {}, {}).first().onSelect?.invoke()
        menu.reconcileLetters(listOf("A", "B", "D"))
        menu.focus.intValue = 1

        menu.reconcileLetters(listOf("B", "C", "D"))
        assertEquals(0, menu.focus.intValue)
        assertTrue(menu.pickingLetter)

        menu.reconcileLetters(emptyList())
        assertFalse(menu.pickingLetter)
        assertEquals(0, menu.focus.intValue)
    }
}
