package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress

/** Dispatches library filter controls before they can reach the library behind the sheet. */
fun handleGamingLibraryFilterPress(
    press: PadPress,
    index: Int,
    count: Int,
    onMove: (Int) -> Unit,
    onActivate: (Int) -> Unit,
    onBack: () -> Unit,
    onClear: () -> Unit,
    onClose: () -> Unit,
): Boolean {
    when (press.action) {
        GamepadAction.UP, GamepadAction.DOWN -> onMove(gamingMenuMove(index, count, press))
        GamepadAction.A -> if (index in 0 until count) onActivate(index)
        GamepadAction.B, GamepadAction.BACK -> onBack()
        GamepadAction.X -> onClear()
        GamepadAction.SELECT -> onClose()
        else -> Unit
    }
    return true
}
