package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.GameNaming

/** Ordinary whole-game versions share links; multipart folders retain their own exact link. */
internal fun sourceLinkIds(selectedId: String, selectedPath: String?, siblings: List<Pair<String, String>>): List<String> {
    val folders = (listOfNotNull(selectedPath?.let { selectedId to it }) + siblings).distinctBy { it.first }
    if (folders.any { GameNaming.derive(it.second).segment != null }) return listOf(selectedId)
    return folders.map { it.first }.ifEmpty { listOf(selectedId) }
}
