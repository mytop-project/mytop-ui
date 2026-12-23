package dev.droidtop.shell.gamepad.host

import dev.droidtop.lib.ui.contract.Answer

/**
 * Everything a game's page says beyond the library's record (API.md, "Game page"): read when the page opens and again
 * after each change made from it. Every list may be empty and every text null; the page leaves out what is not there.
 */
data class GamingGamePageInfo(
    /** The long description, on Overview. */
    val description: String? = null,
    /** Label and value pairs on Details, in order ("Developer", "Publisher", "Released", "Genre", "Rating"...). */
    val metadata: List<Pair<String, String>> = emptyList(),
    /** Platforms and the programs that run it, on Overview. */
    val platforms: List<String> = emptyList(),
    /** The person's own notes, typed on Details; null where the host keeps no notes. */
    val notes: String? = null,
    /** The versions the host knows of, newest first, for "which version Play starts". */
    val versions: List<GamingGameVersion> = emptyList(),
    /** The folders of this game on this machine: the game itself and its mods, patches and translations. */
    val copies: List<GamingGameCopy> = emptyList(),
    /** Newer versions a source reported. */
    val updates: List<GamingGameUpdate> = emptyList(),
    /** The store and source pages this game is linked to, its own and each folder's. */
    val storeLinks: List<GamingStoreLink> = emptyList(),
    /** Whether the person can link a store page to the game or a folder of it ([GamingGameDetails.linkStore]). */
    val canLinkStores: Boolean = false,
    /** The address of the store page Play installs or buys from; null where there is none. */
    val storePage: String? = null,
    /** What happened to the game, newest first, for Activity. */
    val history: List<GamingActivityEvent> = emptyList(),
    /** Short states drawn under the title ("Update available"). */
    val statuses: List<String> = emptyList(),
    /** Lines about how Play will start it ("Selected game folder: …"), on Overview. */
    val launchNotes: List<String> = emptyList(),
    /**
     * Picture sources for the hero, as [GamingArtwork.Art] reads them: wide art first, then the cover and the logo.
     * Empty: the library record's own pictures are used.
     */
    val heroArt: List<String> = emptyList(),
    val coverArt: String? = null,
    val logoArt: String? = null,
)

/** A version the host knows of, and whether Play can start it. */
data class GamingGameVersion(
    val version: String,
    /** The version Play prefers now. */
    val preferred: Boolean = false,
    /** A folder of it is on this machine. */
    val onThisMachine: Boolean = true,
    /** Play can start it (a mod folder of it alone cannot). */
    val playable: Boolean = true,
)

/** One folder of the game on this machine. */
data class GamingGameCopy(
    val path: String,
    val version: String? = null,
    /** One of [GamingGameDetails.copyKinds]' keys ("game", "mod", "patch", "translation"). */
    val kind: String = "game",
    /** One of [GamingGameDetails.copyLanguages]' keys; null or blank where none is set. */
    val language: String? = null,
    /** For a mod, patch or translation: the game version it is for; null where none is linked. */
    val baseVersion: String? = null,
)

/** A newer version a source reported, and where it can be fetched from. */
data class GamingGameUpdate(
    val version: String? = null,
    /** Who reported it, as the person knows it ("F95Zone"). */
    val source: String? = null,
    /** The folder it updates; null for the game as a whole. */
    val copy: String? = null,
    /** The page to get it from, opened with [GamingGameDetails.open]; null where there is none. */
    val link: String? = null,
    /** What opening [link] is called ("Open F95Zone thread"). */
    val linkLabel: String? = null,
)

/** A store or source page the game, or one folder of it, is linked to. */
data class GamingStoreLink(
    /** The store's key, as [GamingGameDetails.unlinkStore] takes it. */
    val store: String,
    /** The store's name as the person knows it. */
    val storeName: String,
    /** The game's id at the store; blank where there is none to show. */
    val id: String = "",
    /** The folder it is linked to; null for the game as a whole. */
    val copy: String? = null,
    /** The person added it and can remove it; a link a store reported cannot be. */
    val removable: Boolean = false,
    /** Whether updates are looked for there; null where the host does not say. */
    val updateChecks: Boolean? = null,
)

/** One thing that happened to the game ("Played", "Added", "Updated"), for Activity. */
data class GamingActivityEvent(val what: String, val day: String? = null, val detail: String? = null)

/** A copy of the game's saves the host keeps, which can be put back. */
data class GamingSaveCopy(val id: String, val label: String, val detail: String? = null)

/** A picture of the game (a screenshot), by a source [GamingArtwork.Art] reads. */
data class GamingMediaItem(val source: String, val label: String = "Screenshot")

/** A choice in one of the page's pickers: its key and what it is called. */
data class GamingPageChoice(val key: String, val label: String)

/**
 * One of the host's own actions on a game (an Options row): what it is called, a line under it, whether it loses
 * something, what is asked before it runs, and either what it does or the menu it opens.
 */
class GamingGameAction(
    val title: String,
    val detail: String? = null,
    val danger: Boolean = false,
    /** Asked first, with the action and Cancel; null runs it at once. */
    val confirm: String? = null,
    /** Does it and says how it went; null for a row that only says something. */
    val run: (suspend () -> Answer)? = null,
    /** Opens a menu of further actions in place of [run]. */
    val menu: (suspend () -> GamingGameActionMenu)? = null,
)

/** A menu one of the host's actions opens: a title, a line above its rows, and the rows. */
class GamingGameActionMenu(val title: String, val summary: String? = null, val actions: List<GamingGameAction>)

/** The kinds of folder a game has, as the page offers them when the host gives none. */
val defaultGamingCopyKinds: List<GamingPageChoice> = listOf(
    GamingPageChoice("game", "Game"),
    GamingPageChoice("mod", "Mod"),
    GamingPageChoice("patch", "Patch"),
    GamingPageChoice("translation", "Translation"),
)

/**
 * What the shared game page tells [GamingHost.trace] as it happens (API.md "Game page", "Trace"), so a host can check its
 * own window from the outside (a CI window smoke). Each is said once each time it becomes true.
 */
sealed interface GamingTraceEvent {
    val gameId: String

    /** The page shows [tab] (a `PageTab` name: "OVERVIEW", "VERSIONS", ...): on opening and after each tab change. */
    data class PageTab(override val gameId: String, val tab: String) : GamingTraceEvent

    /** The cursor rests on Play (or Quit game, while it runs) and it can be pressed; nothing is drawn over the page. */
    data class PrimaryFocused(override val gameId: String, val running: Boolean) : GamingTraceEvent

    /** The Options menu is up and has the cursor. */
    data class OptionsOpened(override val gameId: String) : GamingTraceEvent

    /** Play (Install, Update) was chosen in the Options menu. */
    data class OptionsPrimary(override val gameId: String) : GamingTraceEvent

    /** A launch the page ran failed; its words are up over the page and have the cursor. */
    data class LaunchFailed(override val gameId: String, val message: String) : GamingTraceEvent

    /** "Quit it?" is up over the page and has the cursor. */
    data class QuitAsked(override val gameId: String) : GamingTraceEvent

    /** "Quit it?" was answered Cancel or closed with B. */
    data class QuitCancelled(override val gameId: String) : GamingTraceEvent
}
