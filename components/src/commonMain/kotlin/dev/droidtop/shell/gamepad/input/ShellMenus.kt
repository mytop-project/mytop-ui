package dev.droidtop.shell.gamepad.input

import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.droidtop.shell.gamepad.QuickSection

/** The main menu and Quick Menu cannot cover the shell at the same time. */
@Stable
class ShellMenuState {
    private enum class Menu { LEFT, QUICK }

    private var open by mutableStateOf<Menu?>(null)
    var quickStart by mutableStateOf<QuickSection?>(null)

    var leftOpen: Boolean
        get() = open == Menu.LEFT
        set(value) {
            if (value) {
                if (quickOpen) quickStart = null
                open = Menu.LEFT
            } else if (leftOpen) open = null
        }

    var quickOpen: Boolean
        get() = open == Menu.QUICK
        set(value) {
            if (value) {
                open = Menu.QUICK
            } else if (quickOpen) {
                open = null
                quickStart = null
            }
        }
}

/** The host actions for Gaming Mode's main menu and Quick Menu. */
class ShellMenus(val openLeft: () -> Unit, val openQuick: () -> Unit) {
    fun handle(action: GamepadAction, quickAvailable: Boolean = true): Boolean {
        when (action) {
            GamepadAction.START -> openLeft()
            GamepadAction.R2 -> if (quickAvailable) openQuick() else return false
            else -> return false
        }
        return true
    }
}

val LocalShellMenus = compositionLocalOf<ShellMenus?> { null }
