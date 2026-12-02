package dev.droidtop.shell.gamepad.input

/**
 * The words a hint uses for pressing confirm (docs/SPEC.md, controller layouts): the confirm button's printed glyph on
 * the active keyboard or controller while focus is shown, and
 * "tap" under touch. No hint spells a button letter itself.
 */
object PressWords {
    /** "press A", "press ✕", or "tap". */
    val confirm: String
        get() = if (PadModality.showsFocus) "press ${GamepadKeyMap.activeLabelFor(GamepadAction.A)}" else "tap"

    /** "press A again" or "tap again": an armed row's second step. */
    val again: String get() = "$confirm again"

    /** [again] to start a sentence. */
    val againSentence: String get() = again.replaceFirstChar { it.uppercaseChar() }
}
