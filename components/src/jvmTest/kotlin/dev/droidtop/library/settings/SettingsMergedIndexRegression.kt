package dev.droidtop.library.settings
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
class SettingsMergedIndexRegression {
    @Test fun failedMergedSectionDoesNotEraseHealthySettings() = runBlocking {
        val failed = CatalogScreen(id="failed", title="Failed", merged=true, groups={ error("offline source") })
        val good = CatalogScreen(id="good", title="Good", merged=true, groups={ listOf(CatalogGroup("good-group", null, listOf(ActionItem("good-item","Good choice")))) })
        val root = CatalogScreen(id="settings", title="Settings", settingsHome=true, groups={
            listOf(CatalogGroup("root-group",null,listOf(ActionItem("root-item","Root choice"),
                NestedScreenItem("failed-link","Failed",inline=failed),
                NestedScreenItem("good-link","Good",inline=good))))
        })
        val results = SettingsSearchIndex.build(DesktopCatalogContext("/synthetic"), root, log={ })
        assertEquals(setOf("root-item","good-item"),results.map{it.itemId}.toSet())
        assertTrue(results.all { it.target === root && it.trail.isEmpty() })
    }
    @Test fun excludedMergedPlaceIsNeverLoadedOrIndexed() = runBlocking {
        var loaded = false
        val download = CatalogScreen(id="downloads", title="Downloads", merged=true, groups={
            loaded = true
            listOf(CatalogGroup("download-group", null, listOf(ActionItem("download-item","Download job"))))
        })
        val root = CatalogScreen(id="settings", title="Settings", settingsHome=true,
            settingsExcludedScreenIds=setOf("downloads"), groups={
                listOf(CatalogGroup("root-group",null,listOf(ActionItem("root-item","Root choice"),
                    NestedScreenItem("download-link","Downloads",inline=download))))
            })
        val results = SettingsSearchIndex.build(DesktopCatalogContext("/synthetic"), root, log={ })
        assertEquals(listOf("root-item"),results.map{it.itemId})
        assertTrue(!loaded)
    }
}
