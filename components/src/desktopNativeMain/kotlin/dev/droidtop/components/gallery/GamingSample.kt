package dev.droidtop.components.gallery

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import dev.droidtop.lib.ui.contract.Answer
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import dev.droidtop.shell.gamepad.GamingModeShell
import dev.droidtop.shell.gamepad.GamingSection
import dev.droidtop.shell.gamepad.ShellWindow
import dev.droidtop.shell.gamepad.host.GamingHost
import dev.droidtop.shell.gamepad.host.GamingLauncher
import dev.droidtop.shell.gamepad.GamingNetwork
import dev.droidtop.shell.gamepad.GamingStatus
import dev.droidtop.shell.gamepad.host.GamingChoice
import dev.droidtop.shell.gamepad.host.GamingDeviceStatus
import dev.droidtop.shell.gamepad.host.GamingLibrary
import dev.droidtop.shell.gamepad.host.GamingSettingAction
import dev.droidtop.shell.gamepad.host.GamingSettingNote
import dev.droidtop.shell.gamepad.host.GamingSettingPageLink
import dev.droidtop.shell.gamepad.host.GamingSettings
import dev.droidtop.shell.gamepad.host.GamingSettingsPage
import dev.droidtop.shell.gamepad.host.GamingSlider
import dev.droidtop.shell.gamepad.host.GamingToggle
import dev.droidtop.shell.gamepad.host.GamingPlayAction
import dev.droidtop.shell.gamepad.host.GamingPlayState
import dev.droidtop.shell.gamepad.input.PadModality
import kotlinx.coroutines.flow.MutableStateFlow

private const val SAMPLE_NOW = 1_796_000_000_000L
private const val DAY = 24L * 60 * 60 * 1000

/** The whole shared shell over a made-up library: what CI screenshots to show Gaming Mode runs with nothing but a host. */
@Composable
internal fun GamingSample(menuOpen: Boolean, gameOpen: Boolean, pcGames: Boolean, quickOpen: Boolean, settings: Boolean) {
    LaunchedEffect(Unit) { PadModality.padDriving() }
    val host = remember { GamingHost(SampleLibrary(), SampleLauncher, settings = SampleSettings, device = SampleDevice, homeFeed = SampleFeed) }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        GamingModeShell(
            host = host,
            window = ShellWindow(maxWidth.value.toInt(), maxHeight.value.toInt(), padPresent = true),
            now = { SAMPLE_NOW },
            menuOpenAtStart = menuOpen,
            quickOpenAtStart = quickOpen,
            openGameAtStart = "sample-0".takeIf { gameOpen },
            sectionAtStart = when {
                settings -> GamingSection.SETTINGS
                pcGames -> GamingSection.PC_GAMES
                else -> GamingSection.HOME
            },
        )
    }
}

private class SampleLibrary : GamingLibrary {
    override val games = MutableStateFlow<List<LibraryEntry>?>(
        listOf(
            "Sample Quest", "Orbit Racer", "Harbor Town", "Night Circuit", "Paper Kingdom", "Deep Signal",
            "Moss and Stone", "Last Lantern",
        ).mapIndexed { index, title ->
            LibraryEntry(
                id = "sample-$index",
                title = title,
                kind = LibraryEntryKind.WINE_PROFILE,
                lastPlayedEpochMs = SAMPLE_NOW - index * DAY,
                playtimeSeconds = (8 - index) * 3600L,
                playCount = if (index < 5) 9 - index else 0,
                favorite = index == 1,
            )
        },
    )

    override suspend fun rescan(): Answer = Answer.Ok()
    override suspend fun setFavorite(id: String, favorite: Boolean): Answer = Answer.Ok()
    override suspend fun rename(id: String, name: String?): Answer = Answer.Ok()
    override suspend fun forget(id: String): Answer = Answer.Ok()
}

private object SampleLauncher : GamingLauncher {
    override val running = MutableStateFlow(emptySet<String>())
    override suspend fun playState(id: String) = GamingPlayState(GamingPlayAction.PLAY, ready = true)
    override suspend fun launch(id: String): Answer = Answer.Unavailable("This is a sample library.")
    override suspend fun quit(id: String): Answer = Answer.Ok()
}

private object SampleSettings : GamingSettings {
    private var music = true
    private var volume = 7
    private var scale = "normal"

    override suspend fun root(): GamingSettingsPage = GamingSettingsPage(
        "Settings",
        listOf(
            GamingSettingNote("hint", "Changes apply as soon as you make them."),
            GamingToggle("music", "Menu music", music, { music = it }, "Plays while you browse"),
            GamingSlider("volume", "Volume", 0, 10, volume, { volume = it }),
            GamingChoice(
                "scale", "Text size", listOf("small" to "Small", "normal" to "Normal", "large" to "Large"), scale,
                { scale = it },
            ),
            GamingSettingPageLink("sources", "Game sources", {
                GamingSettingsPage("Game sources", listOf(GamingSettingNote("none", "No sources are set up.")))
            }),
            GamingSettingAction("rescan", "Check for new games", { "Checked." }, confirm = "Check now?"),
        ),
    )
}

private object SampleDevice : GamingDeviceStatus {
    @Composable
    override fun status() = GamingStatus(GamingNetwork.WIFI, true, 3, 76, false)

    @Composable
    override fun clock() = "21:05"
}

private object SampleFeed : dev.droidtop.shell.gamepad.host.GamingHomeFeed {
    override val news = kotlinx.coroutines.flow.MutableStateFlow(
        listOf(
            dev.droidtop.shell.gamepad.pc.GamingHomeStripCard("added:pc:1", "3 games added to PC Games", "Added today"),
            dev.droidtop.shell.gamepad.pc.GamingHomeStripCard("added:pc:2", "Launch fixture", "Added 2 days ago"),
        ),
    )
    override val downloads = kotlinx.coroutines.flow.MutableStateFlow(
        emptyList<dev.droidtop.shell.gamepad.pc.GamingHomeStripCard>(),
    )
}
