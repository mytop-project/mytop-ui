package dev.droidtop.shell.gamepad

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** The letter picker replaces the game-list actions in place and starts at the first row. */
class GamingLibraryJumpMenu {
    val focus = mutableIntStateOf(0)
    var pickingLetter by mutableStateOf(false)
        private set

    fun openLetters() {
        pickingLetter = true
        focus.intValue = 0
    }

    fun back(onDismiss: () -> Unit) {
        if (pickingLetter) {
            pickingLetter = false
            focus.intValue = 0
        } else {
            onDismiss()
        }
    }
}
