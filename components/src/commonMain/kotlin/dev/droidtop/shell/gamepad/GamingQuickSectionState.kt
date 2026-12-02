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

    private var requestId = 0
    private var requestedSection: QuickSection? = null
    private var pendingSection: QuickSection? = null

    fun preview(section: QuickSection?) {
        preview = section
    }

    fun select(section: QuickSection) {
        pendingSection = null
        show(section)
    }

    private fun show(section: QuickSection) {
        preview = null
        selected = section
    }

    fun step(sections: List<QuickSection>, direction: Int): Boolean {
        val next = stepQuickSection(sections, selected, direction)
        val changed = next != selected
        select(next)
        return changed
    }

    fun reconcile(
        sections: List<QuickSection>,
        preferred: QuickSection,
        requested: QuickSection? = null,
        requestId: Int = 0,
    ) {
        if (requested != requestedSection || requestId != this.requestId) {
            this.requestId = requestId
            requestedSection = requested
            pendingSection = requested
        }
        pendingSection?.takeIf { it in sections }?.let {
            select(it)
            return
        }
        if (preview?.let { it !in sections } == true) preview = null
        if (selected !in sections) {
            show(sections.firstOrNull { it == preferred } ?: sections.firstOrNull() ?: preferred)
        }
    }
}
