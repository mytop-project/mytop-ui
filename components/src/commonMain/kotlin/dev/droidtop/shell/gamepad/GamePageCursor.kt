package dev.droidtop.shell.gamepad.pc

import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.menuStep

enum class PageZone { ACTIONS, TABS, CONTENT }

data class GamePageCursor(val zone: PageZone, val row: Int)

/** A held direction scrolls within the current zone. Crossing into another zone takes a fresh press. */
fun stepGamePageCursor(
    zone: PageZone,
    row: Int,
    rowCount: Int,
    action: GamepadAction,
    repeat: Boolean,
): GamePageCursor = when (action) {
    GamepadAction.UP -> when (zone) {
        PageZone.ACTIONS -> GamePageCursor(zone, row)
        PageZone.TABS -> GamePageCursor(if (repeat) zone else PageZone.ACTIONS, row)
        PageZone.CONTENT -> when {
            row > 0 -> GamePageCursor(zone, row - 1)
            repeat -> GamePageCursor(zone, row)
            else -> GamePageCursor(PageZone.TABS, row)
        }
    }
    GamepadAction.DOWN -> when (zone) {
        PageZone.ACTIONS -> GamePageCursor(if (repeat) zone else PageZone.TABS, row)
        PageZone.TABS -> if (!repeat && rowCount > 0) GamePageCursor(PageZone.CONTENT, 0) else GamePageCursor(zone, row)
        PageZone.CONTENT -> GamePageCursor(zone, menuStep(row, rowCount, 1))
    }
    else -> GamePageCursor(zone, row)
}
