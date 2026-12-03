package dev.droidtop.shell.gamepad.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import dev.droidtop.shell.gamepad.QuickSection
import dev.droidtop.shell.gamepad.ShoulderStripRegistry

/** The main menu and Quick Menu cannot cover the shell at the same time. */
@Stable
class ShellMenuState {
    private sealed interface Menu {
        data object Left : Menu
        data class Quick(val section: QuickSection?, val requestId: Int) : Menu
    }

    private var open by mutableStateOf<Menu?>(null)
    private var nextRequestId = 0
    val quickRequestId: Int get() = (open as? Menu.Quick)?.requestId ?: 0
    val quickStart: QuickSection? get() = (open as? Menu.Quick)?.section

    var leftOpen: Boolean
        get() = open == Menu.Left
        set(value) {
            if (value) open = Menu.Left
            else if (leftOpen) open = null
        }

    var quickOpen: Boolean
        get() = open is Menu.Quick
        set(value) {
            if (value) {
                if (!quickOpen) openQuick()
            } else if (quickOpen) open = null
        }

    /** Select the section in the same state change that opens the panel. */
    fun openQuick(section: QuickSection? = null) {
        open = Menu.Quick(section, if (section == null) 0 else ++nextRequestId)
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

/** Default shell shortcuts once the host has applied its input and overlay guards. */
fun ShellMenus.handleShellShortcut(
    action: GamepadAction,
    shoulderStrips: ShoulderStripRegistry,
    detailOpen: Boolean,
    quickAvailable: Boolean = true,
): Boolean = when (action) {
    GamepadAction.L, GamepadAction.R -> shoulderStrips.handle(action, detailOpen = detailOpen)
    else -> handle(action, quickAvailable = quickAvailable)
}

/** Mount the Quick Menu for the active request, with a single route back to the shell. */
@Composable
fun GamingQuickMenuOverlay(
    menus: ShellMenuState,
    available: Boolean = true,
    onDismissed: () -> Unit = {},
    content: @Composable (QuickSection?, Int, () -> Unit) -> Unit,
) {
    if (!available || !menus.quickOpen) return
    content(menus.quickStart, menus.quickRequestId) {
        menus.quickOpen = false
        onDismissed()
    }
}

/** Mount the main menu while it owns the shell's active menu slot. */
@Composable
fun GamingMainMenuOverlay(
    menus: ShellMenuState,
    content: @Composable (() -> Unit) -> Unit,
) {
    if (menus.leftOpen) content { menus.leftOpen = false }
}
