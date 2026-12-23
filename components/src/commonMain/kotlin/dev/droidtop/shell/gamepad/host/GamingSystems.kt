package dev.droidtop.shell.gamepad.host

import dev.droidtop.lib.ui.contract.Answer
import dev.droidtop.library.LibraryEntry

/**
 * Retro Games (API.md "Retro Games", mytop-project/tracker#1002 Design B): which games are console, handheld, arcade or
 * home-computer games, and what each system needs to run them. A host that gives [GamingHost.systems] gets the Retro
 * Games section, drawn by the shared screen, and PC Games then leaves those games out. The games themselves are the
 * library's ([GamingLibrary.games]); a retro game names its system in [LibraryEntry.systemId].
 */
interface GamingSystems {
    /**
     * Whether [entry] is a retro game: its system is a console, handheld, arcade or computer-emulator system (the
     * platforms database's), not a PC store or a PC engine. The same rule as OniiDroid's PC library split.
     */
    fun isRetro(entry: LibraryEntry): Boolean

    /**
     * The name a person reads for [systemId] ("Sony PlayStation"); the id itself where the host knows none. Read while
     * the screen draws, so a host may answer from Compose state that fills in later.
     */
    fun systemName(systemId: String): String = systemId

    /** The ways to run each system's games; null where the host offers no choice. */
    val emulators: GamingEmulators? get() = null

    /** What firmware each system needs and what is missing; null where the host does not check it. */
    val bios: GamingBios? get() = null
}

/** The emulators a system's games can run with, and the person's choice for the whole system. */
interface GamingEmulators {
    /** [systemId]'s choices, best first; null when the host knows no way to run it. */
    suspend fun forSystem(systemId: String): GamingSystemEmulators?

    /** Runs [systemId]'s games with [emulatorId] from now on; null goes back to the host's default. */
    suspend fun choose(systemId: String, emulatorId: String?): Answer
}

/**
 * One system's emulators: [chosen] is what runs its games now (null: nothing can), [chosenByPerson] whether that is
 * the person's own choice rather than the default, [ready] whether it is installed and has what it needs.
 */
data class GamingSystemEmulators(
    val systemId: String,
    val chosen: String?,
    val chosenByPerson: Boolean,
    val ready: Boolean,
    val choices: List<GamingEmulator>,
)

/**
 * One way to run a system: [installed] whether it is on this machine, [isDefault] whether the host picks it when the
 * person has not, and [installHint] what to install when it is not (the words a screen shows; null: nothing to say).
 */
data class GamingEmulator(
    val id: String,
    val name: String,
    val installed: Boolean,
    val isDefault: Boolean = false,
    val installHint: String? = null,
)

/** Firmware (BIOS) a system needs, as the host finds it on disk. */
interface GamingBios {
    /** What [systemId] needs; null when it needs nothing the host knows of. */
    suspend fun forSystem(systemId: String): GamingSystemBios?

    /** The folders looked in, and whether each is there; empty where the host does not say. */
    suspend fun searchFolders(): List<GamingBiosFolder> = emptyList()
}

data class GamingBiosFolder(val path: String, val present: Boolean)

/** One system's firmware: [ready] when every file it needs is there and right. */
data class GamingSystemBios(val systemId: String, val name: String, val ready: Boolean, val files: List<GamingBiosFile>)

/** One firmware file: its name in the BIOS folder, what was found, and where (null: not found). */
data class GamingBiosFile(val file: String, val state: GamingBiosState, val found: String? = null)

enum class GamingBiosState(val label: String) {
    OK("Found"),
    MISSING("Missing"),
    WRONG_CHECKSUM("Wrong file"),
    UNCHECKED("Found, not checked"),
}

/** One system's games for the Retro Games screen. */
data class GamingRetroSystem(val id: String, val name: String, val games: List<LibraryEntry>)

/**
 * [games]' retro games grouped by system, systems by name and games by title, both ignoring case. A retro game with
 * no system is listed under "Other".
 */
fun gamingRetroSystems(games: List<LibraryEntry>, systems: GamingSystems): List<GamingRetroSystem> =
    games.filter(systems::isRetro)
        .groupBy { it.systemId?.takeIf(String::isNotBlank) ?: OTHER_SYSTEM }
        .map { (id, list) ->
            GamingRetroSystem(
                id = id,
                name = if (id == OTHER_SYSTEM) "Other" else systems.systemName(id),
                games = list.sortedBy { it.title.lowercase() },
            )
        }
        .sortedBy { it.name.lowercase() }

/** The group of retro games that name no system. */
const val OTHER_SYSTEM = ""
