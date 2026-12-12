package dev.droidtop.library

import dev.droidtop.library.stores.StoreHolding
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

enum class LibraryEntryKind {
    NATIVE_ANDROID_APP,
    WINE_PROFILE,
    LINUX_CONTAINER_APP,

    /**
     * An app/window streamed from elsewhere rather than run locally —
     * launched via windowcast (droidtop's actual streaming system;
     * a separate, broader project, not a droidtop-owned module — see
     * docs/SPEC.md's remote-streaming note), not implemented in this repo.
     * Same LibraryEntry shape as anything else — the whole point of this
     * model is that "runs elsewhere and streams here" isn't a special case
     * in the UI.
     */
    REMOTE_STREAM,

    /**
     * A game installed on one of the person's paired computers and not on
     * this device (docs/SPEC.md 7o, "Library"), shown when the person turned
     * on that computer's games. It sits with the games, filed under its
     * computer as its source ([PcSource.Computer]).
     */
    COMPUTER_GAME,

    /**
     * A detected engine game — kind named after the engine, not any one
     * launcher, since the same engine can be reachable through several
     * real paths (see [GameLaunchStrategy]/[GameLaunchStrategyResolver]):
     * enginehost today, a Wine prefix or a Linux container where the
     * engine/export actually supports it.
     */
    RENPY,
    RPG_MAKER_MV,
    RPG_MAKER_MZ,
    RPG_MAKER_VX_ACE,
    RPG_MAKER_VX,
    RPG_MAKER_XP,

    /**
     * RPG Maker 2000/2003 — real, distinct detection signature
     * (`RPG_RT.exe`/`RPG_RT.ldb`, see [GameEngineDetector]'s own doc
     * comment) from the MV/MZ/VX Ace family above; its primary real
     * launch path is the EasyRPG Player entries in players-database.json
     * (systemId "rpgmaker-2000-2003"), not a dedicated
     * [GameLaunchStrategy] the way Kirikiroid2 is for [KIRIKIRI].
     */
    RPG_MAKER_2000_2003,
    KIRIKIRI,

    /**
     * Visual-novel-adjacent engines with real, verified detection
     * signatures (ported from the user's own Pythia project, see
     * [GameEngineDetector]'s doc comment) but no dedicated launch
     * strategy of their own yet — same generic
     * [GameLaunchStrategy.WINE_PREFIX]/[GameLaunchStrategy.LINUX_CONTAINER]
     * resolution every engine gets, no enginehost/Kirikiroid2-style
     * dedicated interpreter for any of these.
     */
    AUGUST,
    BURIKO,
    CATSYSTEM2,
    CMVS,
    FLASH_AIR,
    GODOT,
    HTML,
    UNREAL,
    UNITY,
    LOVE2D,
    AGS,

    /**
     * A real console ROM (NES, GBA, PS1, ...), launched via
     * [dev.droidtop.library.consoles.ConsoleRomProvider] -- see that
     * class's own doc comment for the real system list (generated from
     * the open-source ES-DE project's own es_systems.xml) and launch
     * mechanism (an am-start-style [dev.droidtop.library.consoles.Player]).
     */
    CONSOLE_ROM,
}

