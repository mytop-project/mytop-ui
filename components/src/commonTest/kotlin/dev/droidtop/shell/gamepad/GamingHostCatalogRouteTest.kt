package dev.droidtop.shell.gamepad

import dev.droidtop.lib.ui.contract.Answer
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.settings.CatalogLayout
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.shell.gamepad.host.GamingHost
import dev.droidtop.shell.gamepad.host.GamingLibrary
import dev.droidtop.shell.gamepad.host.GamingLauncher
import dev.droidtop.shell.gamepad.host.GamingPlayAction
import dev.droidtop.shell.gamepad.host.GamingPlayState
import dev.droidtop.shell.gamepad.host.GamingSettings
import dev.droidtop.shell.gamepad.host.GamingSettingsPage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertNull
import kotlin.test.assertSame

class GamingHostCatalogRouteTest {
    private val unavailable = Answer.Unavailable("Fixture")
    private val library = object : GamingLibrary {
        override val games = MutableStateFlow<List<LibraryEntry>?>(emptyList())
        override suspend fun rescan() = unavailable
        override suspend fun setFavorite(id: String, favorite: Boolean) = unavailable
        override suspend fun rename(id: String, name: String?) = unavailable
        override suspend fun forget(id: String) = unavailable
    }
    private val launcher = object : GamingLauncher {
        override val running = MutableStateFlow<Set<String>>(emptySet())
        override suspend fun playState(id: String) = GamingPlayState(GamingPlayAction.PLAY, false)
        override suspend fun launch(id: String) = unavailable
        override suspend fun quit(id: String) = unavailable
    }

    @Test
    fun originalHostRetainsLegacyDownloadsAndOtherDestinations() {
        val legacy = object : GamingSettings {
            override suspend fun root() = GamingSettingsPage("Downloads", emptyList())
        }
        val settings = CatalogScreen("settings", "Settings", groups = { emptyList() })
        val host = GamingHost(library, launcher, settingsCatalog = settings, downloads = legacy)
        assertNull(host.downloadsCatalog)
        assertNull(host.catalogFor(GamingSection.DOWNLOADS))
        assertSame(legacy, host.downloads)
        assertSame(settings, host.catalogFor(GamingSection.SETTINGS))
        assertNull(host.catalogFor(GamingSection.HOME))
    }

    @Test
    fun downloadsCatalogWinsWithoutReplacingSettingsOrInventingOtherCatalogs() {
        val dashboard = CatalogScreen(
            "downloads", "Downloads", groups = { emptyList() }, layout = CatalogLayout.DOWNLOADS_DASHBOARD,
        )
        val settings = CatalogScreen("settings", "Settings", groups = { emptyList() })
        val legacy = object : GamingSettings {
            override suspend fun root() = GamingSettingsPage("Downloads", emptyList())
        }
        val host = GamingHost(
            library, launcher, downloadsCatalog = dashboard, settingsCatalog = settings, downloads = legacy,
        )
        assertSame(dashboard, host.catalogFor(GamingSection.DOWNLOADS))
        assertSame(settings, host.catalogFor(GamingSection.SETTINGS))
        assertSame(legacy, host.downloads)
        assertNull(host.catalogFor(GamingSection.PC_GAMES))
    }
}
