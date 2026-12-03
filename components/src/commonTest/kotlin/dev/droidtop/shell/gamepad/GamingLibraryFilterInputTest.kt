package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GamingLibraryFilterInputTest {
    @Test
    fun backingOutOfAFacetRestoresItsRowBeforeDismissingTheSheet() {
        val navigation = GamingFilterNavigation<String>()
        val activated = mutableListOf<Int>()
        var dismissals = 0
        val dismiss = { dismissals += 1 }
        fun press(action: GamepadAction) {
            assertTrue(
                handleGamingLibraryFilterPress(
                    PadPress(action, repeat = false),
                    navigation.index,
                    count = 3,
                    onMove = { navigation.index = it },
                    onActivate = { if (navigation.facet == null) navigation.open("Store") else activated.add(it) },
                    onBack = { navigation.back(dismiss) },
                    onClear = {},
                    onClose = dismiss,
                ),
            )
        }

        press(GamepadAction.DOWN)
        assertEquals(1, navigation.index)
        press(GamepadAction.A)
        assertEquals("Store", navigation.facet)
        assertEquals(0, navigation.index)
        press(GamepadAction.DOWN)
        press(GamepadAction.A)
        assertEquals(listOf(1), activated)

        press(GamepadAction.B)
        assertNull(navigation.facet)
        assertEquals(1, navigation.index)
        assertEquals(0, dismissals)

        press(GamepadAction.BACK)
        assertEquals(1, dismissals)
    }
}