@Serializable
data class LibraryEntry(
    val id: String,
    val title: String,
    val kind: LibraryEntryKind,
    val artworkUri: String? = null,
    // Real ES-DE `manuals` media presence -- see
    // dev.droidtop.library.EsDeArtwork.resolveManual's own doc comment
    // for why this is filesystem-derived (same as [artworkUri]) rather
    // than a GameMetadataEntity field; badge-consumed by EsDeThemedBadges'
    // own "manual" slot.
    val manualUri: String? = null,
    // Real ES-DE `videos` media presence -- same filesystem-derived
    // convention as [manualUri] (see EsDeArtwork.resolveVideo's own doc
    // comment); consumed by the theme renderer's "video" element to play
    // a real gameplay-preview clip instead of falling back to a static
    // image when one exists.
    val videoUri: String? = null,
    // Where this game's scraped media lives, so a themed element can ask
    // for the media type it actually declared (`<imageType>marquee</...>`)
    // instead of every element getting the one pre-resolved [artworkUri].
    // Coordinates only -- see [GameMediaLocator] for why this is not a
    // resolved per-type map, and [mediaForImageTypes] for the lookup.
    // Null for entries with no ES-DE media layout behind them (native
    // apps, store PC games with remote art), which keep using [artworkUri].
    val mediaLocator: GameMediaLocator? = null,
    val playtimeSeconds: Long = 0,
    val lastPlayedEpochMs: Long? = null,
    // Real, persisted count of how many times this entry has actually been
    // launched via Library.launch() -- see PlayHistoryStore/PlayHistoryDatabase.
    val playCount: Int = 0,
    // Only set for LibraryEntryKind.CONSOLE_ROM -- the real console system
    // id (see dev.droidtop.library.consoles.ConsoleSystemDef), since
    // CONSOLE_ROM alone doesn't distinguish NES from GBA from PS1 the way
    // separate LibraryEntryKinds distinguish RENPY from RPG_MAKER_MV.
    // shell-gamepad's Games section still buckets every CONSOLE_ROM entry
    // under one "Consoles" system-list card for now, not per real console
    // -- real per-system browsing (using this field) is the next UI step,
    // not built in this pass.
    val systemId: String? = null,
    // Real per-game metadata -- field set and conventions confirmed
    // directly against real ES-DE source (es-app/src/MetaData.cpp's own
    // `gameDecls` table, cloned locally at /root/es-de-reference for
    // ongoing reference), not guessed:
    //   desc -> description, developer, publisher, genre, players (all
    //   MD_STRING/MD_MULTILINE_STRING, real scraped fields)
    //   releasedate -> releaseDate (MD_DATE)
    //   rating -> rating (MD_RATING)
    // Real ES-DE's own ScreenScraper.cpp confirmed no ESRB/age-rating
    // field exists anywhere in its schema at all -- an earlier version of
    // this list guessed one; dropped, not real ES-DE parity.
    // Populated by a real scrape -- ScreenScraper/TheGamesDB/libretro for
    // console ROMs (Scrape.kt), Lutris/IGDB for PC and engine games
    // (PcScrape.kt) -- and read back onto every entry by
    // withScrapedMetadata. Null/default until a user actually scrapes,
    // same as artworkUri already was.
    val description: String? = null,
    val developer: String? = null,
    val publisher: String? = null,
    val genre: String? = null,
    // Real ES-DE MD_DATE default/format: "YYYYMMDDT000000" (see
    // DateTimeComponent's own real format handling, already ported in
    // EsDeThemedClock's strftimeToJavaPattern) -- stored as the theme's
    // own real raw string rather than a parsed Date, since that's what a
    // <datetime metadata="releasedate"> element's own real format
    // property expects to format directly.
    val releaseDate: String? = null,
    // Real ES-DE MD_RATING convention (confirmed via ScreenScraper.cpp's
    // own real computation): 0.0-1.0, rounded to the nearest 0.1 --
    // ScreenScraper's own real 0-20 "note" score divided by 20 then
    // rounded, not a 0-5/0-10 star count.
    val rating: Float? = null,
    // Real ES-DE MD_STRING "players" key -- a free-form string ("1",
    // "1-2", "1-4"), not a parsed integer/range type, matching how real
    // scraper sources themselves report it.
    val players: String? = null,
    val favorite: Boolean = false,
    // The rest of real ES-DE's own per-GAME metadata field set (see
    // dev.droidtop.library.consoles.GameMetadataEntity's own doc comment
    // for the full real MetaData.cpp cross-reference and which fields
    // are deliberately NOT modeled here, and why) -- user-editable via
    // dev.droidtop.shell.gamepad's GameMetadataEditor, badge-consumed by
    // EsDeThemedBadges.
    val completed: Boolean = false,
    val kidGame: Boolean = false,
    val hidden: Boolean = false,
    val broken: Boolean = false,
    val noGameCount: Boolean = false,
    val noMultiScrape: Boolean = false,
    val hideMetadata: Boolean = false,
    // Real ES-DE MD_CONTROLLER convention: one of BadgeComponent.cpp's
    // own real controller shortNames (e.g. "gamepad_generic",
    // "joystick_arcade_4_buttons") -- see EsDeControllers.kt for the
    // full real, ported list.
    val controllerShortName: String? = null,
    // Which registered LibraryProvider/launch mechanism this specific
    // game should use instead of its system's real default -- droidtop's
    // own real equivalent of ES-DE's MD_ALT_EMULATOR, since droidtop has
    // no RetroArch-core concept, only distinct LibraryProviders per
    // launch mechanism.
    val altEmulator: String? = null,
    // Real ES-DE MD_SCREEN field, applied to droidtop's own actual
    // multi-display work -- an index into whichever real display outputs
    // dev.droidtop.app.DisplayOutputRepository currently reports, null
    // meaning "no override, use the real current default."
    val launchScreen: Int? = null,
    val sortName: String? = null,
    // Real ES-DE MD_STRING field: what this game sorts by in a list showing a
    // custom collection, before [sortName] (shell-gamepad `sortTitle`,
    // mytop-project/tracker#766).
    val collectionSortName: String? = null,
    // Real ES-DE badge "collection" slot data (confirmed against
    // BadgeComponent.cpp's own real SLOT_COLLECTION) -- true when this
    // game is a member of at least one real custom collection
    // (CollectionMemberEntity), computed at library-merge time
    // (ConsoleRomProvider.withMetadata's own reverse-membership query),
    // not stored directly. Real ES-DE's own "folder" slot -- whether
    // this game sits inside a real gamelist SUBFOLDER -- stays
    // unmodeled: droidtop's ROM scan has no folder/subdirectory concept
    // at all, a genuinely separate, bigger gap than collections was.
    val inCollection: Boolean = false,
    // Set only for PC games (store-owned or folder-scanned); null for
    // ROMs, native apps and engine games. See [PcInfo].
    val pcInfo: PcInfo? = null,
    /**
     * The walk that used to find this game no longer does, and the
     * library kept it anyway (docs/SPEC.md 7g): shown as "broken -
     * missing", with its favourite, play history, metadata and
     * collection memberships intact, and no Play offered. It clears the
     * moment a walk finds the same path again.
     *
     * NOT [broken], which is real ES-DE `broken` metadata -- the user's
     * own statement that a game does not work. This is droidtop's own
     * statement that the folder is not there. A game can be both, and
     * conflating them would let a walk overwrite something only the user
     * can say.
     */
    val missing: Boolean = false,
    /**
     * The game the user said this folder is, by making two entries one
     * game (docs/SPEC.md 7m, "The same game"); null is the name the
     * folder's own name derives. A library fact ([GameLinksStore]),
     * joined when the library publishes, like play history: no walk
     * writes it.
     */
    val gameName: String? = null,
    /**
     * The store row this folder is the same game as, or [GameLinks.NOT_THE_SAME] ([GameLinks.sameAs],
     * mytop-project/tracker#745). A library fact, like [gameName]: no walk writes it.
     */
    val sameAs: String? = null,
    /** The store ids a scrape learned for this game, as store keys ([GameLinks.storeIds]). A library fact, like [gameName]. */
    val storeIds: List<String> = emptyList(),
    /**
     * The newest version a source the user linked this game to last
     * reported, as it wrote it (docs/SPEC.md 7g, "Where an update comes
     * from"); null until one has been asked. A library fact, like [gameName].
     */
    val latestKnown: String? = null,
    /**
     * The version the game's own files declare ([GameFileVersions]: Ren'Py's
     * options.rpy, RPG Maker MV/MZ's package.json), read by the walk that
     * found the folder, and only when the folder's name names no version
     * (mytop-project/tracker#406). Grouping and update checks compare it where the
     * name is silent ([GameGrouping.Found.filesVersion]); null otherwise.
     */
    val filesVersion: String? = null,
    /**
     * Set only on the entry a list draws for a whole game
     * ([LibraryGameGroup.displayEntry]): the version a source knows of
     * that none of the game's folders is ([GroupedGame.availableUpdate]).
     * One folder cannot know this; the game can.
     */
    val availableUpdate: String? = null,
    /**
     * Set only on Switch rows, by [SwitchGameGrouping.fold]: what this
     * game's update and DLC files add up to (docs/SPEC.md 7m, "Switch
     * content"), or -- [SwitchGameFacts.loose] -- that this row is
     * itself an update/DLC whose base game is not in the library. Null
     * for everything that is not Switch content, including a Switch
     * file classification had nothing verifiable to say about. A
     * display fact, not a scan fact: it is re-derived from the files on
     * every fold, never persisted.
     */
    val switchFacts: SwitchGameFacts? = null,
    // The rest of a game's scraped flavour (docs/SPEC.md 7h), read back
    // by withScrapedMetadata like the ES-DE fields above: its series, its
    // links, and which source each field came from.
    val series: String? = null,
    val links: List<GameLink> = emptyList(),
    val fieldSources: Map<String, String> = emptyMap(),
    // Scraped hero art (ES-DE `fanart`), logo (ES-DE `marquee`) and icon
    // for an entry with no ES-DE layout behind it (a store install);
    // [mediaForImageTypes] answers a theme's fanart and marquee from them.
    val heroUri: String? = null,
    val logoUri: String? = null,
    val iconUri: String? = null,
    /** Persisted library-index time when this entry was first discovered; 0 for legacy/unindexed entries. */
    val firstSeenEpochMs: Long = 0L,
    /** Set only for an installed Android app, by [NativeAppProvider]; see [InstalledAppFacts]. */
    val appFacts: InstalledAppFacts? = null,
) {
    /**
     * The image file this entry should show for a themed element that
     * declared [imageTypes], or null if it has none of them.
     *
     * Real ES-DE semantics, ported from GamelistView::setGameImage
     * (GamelistView.cpp:1255-1330): first declared type that exists wins,
     * and "none of them exist" means NO IMAGE -- the element falls back to
     * its own `<default>`, not to the box art. Callers must therefore
     * distinguish "the theme asked for a type" (honour the null) from "the
     * theme asked for nothing" (keep using [artworkUri], droidtop's
     * existing single-artwork default), which is what
     * [EsDeImageTypes.forImageElement] returning an empty list expresses.
     *
     * Returns null for an entry with no [mediaLocator] unless it has the
     * scraped media named below, for the same reason: an entry with no ES-DE media layout genuinely
     * has no marquee, and pretending otherwise by handing back
     * [artworkUri] would put the wrong picture in a marquee slot.
     *
     * A store install's scraped hero and logo ([heroUri], [logoUri]) are
     * its `fanart` and `marquee`: they are exactly those types, filed in
     * the metadata row because the entry has no layout to find them in.
     */
    fun mediaForImageTypes(
        imageTypes: List<String>,
        resolve: (GameMediaLocator, List<String>) -> String?,
    ): String? {
        val locator = mediaLocator
            ?: return imageTypes.firstNotNullOfOrNull { type ->
                when (type) {
                    "fanart" -> heroUri
                    "marquee" -> logoUri
                    else -> null
                }
            }
        return resolve(locator, imageTypes)
    }
}

