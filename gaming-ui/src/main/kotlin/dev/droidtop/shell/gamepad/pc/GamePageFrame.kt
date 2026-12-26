package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.LayoutCoordinates
import coil3.compose.AsyncImage
import dev.droidtop.library.GameNaming
import dev.droidtop.library.GameUpdates
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import dev.droidtop.library.isUnscraped
import dev.droidtop.shell.gamepad.ActionRow
import dev.droidtop.shell.gamepad.AnchoredMenu
import dev.droidtop.shell.gamepad.GamingDetailFactRow
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import dev.droidtop.ui.shared.R as SharedR
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.QuickGlyph
import dev.droidtop.shell.gamepad.anchorFor
import dev.droidtop.shell.gamepad.groundBackground
import dev.droidtop.shell.gamepad.input.DeclareLayerHints
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.input.ownPadButtons
import dev.droidtop.shell.gamepad.theme.EsDeNavigationSounds
import dev.droidtop.shell.gamepad.theme.UiSound

/**
 * The game page's frame, the one design every kind of game's page is drawn in (docs/SPEC.md 7i, "The page's
 * frame"; the owner, mytop-project/tracker#845: "One page for every kind of game"). The PC and store game page
 * ([PcGamePage]) and the console game's page ([dev.droidtop.shell.gamepad.EntryDetailScreen]) each work out their
 * own facts and hand them here; the frame draws them and moves the one cursor. From the top:
 *
 * - **The hero band** ([PageHero]): the game's hero art full-bleed, fading into the page, with its logo (or its
 *   name) bottom-left and the status row under it ([PageStatusRow]). The whole page is ONE scrolling list, as
 *   Steam's: with the cursor down in the tab's rows the hero and the action band scroll away and the tab strip
 *   stays pinned at the top, gaining a plate once rows pass under it.
 * - **The action band** ([GamingPageActionBand]): ONE large primary action that says what A does ([PcPlayState]), the
 *   quiet facts strip beside it, then Edit metadata (when the page has [editMetadataRows]), Options and a small
 *   Favourite button, and the one-line reason under them. Edit metadata and Options open beside their buttons
 *   ([AnchoredMenu]) with the rows the page gives.
 * - **The tab strip** ([GamingPageTabStrip]): every [PageTab], always drawn, owning L1/R1 while the page is open (the
 *   "nearest strip takes them" rule, docs/SPEC.md 7j, "Gaming controls").
 * - **The tab's rows** ([rowsByTab]): shared detail rows ([GamingDetailFactRow]), an empty tab saying its [PageTab.emptyLine], and
 *   while the cursor is in them the selected row's full text in the detail strip under the list.
 *
 * Every word the frame draws itself (each tab's empty line, the status row's labels, the L2 hint, the shared Options
 * rows) names what the page is about by its [PageKind], read from the entry: "this game", or "this app" on an Android
 * app's page (the owner, mytop-project/tracker#845: "One page for every kind of game, apps and the source record").
 *
 * The pad comes through one `onPad` handler on the frame's root, which moves ONE cursor through three zones (the
 * band's buttons, the tabs, the tab's rows): Up and Down between zones and rows, Left and Right along the buttons
 * or the tabs, L1/R1 the tab from anywhere, A presses what the cursor is on, X is the primary action, Y Favourite,
 * L2 the game's menu ([onGameMenu], or Options when the page has no other), Select a row's own options or the
 * game's menu, and B is [onBack] from the outermost node ([ownPadButtons]). No control takes Compose focus of its
 * own, and a tap on a button, a tab, a row or a menu row is the same press. The footer names the presses
 * ([DeclareLayerHints]); the frame draws no hint row of its own.
 */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
