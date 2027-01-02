package dev.droidtop.library.settings

import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class CatalogAvailabilityTest {
    @Test fun unavailableChoicesAndTogglesAreNotActions() {
        val choice = ChoiceItem("time", "Start time", "Enable the schedule first.",
            listOf(ChoiceOption("8", "8:00")), "8", { _, _ -> }, enabled = false)
        val toggle = ToggleItem("toggle", "Toggle", current = false, onToggle = { _, _ -> }, enabled = false)
        assertTrue(choice.isInert)
        assertTrue(toggle.isInert)
        assertFalse(ChoiceItem("choice", "Choice", options = emptyList(), current = null, onSelect = { _, _ -> }).isInert)
    }
}