@Serializable
data class GameMediaLocator(
    /** The folder directly containing the per-system game folders, as [EsDeArtwork.resolve] means it. */
    val gamesRoot: String,
    val system: String,
    val baseName: String,
)

@Serializable
data class PcInfo(
    /**
     * The id the PC provider identifies this game by ("steam:440"),
     * carried on the entry rather than being the entry's own
     * [LibraryEntry.id].
     *
     * Why it exists: when engine detection claims a store-installed
     * game the entry that survives is the ENGINE one, keyed by the
     * game's folder (see [StoreInstall]). The store's own identity is
     * still real and still needed -- it is how a previous scrape of the
     * PC entry is found again, and the only stable handle back to the
     * store row -- so it travels with the surviving entry instead of
     * disappearing with the suppressed one.
     */
    val storeId: String? = null,
    val installed: Boolean,
    /**
     * How the account holds this store row (docs/SPEC.md 7g, "Stores"): a
     * fact, never a name. Which lists show it is
     * `listExclusion`'s question (7j); where it came from is [PcSource], read
     * from [storeId]. A folder or a Wine shortcut is [StoreHolding.OWNED].
     */
    val holding: StoreHolding = StoreHolding.OWNED,
    /** On-disk size when installed, download size when not, 0 when unknown. */
    val sizeBytes: Long = 0,
    val installPath: String? = null,
    /**
     * Community compatibility reports, from gamenative's own game-runs
     * service.
     *
     * **Reference, never a gate** (directed 2026-09-01): droidtop shows
     * this and the user decides. It must never block a download, hide an
     * entry, or reorder the library on its own — it is other people's
     * results on other hardware, which makes it useful information and a
     * bad decision-maker.
     */
    val compatibility: PcCompatibility? = null,
    /**
     * The build this device has installed, as the store words it, or null
     * when the store does not say (docs/SPEC.md 7g, "Where an update comes
     * from"). Never invented: a store that gives no version leaves it null.
     */
    val installedVersion: String? = null,
    /** The newest build the store last named, or null until asked or when it only says "newer". */
    val latestVersion: String? = null,
    /** Whether a newer build exists; [StoreUpdate.UNKNOWN] is the honest default, never "up to date". */
    val update: StoreUpdate = StoreUpdate.UNKNOWN,
    /**
     * Other stores' ids for this game that the store's own row names, keyed
     * by store id ("steam" to "440"): the first evidence
     * [StoreIdentity.group] reads. Empty when the store names none.
     */
    val externalIds: Map<String, String> = emptyMap(),
    /**
     * The store marker the PC folder scan found in a folder game's folder
     * (docs/SPEC.md 7g, "Store markers"): a game GOG's offline installer or
     * Heroic put there reads as that store's game ([PcSource.of]). Null for a
     * store's own row and for a folder with no marker.
     */
    val marker: StoreMarker? = null,
    /**
     * The GOG offline installer a folder row is (docs/SPEC.md 7g, "Installers
     * in a games folder", mytop-project/tracker#405): the row is not installed and
     * its primary action takes the game out of the installer. Null for every
     * other row.
     */
    val installer: FolderInstaller? = null,
)

