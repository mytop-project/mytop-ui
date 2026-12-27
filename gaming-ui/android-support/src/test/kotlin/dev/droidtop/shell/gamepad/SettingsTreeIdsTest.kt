package dev.droidtop.shell.gamepad

import org.robolectric.RuntimeEnvironment
import dev.droidtop.library.settings.Words
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * One row id once in the settings tree's root (docs/SPEC.md "One settings tree", mytop-project/tracker#964). A renderer
 * keeps the first of two rows with one id, so a duplicate was silently hidden in Gaming and shown in Mobile: this fails
 * on one instead. The root's own groups, as built on a fresh device; screens `:app` registers are not built here.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsTreeIdsTest {
    @Test
    fun `all settings entry points use the primary contract without a downloads place inside it`() {
        val context = RuntimeEnvironment.getApplication()
        Words.init(context)
        val root = SettingsRoot.screen()
        assertEquals(true, root.settingsHome)
        assertEquals(dev.droidtop.library.settings.SettingsHomePresentation.categoryOrder, root.categoryOrder)
        val places = setOf(dev.droidtop.library.settings.Place.ID_DOWNLOADS, dev.droidtop.library.settings.Place.ID_UPDATES)
        val rows = runBlocking { root.groups(context) }.flatMap { it.allItems }
        assertEquals(emptyList<String>(), rows.filterIsInstance<dev.droidtop.library.settings.NestedScreenItem>()
            .mapNotNull { it.registryId }.filter { it in places })
    }

    @Test
    fun `search omits separate place links even inside indexed pages`() {
        val context = RuntimeEnvironment.getApplication()
        val hidden = dev.droidtop.library.settings.CatalogScreen("updates", "Updates", groups = { emptyList() })
        val allowed = dev.droidtop.library.settings.CatalogScreen("library", "Library", groups = {
            listOf(dev.droidtop.library.settings.CatalogGroup("library", null, listOf(
                dev.droidtop.library.settings.NestedScreenItem("update-link", "Game updates", inline = hidden),
                dev.droidtop.library.settings.ActionItem("game-folders", "Game folders"),
            )))
        })
        val root = dev.droidtop.library.settings.CatalogScreen("root", "Settings", groups = {
            listOf(dev.droidtop.library.settings.CatalogGroup("root", null, listOf(
                dev.droidtop.library.settings.NestedScreenItem("library-link", "Library", inline = allowed),
            )))
        }, settingsHome = true, settingsExcludedScreenIds = setOf("updates"))
        val results = runBlocking { dev.droidtop.library.settings.SettingsSearchIndex.build(context, root) }
        assertEquals(listOf("library-link", "game-folders"), results.map { it.itemId })
    }

    @Test
    fun `search of a merged Mobile setting belongs to its visible root not a duplicate nested screen`() {
        val context = RuntimeEnvironment.getApplication()
        val mobile = dev.droidtop.library.settings.CatalogScreen("mobile", "Mobile mode", merged = true, groups = {
            listOf(dev.droidtop.library.settings.CatalogGroup("mobile", null, listOf(
                dev.droidtop.library.settings.ActionItem("launcher-home", "Home screen"),
            )))
        })
        val root = dev.droidtop.library.settings.CatalogScreen("root", "Settings", groups = {
            listOf(dev.droidtop.library.settings.CatalogGroup("modes", "Modes", listOf(
                dev.droidtop.library.settings.NestedScreenItem("mobile-link", "Mobile", inline = mobile),
            ), category = "Modes"))
        }, settingsHome = true)
        val result = runBlocking { dev.droidtop.library.settings.SettingsSearchIndex.build(context, root) }.single()
        assertEquals("launcher-home", result.itemId)
        assertEquals(root.id, result.target.id)
        assertEquals(emptyList<Pair<String, dev.droidtop.library.settings.CatalogScreen>>(), result.trail)
    }

    @Test
    fun `no two rows of the settings root share an id`() {
        val context = RuntimeEnvironment.getApplication()
        Words.init(context)
        val groups = runBlocking { SettingsRoot.screen().groups(context) }
        val ids = groups.flatMap { group -> group.allItems.map { it.id } }
        assertEquals(emptyList<String>(), ids.groupBy { it }.filterValues { it.size > 1 }.keys.toList())
    }
}
