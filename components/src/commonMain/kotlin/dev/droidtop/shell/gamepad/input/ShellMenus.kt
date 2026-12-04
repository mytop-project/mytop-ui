package dev.droidtop.shell.gamepad.input

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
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

/** Handle shell shortcuts after the focused control had a chance to consume the press. */
fun Modifier.gamingShellShortcuts(
    menus: ShellMenus,
    shoulderStrips: ShoulderStripRegistry,
    detailOpen: Boolean,
    enabled: Boolean = true,
    quickAvailable: Boolean = true,
): Modifier = onPad { press ->
    if (!enabled) return@onPad false
    when (press.action) {
        GamepadAction.L, GamepadAction.R -> shoulderStrips.handle(press.action, detailOpen = detailOpen)
        else -> menus.handle(press.action, quickAvailable = quickAvailable)
    }
}

/** Compose the one menu that owns the shell overlay slot. */
@Composable
fun GamingShellMenuOverlays(
    menus: ShellMenuState,
    quickAvailable: Boolean = true,
    onQuickDismissed: () -> Unit = {},
    mainMenu: @Composable (() -> Unit) -> Unit,
    quickMenu: @Composable (QuickSection?, Int, () -> Unit) -> Unit,
) {
    when {
        menus.leftOpen -> mainMenu { menus.leftOpen = false }
        quickAvailable && menus.quickOpen -> quickMenu(menus.quickStart, menus.quickRequestId) {
            menus.quickOpen = false
            onQuickDismissed()
        }
    }
}