@Serializable
data class PcCompatibility(
    val averageRating: Float,
    val playableReports: Int,
    val gpuPlayableReports: Int,
    val hasBeenTried: Boolean,
    val reportedNotWorking: Boolean,
) {
    /**
     * One short line for a badge or detail row. Deliberately factual
     * ("3 of 5 reports playable") rather than a verdict ("works"), so the
     * user reads evidence and judges it themselves.
     */
    fun summary(): String = when {
        !hasBeenTried -> "No compatibility reports yet"
        reportedNotWorking && playableReports == 0 -> "Reported not working"
        playableReports > 0 -> {
            val tenths = (averageRating * 10).roundToInt()
            val stars = "${tenths / 10}.${tenths % 10}"
            "$playableReports playable ${if (playableReports == 1) "report" else "reports"} - $stars/5"
        }
        else -> "Tried, no playable reports"
    }
}

@Serializable
enum class StoreUpdate { UNKNOWN, CURRENT, AVAILABLE }

@Serializable
data class StoreMarker(
    /** The store's short id ("gog", "epic"), the same id a [dev.droidtop.library.stores.StoreLibrary] has. */
    val storeId: String,
    /** The store's own id for the game: GOG's product id, Epic's catalog item id. */
    val gameId: String,
    /** The build the files are, when the marker names one (GOG's `buildId`); null when it does not. */
    val buildId: String? = null,
    /** The store's ids of the DLC installed in the same folder (GOG: one `.info` per DLC). */
    val dlcIds: List<String> = emptyList(),
) {
    /** The library key the store's own row of this game has ("gog:1207658691"). */
    val key: String get() = "$storeId:$gameId"
}

