package dev.droidtop.shell.gamepad

import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import dev.droidtop.shell.gamepad.host.GamingBiosFile
import dev.droidtop.shell.gamepad.host.GamingBiosState
import dev.droidtop.shell.gamepad.host.GamingEmulator
import dev.droidtop.shell.gamepad.host.GamingSystemBios
import dev.droidtop.shell.gamepad.host.GamingSystemEmulators
import dev.droidtop.shell.gamepad.host.GamingSystems
import dev.droidtop.shell.gamepad.host.gamingRetroSystems
import dev.droidtop.shell.gamepad.pc.biosSummary
import dev.droidtop.shell.gamepad.pc.emulatorDetail
import dev.droidtop.shell.gamepad.pc.emulatorSummary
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
