package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress
import kotlin.test.Test
import kotlin.test.assertEquals

class GamingQuickTileTest {
    @Test
    fun tileColumnsFollowPaneWidth() {
        assertEquals(1, gamingQuickTileColumns(299))
        assertEquals(2, gamingQuickTileColumns(300))
        assertEquals(2, gamingQuickTileColumns(480))
        assertEquals(2, gamingQuickTileColumns(619))
        assertEquals(3, gamingQuickTileColumns(620))
        assertEquals(3, gamingQuickTileColumns(760))
    }

    @Test
    fun cursorMovesBetweenSlidersAndTiles() {
        val sliders = 2
        val tiles = 7
        val columns = 3
        fun move(from: Int, dir: QuickMove) = gamingQuickTileMove(from, sliders, tiles, columns, dir)

        // Inside the slider strip: up and down step one row, left and
        // right are adjustments, so they do not move.
        assertEquals(1, move(0, QuickMove.DOWN))
        assertEquals(0, move(1, QuickMove.UP))
        assertEquals(0, move(0, QuickMove.UP))
        assertEquals(1, move(1, QuickMove.LEFT))
        assertEquals(1, move(1, QuickMove.RIGHT))

        // Down from the last slider lands on the first tile; up from the
        // first tile row goes back to the last slider.
        assertEquals(2, move(1, QuickMove.DOWN))
        assertEquals(1, move(2, QuickMove.UP))
        assertEquals(1, move(4, QuickMove.UP))

        // Inside the grid: left and right step one tile, up and down a
        // whole row, and neither leaves the grid at its edges.
        assertEquals(3, move(2, QuickMove.RIGHT))
        assertEquals(2, move(2, QuickMove.LEFT))
        assertEquals(5, move(2, QuickMove.DOWN))
        assertEquals(2, move(5, QuickMove.UP))
        // A short last row still catches a Down press instead of eating it.
        assertEquals(8, move(6, QuickMove.DOWN))
        assertEquals(8, move(8, QuickMove.RIGHT))
    }

    @Test
    fun emptyGridKeepsCursorAtStart() {
        assertEquals(0, gamingQuickTileMove(0, 0, 0, 2, QuickMove.DOWN))
    }

    @Test
    fun routesSliderAdjustmentSeparatelyFromTileActivation() {
        val events = mutableListOf<String>()
        fun press(action: GamepadAction, selected: Int, repeat: Boolean = false) {
            handleGamingQuickTilePress(
                PadPress(action, repeat), selected, sliderCount = 1, tileCount = 2, columns = 2,
                onMove = { index, held -> events.add("move $index $held") },
                onActivate = { events.add("activate $it") },
                onAdjust = { index, step -> events.add("adjust $index $step") },
            )
        }

        press(GamepadAction.LEFT, selected = 0)
        press(GamepadAction.A, selected = 0)
        press(GamepadAction.DOWN, selected = 0, repeat = true)
        press(GamepadAction.A, selected = 2)
        assertEquals(listOf("adjust 0 -1", "move 1 true", "activate 1"), events)
    }
}
