package dev.droidtop.shell.gamepad

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Selection and temporary rail preview for an open Quick Menu. */
class GamingQuickSectionState(initial: QuickSection) {
    var selected by mutableStateOf(initial)
        private set
    var preview by mutableStateOf<QuickSection?>(null)
        private set

    fun preview(section: QuickSection?) {
        preview = section
    }

    fun select(section: QuickSection) {
        preview = null
        selected = section
    }

    fun step(sections: List<QuickSection>, direction: Int): Boolean {
        val next = stepQuickSection(sections, selected, direction)
        val changed = next != selected
        select(next)
        return changed
    }

    fun reconcile(sections: List<QuickSection>, preferred: QuickSection) {
        if (preview?.let { it !in sections } == true) preview = null
        if (selected !in sections) {
            select(sections.firstOrNull { it == preferred } ?: sections.firstOrNull() ?: preferred)
        }
    }
}
