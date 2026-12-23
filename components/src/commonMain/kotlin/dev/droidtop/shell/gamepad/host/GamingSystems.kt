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

    /** Getting artwork and details for a system's or a list's games in place; null where the host has no scraper. */
    val scraper: GamingRetroScraper? get() = null

    /** The folders ROMs are read from, and the host's way to set them up; null where the host does not say. */
    val romFolders: GamingRomFolders? get() = null

    /**
     * Why [entry] cannot be played now ("No emulator for Sony PlayStation is installed."), with the fix the host offers,
     * or null when it can. Asked before Play, so the screen can offer the fix or the emulator choice instead of a launch
     * that fails. The default answers null: Play goes straight to the launcher.
     */
    suspend fun launchProblem(entry: LibraryEntry): GamingRetroLaunchProblem? = null

    /** Does the fix [launchProblem] offered for [entry] (OniiDroid opens the store page of the system's emulator). */
    suspend fun fixLaunchProblem(entry: LibraryEntry): Answer = Answer.Unavailable("This can't be fixed here.")
}

/** Why a retro game cannot be played: [message] as a person reads it, and [fix] the label of the host's fix, if any. */
data class GamingRetroLaunchProblem(val message: String, val fix: String? = null)

/** Artwork and details for retro games, run by the host as a job; the answer says it started or why not. */
interface GamingRetroScraper {
    /** Every game of [systemId]. */
    suspend fun scrapeSystem(systemId: String): Answer

    /** These games (a collection's members). */
    suspend fun scrapeGames(ids: List<String>): Answer
}

/** Where ROMs are read from. */
interface GamingRomFolders {
    /** The folders read for ROMs and whether each is there; empty where none is set up. */
    suspend fun folders(): List<GamingRomFolder>

    /** Opens the host's own place for adding or changing those folders. */
    suspend fun setUp(): Answer
}

data class GamingRomFolder(val path: String, val present: Boolean)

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

/**
 * One tab of the Retro Games screen: a system's games, or a collection's ([collection] true: All games, Favourites,
 * Last played, or one of the person's own collections), which offers no emulator or BIOS options.
 */
data class GamingRetroSystem(
    val id: String,
    val name: String,
    val games: List<LibraryEntry>,
    val collection: Boolean = false,
)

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

/** Tab ids of the collections the screen makes itself; a person's own collection's tab is [COLLECTION_PREFIX] + its id. */
const val ALL_RETRO_GAMES = "collection:all"
const val FAVOURITE_RETRO_GAMES = "collection:favourites"
const val LAST_PLAYED_RETRO_GAMES = "collection:last-played"
const val COLLECTION_PREFIX = "collection:own:"

/** How many games Last played lists, as OniiDroid's Retro Games does. */
const val LAST_PLAYED_RETRO_LIMIT = 50

/**
 * The Retro Games tabs in OniiDroid's carousel order: All games first, then each system ([gamingRetroSystems]), then
 * Favourites, Last played (most recent first, [LAST_PLAYED_RETRO_LIMIT]) and the person's own [collections] that have
 * a retro game (their retro games only). A collection with no games is left out.
 */
fun gamingRetroTabs(
    games: List<LibraryEntry>,
    systems: GamingSystems,
    collections: List<GamingCollection> = emptyList(),
): List<GamingRetroSystem> {
    val retro = games.filter(systems::isRetro)
    if (retro.isEmpty()) return emptyList()
    val byTitle = compareBy<LibraryEntry> { it.title.lowercase() }
    val favourites = retro.filter { it.favorite }.sortedWith(byTitle)
    val played = retro.filter { it.lastPlayedEpochMs != null }
        .sortedByDescending { it.lastPlayedEpochMs }
        .take(LAST_PLAYED_RETRO_LIMIT)
    val own = collections.mapNotNull { collection ->
        val members = retro.filter { it.id in collection.gameIds }.sortedWith(byTitle)
        if (members.isEmpty()) null else GamingRetroSystem(COLLECTION_PREFIX + collection.id, collection.name, members, collection = true)
    }
    return buildList {
        add(GamingRetroSystem(ALL_RETRO_GAMES, "All games", retro.sortedWith(byTitle), collection = true))
        addAll(gamingRetroSystems(retro, systems))
        if (favourites.isNotEmpty()) add(GamingRetroSystem(FAVOURITE_RETRO_GAMES, "Favourites", favourites, collection = true))
        if (played.isNotEmpty()) add(GamingRetroSystem(LAST_PLAYED_RETRO_GAMES, "Last played", played, collection = true))
        addAll(own)
    }
}
