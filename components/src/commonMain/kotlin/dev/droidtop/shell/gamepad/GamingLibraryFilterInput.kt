package dev.droidtop.shell.gamepad

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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

/** Cursor and return position for the filter sheet and its nested choices. */
class GamingFilterNavigation<Facet> {
    var index by mutableIntStateOf(0)
    var facet by mutableStateOf<Facet?>(null)
        private set
    private var parentIndex = 0

    fun indexFor(rowCount: Int): Int = index.coerceIn(0, (rowCount - 1).coerceAtLeast(0))

    fun reconcile(rowCount: Int) {
        index = indexFor(rowCount)
    }

    fun open(facet: Facet) {
        parentIndex = index
        this.facet = facet
        index = 0
    }

    fun back(onDismiss: () -> Unit) {
        if (facet == null) {
            onDismiss()
        } else {
            facet = null
            index = parentIndex
        }
    }
}
