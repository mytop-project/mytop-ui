package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.LibraryEntry

/** Display only facts carried by the shared library entry, never infer a store or a local resume capability. */
fun gamingLibraryEntryFacts(entry: LibraryEntry): String =
    gamingLibraryFacts(entry.missing, entry.pcInfo?.installed, entry.availableUpdate != null, entry.favorite)
