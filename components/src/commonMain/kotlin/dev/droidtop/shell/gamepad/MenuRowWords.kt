package dev.droidtop.shell.gamepad

/**
 * What a [MenuRow] says to a screen reader: a switch's two states and the two adjust arrows of a value row, in the
 * program's language. The program answers [menuRowWords] (OniiDroid from its string resources; the native programs in
 * English until they carry translations).
 */
data class MenuRowWords(val on: String, val off: String, val decrease: String, val increase: String) {
    companion object {
        /** The English words for a row titled [title]. */
        fun english(title: String): MenuRowWords =
            MenuRowWords(on = "On", off = "Off", decrease = "Decrease $title", increase = "Increase $title")
    }
}
