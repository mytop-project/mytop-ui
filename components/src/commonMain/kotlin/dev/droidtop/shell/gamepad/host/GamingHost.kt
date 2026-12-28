package dev.droidtop.shell.gamepad.host

import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.shell.gamepad.GamingStatus
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import dev.droidtop.lib.ui.contract.Answer
import dev.droidtop.library.LibraryEntry
import dev.droidtop.shell.gamepad.GamingSection
import dev.droidtop.shell.gamepad.pc.GamingPageFact
import kotlinx.coroutines.flow.StateFlow

/**
 * What Gaming Mode asks of the program it runs in (gaming-ui/HOST.md). The screens hold UI code only: everything
 * about games, launching and the machine goes through these calls, so a program that answers them gets the whole
 * UI. Droidtop answers with its Android library, Pythia with its backend.
 *
 * A call that changes something answers an [Answer]: ok, or why not, in words a screen can show.
 */
/** The device facts the status cluster draws. Both read what is true now and recompose as it changes. */
interface GamingDeviceStatus {
    @Composable fun status(): GamingStatus?

    /** The time as the person reads it ("21:05"). */
    @Composable fun clock(): String
}

class GamingHost(
    val library: GamingLibrary,
    val launcher: GamingLauncher,
    /** Null where the host keeps no collections; the screens then offer none. */
    val collections: GamingCollections? = null,
    /** Draws a game's pictures; null where there are none, and every card carries its name instead. */
    val artwork: GamingArtwork? = null,
    /** The places the left menu offers, in order. */
    val sections: List<GamingSection> = listOf(
        GamingSection.HOME, GamingSection.PC_GAMES, GamingSection.GAMES, GamingSection.SETTINGS,
    ),
    /** What a game's page says about it beyond the library's record; null where there is no more to say. */
    val details: GamingGameDetails? = null,
    /** What Settings shows; null where the host draws its own, and the shell leaves the section to its page slot. */
    val settings: GamingSettings? = null,
    /**
     * Settings as a catalog (API.md "Settings catalog"), drawn by the shared renderer with search; when set it wins over
     * [settings]. A JVM or native host also provides its `CatalogRendererHost` in `LocalCatalogRendererHost`.
     */
    val settingsCatalog: CatalogScreen? = null,
    /** What Downloads shows, as pages of rows read again every few seconds; null leaves the section to its page slot. */
    val downloads: GamingSettings? = null,
    /** The clock, network and battery at the top of every screen; null draws none. */
    val device: GamingDeviceStatus? = null,
    /** What Home's activity strip shows; null draws no strip. */
    val homeFeed: GamingHomeFeed? = null,
    /**
     * Retro Games (API.md "Retro Games"): which games are retro games and what their systems need. When set, the
     * shared Retro Games screen draws [GamingSection.GAMES] and PC Games leaves those games out; null leaves the
     * section to its page slot.
     */
    val systems: GamingSystems? = null,
    /** The Quick Menu's sound, display, performance and other sections; null shows Apps and System only. */
    val quickPanels: GamingQuickPanels? = null,
    /** Told what the shared screens do as they do it ([GamingTraceEvent]), for a host's own window checks; null tells nothing. */
    val trace: ((GamingTraceEvent) -> Unit)? = null,
) {
    /**
     * Downloads as a live catalog, rendered by the same CatalogNavigator as Settings.
     * Hosts provide their own authoritative job groups and actions. The original host
     * constructor and flat Downloads renderer remain valid for existing consumers.
     */
    var downloadsCatalog: CatalogScreen? = null
        private set

    constructor(
        library: GamingLibrary,
        launcher: GamingLauncher,
        downloadsCatalog: CatalogScreen,
        collections: GamingCollections? = null,
        artwork: GamingArtwork? = null,
        sections: List<GamingSection> = listOf(
            GamingSection.HOME, GamingSection.PC_GAMES, GamingSection.GAMES, GamingSection.SETTINGS,
        ),
        details: GamingGameDetails? = null,
        settings: GamingSettings? = null,
        settingsCatalog: CatalogScreen? = null,
        downloads: GamingSettings? = null,
        device: GamingDeviceStatus? = null,
        homeFeed: GamingHomeFeed? = null,
        systems: GamingSystems? = null,
        quickPanels: GamingQuickPanels? = null,
        trace: ((GamingTraceEvent) -> Unit)? = null,
    ) : this(
        library, launcher, collections, artwork, sections, details, settings,
        settingsCatalog, downloads, device, homeFeed, systems, quickPanels, trace,
    ) {
        this.downloadsCatalog = downloadsCatalog
    }

    /** Only the two catalog-backed shell destinations use this route. */
    internal fun catalogFor(section: GamingSection): CatalogScreen? = when (section) {
        GamingSection.SETTINGS -> settingsCatalog
        GamingSection.DOWNLOADS -> downloadsCatalog
        else -> null
    }
}

/** The host of the Gaming Mode being drawn; provided once, around the whole shell. */
val LocalGamingHost = staticCompositionLocalOf<GamingHost> { error("No GamingHost was provided to Gaming Mode") }

