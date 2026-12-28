package dev.droidtop.shell.gamepad

import dev.droidtop.library.settings.ActionItem
import dev.droidtop.library.settings.DesktopCatalogContext
import dev.droidtop.library.settings.AsyncActionItem
import dev.droidtop.library.settings.NestedScreenItem
import dev.droidtop.library.settings.TextBlockItem
import kotlinx.coroutines.runBlocking
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GameCompatibilityMenuTest {
    private val context = DesktopCatalogContext(System.getProperty("java.io.tmpdir"))
    private val candidate = GamingCompatibilityChoice("runner", "Synthetic player", GamingCompatibilityAvailability.INSTALLED,
        selected = true, reason = "A device-specific fact.",
        platformEvidence = GamingCompatibilityEvidence("Supports this console system.", "https://source.example.invalid/"))

    @Test fun platformEvidenceDoesNotClaimGameRating() = runBlocking {
        val screen = gamingCompatibilityMenu("Synthetic game", { listOf(candidate) }, "Run with")
        val groups = screen.groups(context)
        val row = groups.first().items.single() as NestedScreenItem
        assertEquals("Installed · Selected · Platform recommendation", row.subtitle)
        val details = row.inline!!.groups(context)
        assertTrue(details.flatMap { it.items }.filterIsInstance<ActionItem>().all { it.inert })
        assertTrue(details.flatMap { it.items }.filterIsInstance<TextBlockItem>().any { "not this individual game" in it.text })
        assertFalse(groups.any { it.id == "title" })
    }

    @Test fun explicitCheckDoesNotChangeAvailability() = runBlocking {
        var lookups = 0
        val screen = gamingCompatibilityMenu("Synthetic game", { listOf(candidate) }, "Run with", lookupTitle = {
            lookups++
            GamingTitleCompatibility("Playable on tested hardware", "https://title.example.invalid/")
        })
        val initial = screen.groups(context)
        assertEquals(0, lookups)
        val check = initial.flatMap { it.items }.filterIsInstance<AsyncActionItem>().single()
        check.run(context) {}
        val refreshed = screen.groups(context)
        assertEquals(1, lookups)
        assertEquals((initial.first().items.single() as NestedScreenItem).subtitle, (refreshed.first().items.single() as NestedScreenItem).subtitle)
        assertTrue(refreshed.flatMap { it.items }.filterIsInstance<TextBlockItem>().any { it.text == "Playable on tested hardware" })
    }

    @Test fun unknownHasNoFakeRunnerOrAction() = runBlocking {
        val screen = gamingCompatibilityMenu("Unknown", { emptyList() }, "How it runs")
        val groups = screen.groups(context)
        assertTrue(groups.first().items.single() is TextBlockItem)
        assertTrue(groups.flatMap { it.items }.none { it is NestedScreenItem || it is AsyncActionItem })
    }
}
