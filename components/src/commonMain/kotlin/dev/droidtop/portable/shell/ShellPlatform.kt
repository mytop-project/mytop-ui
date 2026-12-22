package dev.droidtop.shell.gamepad.input

/**
 * What the shell asks the platform that no common code can answer (tracker #1002, Design A, step A3). Each is `expect`
 * here and answered by the program: a program that compiles `shell/` as plain Android source (OniiDroid) defines the
 * function itself in its own module, the way it defines `CatalogContext`.
 */

/** The printed glyph of the confirm button on the active keyboard or controller ("A", "✕"); [PressWords] asks it. */
expect fun activeConfirmLabel(): String

/** The window this composition is drawn in, as an opaque token (Android: the root view); null where there is none. */
@androidx.compose.runtime.Composable
expect fun rememberHostWindowToken(): Any?

/** The width of the program's window in dp (Android: the configuration's screen width). */
@androidx.compose.runtime.Composable
expect fun hostScreenWidthDp(): Int

/**
 * Called inside a dialog or popup: the pad belongs to that dialog while it shows (Android: the input pipeline's front,
 * `PadGate`). [dev.droidtop.shell.gamepad.MenuPanel] and the shell's dialogs call it.
 */
@androidx.compose.runtime.Composable
expect fun GatePadInThisDialog()

/** The printed name of [action]'s button on the active keyboard or controller, for a hint pill ("A", "L1"). */
expect fun activeHintLabel(action: GamepadAction): String