@Serializable
data class FolderInstaller(
    /** The installer's file name in the row's folder (`setup_<slug>_<version>_(<build>).exe`). */
    val file: String,
    /** The game's name as the file names it: the slug, its words capitalised. */
    val title: String,
    /** The version the file names (`1.32`), or null when it names none. */
    val version: String? = null,
    /** GOG's build number, the last number in brackets (`10709`), or null when there is none. */
    val build: String? = null,
)

@Serializable
data class SwitchGameFacts(
    val baseTitleId: String? = null,
    /** Whether an update file of this game is on the device, version known or not. */
    val hasUpdate: Boolean = false,
    /** The update's `[vN]` version, when its filename carried one. */
    val updateVersion: String? = null,
    /** How many add-on packages the game has, not how many files carry them. */
    val dlcCount: Int = 0,
    /** The update files themselves, so the game's row can still reach them. */
    val updatePaths: List<String> = emptyList(),
    /** The DLC files themselves. */
    val dlcPaths: List<String> = emptyList(),
    /**
     * This row is ITSELF an update or a DLC whose base game is not in
     * the library: it stayed its own row because there was no base row
     * to fold into, not because it is a game.
     */
    val loose: Boolean = false,
) {
    /**
     * The one line that says what this game's files add up to -- "Update
     * v131072", "2 DLC", both when it has both -- or, for a loose row,
     * that it is a part whose game is missing ("DLC without base game").
     * Empty when there is nothing to say, so a plain base game with no
     * update and no DLC draws no line at all.
     */
    fun line(): String = when {
        loose && dlcCount > 0 -> "DLC without base game"
        loose -> "Update" + (updateVersion?.takeIf { it.isNotEmpty() }?.let { " v$it" } ?: "") + " without base game"
        else -> buildList {
            if (hasUpdate) add("Update" + (updateVersion?.takeIf { it.isNotEmpty() }?.let { " v$it" } ?: ""))
            if (dlcCount > 0) add("$dlcCount DLC")
        }.joinToString(" · ")
    }
}

@Serializable
data class GameLink(val label: String, val url: String) {
    /** Each host adds its own storage encoding as extensions here. */
    companion object
}

@Serializable
data class InstalledAppFacts(
    /** When the app was first installed; 0 when the package manager does not say. */
    val firstInstalledEpochMs: Long = 0L,
    /** Android's own statement that this is a game (the manifest's game flag or its game category). */
    val flaggedGame: Boolean = false,
    /** A preinstalled system app. */
    val system: Boolean = false,
    /** The package that installed it, or null for a sideload. */
    val installer: String? = null,
)
