package dev.droidtop.shell.gamepad.pc

/** A missing file takes priority over an update; unknown install state is never called installed. */
fun gamingLibraryFacts(missing: Boolean, installed: Boolean?, updateAvailable: Boolean, favorite: Boolean): String = buildList {
    if (missing) {
        add("Files missing")
    } else if (updateAvailable && installed != false) {
        add("Update available")
    } else if (installed != null) {
        add(if (installed) "Installed" else "Not installed")
    }
    if (favorite) add("Favourite")
}.joinToString(" · ")