internal fun GamePageFrame(
    entry: LibraryEntry,
    play: PcPlayState,
    statuses: List<PageStatus>,
    strip: List<StripFact>,
    rowsByTab: Map<PageTab, List<PageFact>>,
    // Edit metadata's rows, Scrape first ([scrapeRow]), each given the menu's close; null draws no Edit metadata
    // button (an app has no metadata of its own to edit).
    editMetadataRows: ((close: () -> Unit) -> List<dev.droidtop.shell.gamepad.ActionSheetItem>)?,
    // Options' rows, only the ones this game has, each given the menu's close.
    optionsRows: (close: () -> Unit) -> List<ActionRow>,
    // The primary action, from the band and from X; the page decides what it does in each [play] state.
    onPrimary: () -> Unit,
    // How it can run (docs/SPEC.md "How it runs, beside Play", mytop-project/tracker#965): the dropdown beside Play, each
    // row a runner, given the menu's close. Null, or no rows, draws no dropdown (a game with one way to run).
    runWithRows: ((close: () -> Unit) -> List<ActionRow>)? = null,
    onToggleFavorite: () -> Unit,
    // The game's whole menu, which L2 and Select open; null opens Options instead.
    onGameMenu: (() -> Unit)?,
    onBack: () -> Unit,
    // What the focus request is called in the log.
    focusLabel: String,
    modifier: Modifier = Modifier,
    // Where the primary button is, for the launch to grow out of (PageFlood.kt).
    onPlayPlaced: (LayoutCoordinates) -> Unit = {},
    // Whenever the cursor moves: a row armed for a second press disarms.
    onCursorMoved: () -> Unit = {},
    artLed: Boolean = false,
) {
    val kind = PageKind.of(entry)
    GamingGamePageFrame(
        pageId = entry.id,
        primaryAction = GamingPrimaryAction(play.verb, play.detail, play.pressable, play.progress, play.look),
        primaryShortcutAvailable = play.chooseEngine,
        favourite = entry.favorite,
        strip = strip,
        rowsByTab = rowsByTab,
        doneLabel = kind.done,
        optionsHint = kind.optionsHint,
        hero = { PageHero(entry, statuses, artLed) },
        artLed = artLed,
        editMetadataRows = editMetadataRows,
        optionsRows = optionsRows,
        runWithRows = runWithRows,
        onPrimary = onPrimary,
        onToggleFavorite = onToggleFavorite,
        onGameMenu = onGameMenu,
        onBack = onBack,
        focusLabel = focusLabel,
        modifier = modifier,
        onPlayPlaced = onPlayPlaced,
        onCursorMoved = onCursorMoved,
        onMove = { EsDeNavigationSounds.play(UiSound.MOVE) },
        onTabChanged = { EsDeNavigationSounds.play(UiSound.TAB) },
        ground = Modifier.groundBackground(),
        declareHints = { hints ->
            DeclareLayerHints(hints, menusReachable = true)
        },
        anchorFor = { Modifier.anchorFor(it) },
        transientMenu = { anchor, title, rows, dismiss ->
            AnchoredMenu(anchor, title, rows, dismiss, useGamingActionRows = title == OPTIONS || title == RUN_WITH)
        },
        rowModifier = { fact ->
            fact.on?.let { on ->
                val spoken = stringResource(if (on) SharedR.string.ui_shared_on else SharedR.string.ui_shared_off)
                Modifier.semantics {
                    stateDescription = spoken
                    role = Role.Switch
                    toggleableState = ToggleableState(on)
                }
            } ?: Modifier
        },
        titleAdornment = { mark -> dev.droidtop.ui.shared.StatusGlyph(mark, MenuTokens.Accent) },
        editField = { initial, hint, title, done ->
            dev.droidtop.shell.gamepad.InPlaceTextField(initial, hint, done, title = title)
        },
    )
}

/**
 * What a page is about, and so the words the frame uses for it (docs/SPEC.md 7i, "Apps on the page"): a game, or an
 * Android app (the owner, mytop-project/tracker#845: "One page for every kind of game, apps and the source record"). The
 * one place those words are chosen: the tabs' empty lines, the status row, Activity's rows, the L2 hint and Options'
 * shared rows all read them from here, so no page keeps its own copy. [noun] is "this game"'s word, [verb] the
 * primary action's ("Play", "Open"), [done] what Activity says was done with it.
 */
internal enum class PageKind(val noun: String, val verb: String, val done: String, val timeTitle: String) {
    GAME("game", "play", "played", "Play time"),
    APP("app", "open", "opened", "Time used"),
    ;

    /** The primary action's word on the band ("Play", "Open"). */
    val primary: String get() = verb.replaceFirstChar { it.uppercase() }

    /** What L2 opens, as the footer names it. */
    val optionsHint: String get() = noun.replaceFirstChar { it.uppercase() } + " options"

    companion object {
        /** An installed Android app's page is an app's; every other entry's is a game's. */
        fun of(entry: LibraryEntry): PageKind = if (entry.kind == LibraryEntryKind.NATIVE_ANDROID_APP) APP else GAME
    }
}

internal fun PageTab.emptyLine(kind: PageKind): String = emptyLine(kind.done)

internal typealias PageFact = GamingPageFact<dev.droidtop.library.settings.StatusMark>

/** A fact from outside the library as a row of [tab]: A opens its page of rows or its address. */
internal fun dev.droidtop.shell.gamepad.GameInfoRow.toPageFact(
    context: android.content.Context,
    tab: PageTab,
    openScreen: (dev.droidtop.library.settings.CatalogScreen) -> Unit,
): PageFact {
    val page = screen
    val address = url
    val step = this.run
    val action: (() -> Unit)? = if (step != null) {
        ({ step(context) })
    } else if (page != null) {
        ({ openScreen(page) })
    } else if (address != null) {
        ({ dev.droidtop.library.Links.open(context, address) })
    } else {
        null
    }
    return PageFact(title, value, subtitle, onActivate = action, tip = address, tab = tab)
}

