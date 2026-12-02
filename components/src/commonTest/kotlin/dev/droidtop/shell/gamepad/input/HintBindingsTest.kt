package dev.droidtop.shell.gamepad.input

import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.Test

/**
 * A hint row promises only what dispatches (docs/SPEC.md 7j, UI pass
 * 2026-09-24 H8): the row is the pairs whose [HintBinding.bound]
 * conditions hold, nothing else, and a condition that dies takes the
 * promise with it in the same read.
 */
class HintBindingsTest {

    @Test
    fun aBindingWhoseConditionFailsIsNotPromised() {
        val pairs = activeHintPairs(
            listOf(
                HintBinding(GamepadAction.A, "Open") { false },
                HintBinding(GamepadAction.B, "Close"),
            )
        )

        assertEquals(listOf(GamepadAction.B to "Close"), pairs)
    }

    @Test
    fun aBindingWithNoConditionIsAlwaysPromised() {
        val pairs = activeHintPairs(listOf(HintBinding(GamepadAction.Y, "Info")))

        assertEquals(listOf(GamepadAction.Y to "Info"), pairs)
    }

    @Test
    fun orderIsTheCallersSoARowReadsTheSameBuiltLeftToRight() {
        val pairs = activeHintPairs(
            listOf(
                HintBinding(GamepadAction.B, "Back") { true },
                HintBinding(GamepadAction.A, "Select") { false },
                HintBinding(GamepadAction.SELECT, "Options") { true },
            )
        )

        assertEquals(
            listOf(GamepadAction.B to "Back", GamepadAction.SELECT to "Options"),
            pairs,
        )
    }

    @Test
    fun nothingBoundMeansNothingPromised() {
        assertEquals(emptyList<Pair<GamepadAction, String>>(), activeHintPairs(emptyList()))
    }

    @Test
    fun onlyTheFocusOwnersDeclarationShowsAndALateReleaseByTheOldOwnerIsIgnored() {
        val host = FocusedHints()
        val first = Any()
        val second = Any()
        val one = listOf(HintBinding(GamepadAction.A, "One"))
        val two = listOf(HintBinding(GamepadAction.A, "Two"))

        host.declare(first, one)
        assertSame(one, host.bindings)

        // The next element takes the focus before the old one reports losing it.
        host.declare(second, two)
        host.release(first)
        assertSame(two, host.bindings)

        host.release(second)
        assertNull(host.bindings)
    }

    private val menus = ShellMenuHints
    private val own = listOf(HintBinding(GamepadAction.A, "Select"))
    private val sheet = listOf(HintBinding(GamepadAction.B, "Back"))

    @Test
    fun theMenuPillsAreStartMenuAndR2QuickMenuAndNothingElse() {
        assertEquals(
            listOf(GamepadAction.START to "Menu", GamepadAction.R2 to "Quick Menu"),
            activeHintPairs(menus),
        )
    }

    @Test
    fun aScreensFooterBeginsWithBothMenuPillsThenItsOwnHints() {
        val row = footerBindings(null, false, null, own, menus, emptyList())
        assertEquals(menus + own, row)
    }

    @Test
    fun aFocusedElementsDeclarationReplacesTheFallbackButKeepsTheMenuPills() {
        val declared = listOf(HintBinding(GamepadAction.X, "Filter"))
        assertEquals(menus + declared, footerBindings(null, false, declared, own, menus, emptyList()))
    }

    @Test
    fun aSheetShowsItsOwnHintsAloneTheMenusDoingNothingBehindIt() {
        assertEquals(sheet, footerBindings(sheet, false, null, own, menus, emptyList()))
    }

    @Test
    fun aLayerThatAnswersStartAndR2KeepsBothPills() {
        assertEquals(menus + sheet, footerBindings(sheet, true, null, own, menus, emptyList()))
    }

    @Test
    fun noFooterNamesAShoulderThatSwitchesSection() {
        val pairs = activeHintPairs(footerBindings(null, false, null, own, menus, emptyList()))
        assertEquals(emptyList<Pair<GamepadAction, String>>(), pairs.filter { it.first == GamepadAction.L || it.first == GamepadAction.R })
    }

    @Test
    fun aTooltipShowsOnlyInsideTheTopmostLayer() {
        val hints = FocusedHints()
        val page = Any()
        val menu = Any()
        val dialog = Any()
        assertEquals(true, hints.tipsAllowedFor(page))
        hints.pushLayer(Any(), emptyList(), false, menu)
        assertEquals(false, hints.tipsAllowedFor(page))
        assertEquals(true, hints.tipsAllowedFor(menu))
        hints.pushLayer(Any(), emptyList(), false, dialog)
        assertEquals(false, hints.tipsAllowedFor(menu))
        assertEquals(true, hints.tipsAllowedFor(dialog))
    }
}
