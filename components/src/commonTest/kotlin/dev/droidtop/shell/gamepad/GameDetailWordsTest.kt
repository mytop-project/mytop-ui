package dev.droidtop.shell.gamepad

import kotlin.test.Test
import kotlin.test.assertEquals

class GameDetailWordsTest {
    @Test fun nativeFallbackDescribesTheActionWithoutAKeyboardSpecificKey() {
        val words = GameDetailWords.english()
        assertEquals("Changes save when you leave the field.", words.savesOnExit)
        assertEquals("Couldn't check whether this game is running.", words.runningUnknown)
    }
}