/** Edit metadata's first row (the owner, mytop-project/tracker#845: "put "scrape" IN the edit metadata panel"). */
internal const val SCRAPE_ROW = "Scrape"

/** The Scrape row's line while a scrape it started runs. */
internal const val SCRAPING = "Looking it up…"

/**
 * Edit metadata's first row, the same on every page: what the last scrape said ([status], [SCRAPING] while one
 * runs, when A does nothing), else what Scrape does, saying so first for a game nothing matched yet. [sources] names
 * where the page's own scrape looks ("the PC sources", "your console scrapers").
 */
internal fun scrapeRow(entry: LibraryEntry, status: String?, sources: String, onScrape: () -> Unit): ActionRow =
    ActionRow(
        SCRAPE_ROW,
        status ?: "Not scraped yet".takeIf { entry.isUnscraped() },
        onSelect = if (status == SCRAPING) null else onScrape,
    )

/**
 * The Options rows every page offers in the same words, each worded for what the page is about ([PageKind]), so no
 * page keeps its own copy of them. Each takes the press; the page closes its menu and opens what the row names.
 */
internal object PageOptionRows {
    private const val SAVES = "Saves"
    private const val SIGN_IN = "Sign in for achievements"
    private const val CHOOSE_MATCH = "Choose match"
    private const val VIEW_MEDIA = "View media"
    private const val COLLECTIONS = "Collections"

    fun saves(value: String?, onSelect: () -> Unit) = ActionRow(SAVES, value, onSelect = onSelect)

    fun signIn(kind: PageKind, onSelect: () -> Unit) =
        ActionRow(SIGN_IN, null, onSelect = onSelect)

    fun chooseMatch(kind: PageKind, onSelect: () -> Unit) =
        ActionRow(CHOOSE_MATCH, null, onSelect = onSelect)

    fun viewMedia(kind: PageKind, count: Int, onSelect: () -> Unit) =
        ActionRow(VIEW_MEDIA, "$count images and videos scraped for this ${kind.noun}", onSelect = onSelect)

    fun collections(kind: PageKind, onSelect: () -> Unit) =
        ActionRow(COLLECTIONS, null, onSelect = onSelect)
}

/** The A hint on the action band: what the button under the cursor does. */
/**
 * The hero band: the game's hero art edge to edge, darkened toward the
 * page's ground so what is laid over it stays legible whatever the art is,
 * with the logo (or the name) bottom-left.
 * With only portrait art that art sits at its own shape on the right of a
 * plate, never stretched across the band, and the name keeps to the width
 * left of it; with none, the plate carries the
 * name, never a stand-in cover. The logo is large, bottom-left, as on
 * Steam's page; under it only the status row ([PageStatusRow]).
 */
@Composable
private fun PageHero(entry: LibraryEntry, statuses: List<PageStatus>, artLed: Boolean) {
    GamingPageHero(
        title = GameNaming.displayName(entry.title),
        heroCandidates = listOfNotNull(entry.heroArt().landscape),
        cover = entry.artworkUri,
        logo = entry.logoUri,
        statuses = statuses.map { it.toGamingPageStatus() },
        artLed = artLed,
    ) { model, label, scale, alignment, modifier, onWidth, onUnavailable ->
        AsyncImage(
            model = model,
            contentDescription = label,
            contentScale = scale,
            alignment = alignment,
            modifier = modifier,
            onSuccess = { state -> onWidth?.invoke(state.painter.intrinsicSize.width) },
            onError = { onUnavailable() },
        )
    }
}

/**
 * The action band, one row as on Steam's page: the ONE large primary action
 * at the left, the quiet facts strip beside it, Edit metadata (when the page
 * has it), Options and a small Favourite button at the right edge
 * (mytop-project/tracker#845), and under them the one line saying why the primary
 * action is what it is. [selectedButton] is the button the cursor is on, null
 * when the cursor is elsewhere. In portrait the strip sits under the buttons.
 */
/** What a glyph of the status row stands for ([pageStatuses]). */
internal enum class PageStatusKind { READY, UPDATE, CLOUD_SAVES, SAVES, ACHIEVEMENTS, NOT_SCRAPED }

/** One glyph of the status row: what it is, the words a screen reader says for it, and its ink (or its state glyph). */
internal data class PageStatus(
    val kind: PageStatusKind,
    val label: String,
    val tone: PageStatusTone,
    /** Drawn as the shared state glyph (synced, offline, failed, syncing) instead of the kind's own. */
    val mark: dev.droidtop.library.settings.StatusMark? = null,
    val visibleLabel: String? = null,
)

