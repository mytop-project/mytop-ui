package dev.droidtop.shell.gamepad.input

import androidx.compose.runtime.compositionLocalOf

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
