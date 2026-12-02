package dev.droidtop.shell.gamepad.theme

import dev.droidtop.library.settings.words
import dev.droidtop.shell.gamepad.R

internal fun describeEsDeEntry(item: EsDePrimaryEntry, position: Int, count: Int): String =
    esDePrimaryAnnouncement(
        item,
        words(R.string.gamepad_spoken_position, position, count),
        words(R.string.gamepad_spoken_favourite),
    )
