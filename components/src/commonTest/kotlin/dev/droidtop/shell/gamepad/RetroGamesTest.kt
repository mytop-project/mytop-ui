package dev.droidtop.shell.gamepad

import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import dev.droidtop.shell.gamepad.host.GamingBiosFile
import dev.droidtop.shell.gamepad.host.GamingBiosState
import dev.droidtop.shell.gamepad.host.GamingEmulator
import dev.droidtop.shell.gamepad.host.GamingSystemBios
import dev.droidtop.shell.gamepad.host.GamingSystemEmulators
import dev.droidtop.shell.gamepad.host.GamingSystems
import dev.droidtop.shell.gamepad.host.GamingCollection
import dev.droidtop.shell.gamepad.host.gamingRetroSystems
import dev.droidtop.shell.gamepad.host.gamingRetroTabs
import dev.droidtop.shell.gamepad.pc.biosSummary
import dev.droidtop.shell.gamepad.pc.emulatorDetail
import dev.droidtop.shell.gamepad.pc.emulatorSummary
import dev.droidtop.shell.gamepad.pc.retroSelectedRow
import kotlin.test.Test
import kotlin.test.assertEquals

class RetroGamesTest {
    private fun game(id: String, title: String, system: String?) =
        LibraryEntry(id = id, title = title, kind = LibraryEntryKind.entries.first(), systemId = system)

    private val systems = object : GamingSystems {
        override fun isRetro(entry: LibraryEntry) = entry.id.startsWith("rom:")
        override fun systemName(systemId: String) = mapOf("snes" to "Super Nintendo", "psx" to "PlayStation")[systemId] ?: systemId
    }

    @Test
    fun unavailableRowsAreNotRetroOptionsCursorStops() {
        assertEquals(null, retroSelectedRow(emptyList(), 0))
        assertEquals(1, retroSelectedRow(listOf(1, 3), 0))
        assertEquals(3, retroSelectedRow(listOf(1, 3), 2))
        assertEquals(3, retroSelectedRow(listOf(1, 3), 3))
        assertEquals(3, retroSelectedRow(listOf(1, 3), 4))
        // Loading an earlier row should not steal the current action.
        assertEquals(3, retroSelectedRow(listOf(0, 1, 3), 3))
    }

    @Test
    fun retroGamesAreGroupedBySystemByNameAndPcGamesAreLeftOut() {
        val groups = gamingRetroSystems(
            listOf(
                game("rom:1", "zelda", "snes"),
                game("rom:2", "Chrono", "snes"),
                game("rom:3", "Crash", "psx"),
                game("rom:4", "Loose", null),
                game("steam:1", "Portal", "snes"),
            ),
            systems,
        )
        assertEquals(listOf("Other", "PlayStation", "Super Nintendo"), groups.map { it.name })
        assertEquals(listOf("Chrono", "zelda"), groups.last().games.map { it.title })
    }

    @Test
    fun allGamesLeadsThenSystemsThenTheCollectionsWithRetroGames() {
        val games = listOf(
            game("rom:1", "zelda", "snes").copy(favorite = true, lastPlayedEpochMs = 10),
            game("rom:2", "Chrono", "snes").copy(lastPlayedEpochMs = 20),
            game("rom:3", "Crash", "psx"),
            game("steam:1", "Portal", "snes").copy(favorite = true),
        )
        val tabs = gamingRetroTabs(
            games,
            systems,
            listOf(GamingCollection("c1", "Couch", setOf("rom:3", "steam:1")), GamingCollection("c2", "PC only", setOf("steam:1"))),
        )
        assertEquals(listOf("All games", "PlayStation", "Super Nintendo", "Favourites", "Last played", "Couch"), tabs.map { it.name })
        assertEquals(listOf("Chrono", "Crash", "zelda"), tabs.first().games.map { it.title })
        assertEquals(listOf("Chrono", "zelda"), tabs[4].games.map { it.title })
        assertEquals(listOf("Crash"), tabs.last().games.map { it.title })
        assertEquals(listOf(true, false, false, true, true, true), tabs.map { it.collection })
        assertEquals(emptyList(), gamingRetroTabs(listOf(game("steam:1", "Portal", null)), systems))
    }

    @Test
    fun theOptionRowsSayWhatRunsAndWhatIsMissing() {
        val choices = listOf(
            GamingEmulator("libretro:snes9x", "Snes9x", installed = true, isDefault = true),
            GamingEmulator("standalone:bsnes", "bsnes", installed = false, installHint = "Install bsnes"),
        )
        val default = GamingSystemEmulators("snes", "libretro:snes9x", chosenByPerson = false, ready = true, choices = choices)
        assertEquals("Snes9x", emulatorSummary(default))
        assertEquals("The default", emulatorDetail(default))
        val mine = default.copy(chosen = "standalone:bsnes", chosenByPerson = true, ready = false)
        assertEquals("Your choice, not ready: Install bsnes", emulatorDetail(mine))
        assertEquals("None installed", emulatorSummary(default.copy(chosen = null)))
        assertEquals("None known", emulatorSummary(null))

        val bios = GamingSystemBios(
            "psx", "PlayStation", ready = false,
            files = listOf(
                GamingBiosFile("scph5501.bin", GamingBiosState.OK, "/bios/scph5501.bin"),
                GamingBiosFile("scph1001.bin", GamingBiosState.MISSING),
                GamingBiosFile("scph7001.bin", GamingBiosState.WRONG_CHECKSUM, "/bios/scph7001.bin"),
            ),
        )
        assertEquals("2 of 3 missing or wrong", biosSummary(bios))
        assertEquals("Ready", biosSummary(bios.copy(ready = true)))
        assertEquals("Not needed", biosSummary(null))
    }
}
