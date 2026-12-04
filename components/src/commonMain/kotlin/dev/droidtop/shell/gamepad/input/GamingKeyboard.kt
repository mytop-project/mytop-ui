package dev.droidtop.shell.gamepad.input

import androidx.compose.ui.input.key.Key

/** Dedicated keyboard shortcuts and labels for hosts with a physical keyboard. */
object GamingKeyboard {
    private data class Shortcut(val key: Key, val action: GamepadAction, val label: String)

    private val shortcuts = listOf(
        Shortcut(Key.Enter, GamepadAction.A, "Enter"),
        Shortcut(Key.Escape, GamepadAction.B, "Esc"),
        Shortcut(Key.F1, GamepadAction.START, "F1"),
        Shortcut(Key.F2, GamepadAction.R2, "F2"),
        Shortcut(Key.F3, GamepadAction.X, "F3"),
        Shortcut(Key.F4, GamepadAction.Y, "F4"),
        Shortcut(Key.F5, GamepadAction.L2, "F5"),
        Shortcut(Key.F6, GamepadAction.SELECT, "F6"),
        Shortcut(Key.PageUp, GamepadAction.L, "PgUp"),
        Shortcut(Key.PageDown, GamepadAction.R, "PgDn"),
    )
    private val byKey = shortcuts.associateBy(Shortcut::key)
    private val byAction = shortcuts.associateBy(Shortcut::action)

    fun shortcutAction(key: Key): GamepadAction? = byKey[key]?.action

    fun actionFor(key: Key): GamepadAction? = shortcutAction(key)
        ?: if (PadKeyMap.isTextKey(key)) null else PadKeyMap.actionFor(key)

    fun labelFor(action: GamepadAction): String =
        byAction[if (action == GamepadAction.BACK) GamepadAction.B else action]?.label
            ?: directionLabel(action) ?: action.name
}

fun directionLabel(action: GamepadAction): String? = when (action) {
    GamepadAction.UP -> "▲"
    GamepadAction.DOWN -> "▼"
    GamepadAction.LEFT -> "◄"
    GamepadAction.RIGHT -> "►"
    else -> null
}
