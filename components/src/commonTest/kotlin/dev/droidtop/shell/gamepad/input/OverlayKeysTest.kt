package dev.droidtop.shell.gamepad.input

import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.Test

/**
 * The overlay stack owns the keys from the moment an overlay is pushed
 * (docs/SPEC.md 6e, mytop-project/tracker#359): the library behind a game menu
 * never sees the opening A's release or the first D-pad press.
 */
class OverlayKeysTest {
    private val a = 96 // KeyEvent.KEYCODE_BUTTON_A
    private val b = 97 // KeyEvent.KEYCODE_BUTTON_B
    private val dpadDown = 20 // KeyEvent.KEYCODE_DPAD_DOWN

    private val keys = OverlayKeys()
    private val menu = Any()
    private val sheet = Any()

    /** The library is layer 0 (the activity window); the menu pushed on top of it is layer 1. */
    private fun library(code: Int, down: Boolean, repeat: Int = 0) = keys.route(0, code, down, repeat)

    private fun menuLayer(code: Int, down: Boolean, repeat: Int = 0) =
        keys.route(keys.layerOf(menu), code, down, repeat)

    @Test
    fun `the library never sees the opening A release or the first D-pad press`() {
        assertTrue(library(a, down = true), "A down reaches the library, which opens the menu")
        keys.push(menu)
        // Window focus is still on the activity: the release and the D-pad arrive there.
        assertFalse(library(a, down = false), "A up must not reach the library")
        assertFalse(library(dpadDown, down = true), "D-pad down must not reach the library")
        assertFalse(library(dpadDown, down = true, repeat = 1))
        assertFalse(library(dpadDown, down = false))
    }

    @Test
    fun `once the menu window has focus the D-pad reaches it and the opening A release does not`() {
        assertTrue(library(a, down = true))
        keys.push(menu)
        assertFalse(menuLayer(a, down = false), "the release of a press the library took is not the menu's")
        assertTrue(menuLayer(dpadDown, down = true))
        assertTrue(menuLayer(dpadDown, down = true, repeat = 1))
        assertTrue(menuLayer(dpadDown, down = false))
        assertTrue(menuLayer(a, down = true), "a fresh A belongs to the menu")
        assertTrue(menuLayer(a, down = false))
    }

    @Test
    fun `the closing B release does not reach the screen under the menu`() {
        keys.push(menu)
        assertTrue(menuLayer(b, down = true))
        keys.pop(menu)
        assertFalse(library(b, down = false), "B up must not back out of the library too")
        assertTrue(library(b, down = true), "the next fresh press is the library's again")
        assertTrue(library(b, down = false))
    }

    @Test
    fun `a press swallowed under an overlay stays swallowed when the overlay closes first`() {
        keys.push(menu)
        assertFalse(library(dpadDown, down = true))
        keys.pop(menu)
        assertFalse(library(dpadDown, down = false))
    }

    @Test
    fun `a window under two overlays is covered by both and a pop uncovers one layer`() {
        keys.push(menu)
        keys.push(sheet)
        assertFalse(menuLayer(dpadDown, down = true), "the menu is covered by the sheet")
        assertTrue(keys.route(keys.layerOf(sheet), dpadDown, true, 0), "the sheet is on top")
        keys.pop(sheet)
        assertTrue(menuLayer(a, down = true), "the menu is on top again")
    }

    @Test
    fun replacementOverlayDoesNotInheritAHeldKeyAtTheSameDepth() {
        keys.push(menu)
        assertTrue(menuLayer(dpadDown, down = true))
        keys.pop(menu)
        keys.push(sheet)
        val replacement = keys.layerOf(sheet)
        assertFalse(keys.route(replacement, dpadDown, down = true, repeatCount = 1))
        assertFalse(keys.route(replacement, dpadDown, down = false, repeatCount = 0))
        assertTrue(keys.route(replacement, dpadDown, down = true, repeatCount = 0))
    }

    @Test
    fun tracksNativeKeyCodesWithoutNarrowingThem() {
        val rootKey = 1L
        val overlayKey = 1L shl 32
        assertTrue(keys.route(0, rootKey, down = true, repeatCount = 0))
        keys.push(menu)
        val layer = keys.layerOf(menu)
        assertTrue(keys.route(layer, overlayKey, down = true, repeatCount = 0))
        assertFalse(keys.route(layer, rootKey, down = false, repeatCount = 0))
        assertTrue(keys.route(layer, overlayKey, down = true, repeatCount = 1))
        assertTrue(keys.route(layer, overlayKey, down = false, repeatCount = 0))
    }

    @Test
    fun `without overlays every press and release is delivered`() {
        assertTrue(library(dpadDown, down = true))
        assertTrue(library(dpadDown, down = true, repeat = 1))
        assertTrue(library(dpadDown, down = false))
        assertTrue(library(a, down = false))
    }
}