/**
 * The status row under the title (the owner, mytop-project/tracker#845: "a set of icons to indicate the status of each
 * thing ... so we can confirm saves are synced, achievements are available, etc, visually"), from what the page
 * already knows, in this order: whether it is ready to play ([runsWith] what runs it: a runner, an emulator), an
 * update ([update]: the game's own, or the version an app catalog offers for an app), the store's cloud saves
 * ([cloudSaves], its words and glyph), droidtop's view of its saves ([saves], their value), its achievements
 * ([achievements], their value; [achievementsSignIn] when signing in would show them), and that it is not scraped yet
 * (a game's: an app's facts come from Android, not a scrape). The same for every kind of game, its words for the
 * page's [PageKind] ("Ready to play", "Ready to open"). Pure.
 */
internal fun pageStatuses(
    entry: LibraryEntry,
    play: PcPlayState,
    runsWith: String?,
    cloudSaves: Pair<String, dev.droidtop.library.settings.StatusMark?>?,
    saves: String?,
    achievements: String?,
    achievementsSignIn: Boolean,
    update: String? = entry.availableUpdate,
): List<PageStatus> {
    val kind = PageKind.of(entry)
    val readiness = play.remoteObservation?.status() ?: gamingPageReadiness(
        ready = play.ready,
        verb = kind.verb,
        runner = runsWith,
        reason = play.detail.ifBlank { play.verb },
    )
    return listOfNotNull(
        PageStatus(
            PageStatusKind.READY, readiness.label, readiness.tone,
            visibleLabel = when {
                play.remoteObservation != null -> readiness.label
                play.ready -> "Ready to ${kind.verb}"
                play.store != null && !play.pressable -> play.verb
                play.store == StoreStage.INSTALL -> "Not installed"
                play.store == StoreStage.UPDATE -> "Update available"
                play.store == StoreStage.WISHLIST -> "Not owned"
                play.store != null && play.look != null ->
                    "Download: ${dev.droidtop.library.settings.JobLook.words(play.look)}"
                play == PcPlayStateLoading -> "Checking game status"
                else -> "Not ready to ${kind.verb}"
            },
        ),
        update?.let { PageStatus(PageStatusKind.UPDATE, "Update: " + GameUpdates.line(it), PageStatusTone.GOOD) },
        cloudSaves?.let { (line, mark) ->
            PageStatus(
                PageStatusKind.CLOUD_SAVES,
                "Cloud saves: $line",
                if (mark == dev.droidtop.library.settings.StatusMark.SYNCED) PageStatusTone.GOOD else PageStatusTone.WAITING,
                mark,
            )
        },
        saves?.let { PageStatus(PageStatusKind.SAVES, "Saves: $it", PageStatusTone.PLAIN) },
        when {
            achievements != null -> PageStatus(PageStatusKind.ACHIEVEMENTS, "Achievements: $achievements", PageStatusTone.GOOD)
            achievementsSignIn -> PageStatus(PageStatusKind.ACHIEVEMENTS, "Achievements: sign in", PageStatusTone.WAITING)
            else -> null
        },
        if (kind == PageKind.GAME && entry.isUnscraped()) PageStatus(PageStatusKind.NOT_SCRAPED, "Not scraped yet", PageStatusTone.WAITING) else null,
    )
}

private fun PageStatus.toGamingPageStatus(): GamingPageStatus = when (kind) {
    PageStatusKind.READY -> gamingPageStatus(label, tone, QuickGlyph.GAMEPAD, visibleLabel)
    PageStatusKind.UPDATE -> gamingPageStatus(label, tone, QuickGlyph.UPDATE)
    else -> GamingPageStatus(label, tone) { tint, glyphSize ->
        val stateMark = mark
        if (stateMark != null) {
            dev.droidtop.ui.shared.StatusGlyph(stateMark, MenuTokens.Accent, size = glyphSize)
        } else {
            Icon(kind.glyph(), contentDescription = null, tint = tint, modifier = Modifier.size(glyphSize))
        }
    }
}

/** Each kind's glyph, from the outlined set the catalog and the state glyphs are drawn in. */
private fun PageStatusKind.glyph(): androidx.compose.ui.graphics.vector.ImageVector = when (this) {
    PageStatusKind.READY, PageStatusKind.UPDATE -> error("Shared page status glyph: $this")
    PageStatusKind.CLOUD_SAVES -> Icons.Outlined.Cloud
    PageStatusKind.SAVES -> Icons.Outlined.Save
    PageStatusKind.ACHIEVEMENTS -> Icons.Outlined.EmojiEvents
    PageStatusKind.NOT_SCRAPED -> Icons.Outlined.Image
}
