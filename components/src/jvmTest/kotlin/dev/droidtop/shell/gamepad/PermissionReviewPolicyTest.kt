package dev.droidtop.shell.gamepad

import dev.droidtop.library.settings.ChoiceItem
import dev.droidtop.library.settings.ChoiceOption
import dev.droidtop.library.settings.DesktopCatalogContext
import dev.droidtop.library.settings.PermissionReviewPresentation
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PermissionReviewPolicyTest {
    @Test fun movingOverConsentCannotWriteButOrdinaryChoicesKeepTheirBehavior() {
        val context = DesktopCatalogContext("/synthetic")
        val options = listOf(ChoiceOption("A", "Allowed"), ChoiceOption("B", "Blocked"))
        var writes = 0
        val permission = ChoiceItem("p", "Permission", options = options, current = "B",
            permissionReview = PermissionReviewPresentation("Blocked", null, "Saved choice"),
            onSelect = { _, _ -> writes++ })
        assertFalse(adjustCatalogItem(context, permission, 1))
        assertFalse(adjustCatalogItem(context, permission, -1))
        assertEquals(0, writes)
        val ordinary = ChoiceItem("o", "Ordinary", options = options, current = "B", onSelect = { _, _ -> writes++ })
        assertTrue(adjustCatalogItem(context, ordinary, 1))
        assertEquals(1, writes)
    }
}