/** Pictures are loaded by the host: it knows what a game's artwork address means and how to read it. */
interface GamingArtwork {
    /** Draws the picture at [source] (a [LibraryEntry]'s artwork address), calling [onFailed] if it cannot. */
    @Composable
    fun Art(source: String, contentScale: ContentScale, modifier: Modifier, onFailed: () -> Unit)
}

/**
 * What a game's page says and does beyond the library's record (API.md, "Game page"). [facts] is the plain list every
 * host gives; [page] is the whole record, and the calls after it are what its rows do. Each has an answer for a host
 * that has no such thing, so a host gives only what it has and the page leaves the rest out.
 */
interface GamingGameDetails {
    /** Facts listed as they are, each on its tab; used when [page] is null. */
    suspend fun facts(id: String): List<GamingPageFact<Nothing>>

    /** The whole page; null where the host gives only [facts]. */
    suspend fun page(id: String): GamingGamePageInfo? = null

    /** Play starts [version] from now on; null goes back to choosing it automatically. */
    suspend fun preferVersion(id: String, version: String?): Answer = noSuchThing()

    /** The kinds a folder can be marked as. */
    suspend fun copyKinds(): List<GamingPageChoice> = defaultGamingCopyKinds

    /** The languages a folder can be marked as; empty where the host offers none. */
    suspend fun copyLanguages(): List<GamingPageChoice> = emptyList()

    /** Marks a folder's kind or language; a null leaves that one as it is. */
    suspend fun setCopy(id: String, path: String, kind: String?, language: String?): Answer = noSuchThing()

    /** Links a mod, patch or translation folder to the game version it is for; blank unlinks it. */
    suspend fun linkCopy(id: String, path: String, version: String): Answer = noSuchThing()

    /** Opens a folder or a web page ([GamingGameCopy.path], [GamingGameUpdate.link], a store page) outside Gaming Mode. */
    suspend fun open(target: String): Answer = noSuchThing()

    /** Looks at a folder again, for a changed or added game in it. */
    suspend fun rescan(path: String): Answer = noSuchThing()

    suspend fun setNotes(id: String, notes: String): Answer = noSuchThing()

    /** Links a store page (its address or the store's code) to the game, or to one folder of it ([copy]). */
    suspend fun linkStore(id: String, copy: String?, text: String): Answer = noSuchThing()

    suspend fun unlinkStore(id: String, copy: String?, store: String): Answer = noSuchThing()

    /** The copies of this game's saves the host keeps; null where it keeps none, so the page offers no saves. */
    suspend fun saves(id: String): List<GamingSaveCopy>? = null

    suspend fun backUpSaves(id: String): Answer = noSuchThing()

    suspend fun restoreSave(id: String, save: GamingSaveCopy): Answer = noSuchThing()

    /** The game's pictures beyond its hero (screenshots); empty where there are none. */
    suspend fun media(id: String): List<GamingMediaItem> = emptyList()

    /** The host's own Options rows for this game, after the page's own. */
    suspend fun actions(id: String): List<GamingGameAction> = emptyList()
}

private fun noSuchThing(): Answer = Answer.Unavailable("This can't be done here.")

/** The person's games. */
interface GamingLibrary {
    /** Every game, kept current; null until the first read is done, empty when there are none. */
    val games: StateFlow<List<LibraryEntry>?>

    /** Looks for new, changed and removed games. [games] follows as they are found. */
    suspend fun rescan(): Answer

    suspend fun setFavorite(id: String, favorite: Boolean): Answer

    /** Names a game as the person wants it; a null [name] goes back to the name the source gives. */
    suspend fun rename(id: String, name: String?): Answer

    /** Takes a game out of the library. Its files stay. */
    suspend fun forget(id: String): Answer
}

/** Starting and ending games. */
interface GamingLauncher {
    /** The ids of the games running now. */
    val running: StateFlow<Set<String>>

    /** What the Play button of this game says and whether it can be pressed. */
    suspend fun playState(id: String): GamingPlayState

    /** Does what the Play button says: play, install or update. */
    suspend fun launch(id: String): Answer

    suspend fun quit(id: String): Answer

    /** The ways this game can be run, best first; empty where there is no choice. */
    suspend fun runners(id: String): List<GamingRunner> = emptyList()

    /** Runs this game with [runnerId] from now on; null goes back to the host's own choice. */
    suspend fun chooseRunner(id: String, runnerId: String?): Answer =
        Answer.Unavailable("There is no other way to run this game here.")
}

enum class GamingPlayAction { PLAY, INSTALL, UPDATE }

data class GamingPlayState(
    val action: GamingPlayAction,
    val ready: Boolean,
    /** What it runs with, as the game page names it; null where there is nothing to say. */
    val runner: String? = null,
    /** Why it cannot be pressed, when [ready] is false. */
    val reason: String? = null,
)

data class GamingRunner(val id: String, val label: String, val selected: Boolean)

/** The person's own collections of games. */
interface GamingCollections {
    val collections: StateFlow<List<GamingCollection>>

    suspend fun create(name: String): Answer

    suspend fun rename(id: String, name: String): Answer

    suspend fun delete(id: String): Answer

    suspend fun setMember(collectionId: String, gameId: String, member: Boolean): Answer
}

data class GamingCollection(val id: String, val name: String, val gameIds: Set<String>)
