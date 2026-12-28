package dev.droidtop.shell.gamepad

import dev.droidtop.library.settings.SettingsHomePresentation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertNull

class SettingsHomePresentationTest {
    @Test fun groupsOnlyPresentCategories() {
        val visible = listOf("Modes", "Library", "Appearance", "Controls", "System")
        assertEquals(listOf("Games & accounts", null, "Experience", null, "Device"),
            visible.indices.map { SettingsHomePresentation.sectionAbove(visible, it) })
        assertNull(SettingsHomePresentation.sectionAbove(visible, 99))
    }
    @Test fun unknownHostCategoryIsNotDroppedOrMistakenForAnother() {
        val visible = listOf("System", "Enterprise controls", "Host services")
        assertEquals(listOf("Device", "More settings", null),
            visible.indices.map { SettingsHomePresentation.sectionAbove(visible, it) })
    }
    @Test fun parentsAreTruthfulAndDoNotRepeatTheCurrentPage() {
        assertEquals("Settings", SettingsHomePresentation.breadcrumb("Settings", "Library", emptyList(), "Library"))
        assertEquals("Settings › Library", SettingsHomePresentation.breadcrumb("Settings", "Library", listOf("Library"), "Game folders"))
        assertEquals("Settings › Library › Game folders", SettingsHomePresentation.breadcrumb("Settings", "Library", listOf("Game folders"), "Folder details"))
    }
    @Test fun centralAccountsAndPermissionsAreDistinctSettingsDestinations() {
        val order = SettingsHomePresentation.categoryOrder
        assertTrue(order.indexOf("Accounts & Credentials") < order.indexOf("Permissions"))
        assertEquals("Games & accounts", SettingsHomePresentation.section("Accounts & Credentials"))
        assertEquals("Privacy & access", SettingsHomePresentation.section("Permissions"))
    }

}
