package dev.droidtop.shell.gamepad.input

/**
 * The printed glyph of the confirm button on the active keyboard or controller; mytop-ui declares it `expect` for the
 * programs that compile all of it ([PressWords] asks it), and OniiDroid answers from its key map.
 */
fun activeConfirmLabel(): String = GamepadKeyMap.activeLabelFor(GamepadAction.A)
