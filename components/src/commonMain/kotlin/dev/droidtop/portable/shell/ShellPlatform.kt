package dev.droidtop.shell.gamepad.input

/**
 * What the shell asks the platform that no common code can answer (tracker #1002, Design A, step A3). Each is `expect`
 * here and answered by the program: a program that compiles `shell/` as plain Android source (OniiDroid) defines the
 * function itself in its own module, the way it defines `CatalogContext`.
 */

/** The printed glyph of the confirm button on the active keyboard or controller ("A", "✕"); [PressWords] asks it. */
expect fun activeConfirmLabel(): String
