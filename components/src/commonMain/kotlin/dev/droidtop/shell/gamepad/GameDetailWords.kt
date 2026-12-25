package dev.droidtop.shell.gamepad

/** Compact, input-neutral words for a game's editable facts and launch status. */
internal data class GameDetailWords(val savesOnExit: String, val runningUnknown: String) {
    companion object {
        fun english() = GameDetailWords(
            savesOnExit = "Changes save when you leave the field.",
            runningUnknown = "Couldn't check whether this game is running.",
        )
    }
}
