package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.background
import dev.droidtop.ui.shared.holdKeyFocus
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.droidtop.library.GameNaming
import dev.droidtop.library.GameUpdates
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import dev.droidtop.library.isUnscraped
import dev.droidtop.shell.gamepad.ActionRow
import dev.droidtop.shell.gamepad.AnchoredMenu
import dev.droidtop.shell.gamepad.CatalogDetailStrip
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.LocalValueColumnWidth
import dev.droidtop.shell.gamepad.MenuRow
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.ShoulderGlyph
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.anchorFor
import dev.droidtop.shell.gamepad.groundBackground
import dev.droidtop.shell.gamepad.input.DeclareLayerHints
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.HintBinding
import dev.droidtop.shell.gamepad.input.LocalShellMenus
import dev.droidtop.shell.gamepad.input.menuStep
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.input.ownPadButtons
import dev.droidtop.shell.gamepad.keepInView
import dev.droidtop.shell.gamepad.rememberAnchor
import dev.droidtop.shell.gamepad.requestFocusWhenAttached
import dev.droidtop.shell.gamepad.showsShoulderGlyphs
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
 * - **The tab's rows** ([rowsByTab]): Settings' rows ([MenuRow]), an empty tab saying its [PageTab.emptyLine], and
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
) {
    val window = LocalShellWindow.current
    val tabs = PageTab.entries
    val kind = PageKind.of(entry)
    val hasEditMetadata = editMetadataRows != null
    val hasRunWith = runWithRows != null
    val buttons = remember(hasEditMetadata, hasRunWith) { pageButtons(hasEditMetadata, hasRunWith) }
    var editOpen by remember(entry.id) { mutableStateOf(false) }
    var optionsOpen by remember(entry.id) { mutableStateOf(false) }
    var runWithOpen by remember(entry.id) { mutableStateOf(false) }
    val editAnchor = rememberAnchor()
    val optionsAnchor = rememberAnchor()
    val runWithAnchor = rememberAnchor()

    // ONE cursor in three zones: the buttons, the tabs, the tab's rows.
    var zone by remember(entry.id) { mutableStateOf(PageZone.ACTIONS) }
    var actionCursor by remember(entry.id) { mutableStateOf(PageButton.PRIMARY) }
    var tab by remember(entry.id) { mutableIntStateOf(0) }
    var row by remember(entry.id) { mutableIntStateOf(0) }
    // The fact typed in its own row, by its index on the tab shown (PageFact.typed); null while none is.
    var typingRow by remember(entry.id) { mutableStateOf<Int?>(null) }
    var heldStep by remember { mutableStateOf(false) }
    val current = rowsByTab[tabs[tab]].orEmpty()
    val selectedButton = actionCursor.takeIf { it in buttons } ?: PageButton.PRIMARY
    LaunchedEffect(buttons) {
        if (actionCursor !in buttons) actionCursor = PageButton.PRIMARY
        if (PageButton.RUN_WITH !in buttons) runWithOpen = false
        if (PageButton.EDIT_METADATA !in buttons) editOpen = false
    }
    // ONE scrolling page, as Steam's: the hero, the play row, the tab strip
    // (sticky: it pins to the top once rows pass under it) and the tab's rows.
    val listState = rememberLazyListState()
    val tabState = rememberLazyListState()
    val focus = remember { FocusRequester() }
    val pageCanTakeFocus = typingRow == null && !runWithOpen && !editOpen && !optionsOpen
    LaunchedEffect(pageCanTakeFocus) {
        if (pageCanTakeFocus) requestFocusWhenAttached(focus, focusLabel)
    }
    LaunchedEffect(tab) { tabState.keepInView(tab) }
    val cursorMoved by rememberUpdatedState(onCursorMoved)
    LaunchedEffect(zone, row, tab) { cursorMoved() }
    LaunchedEffect(zone, row, tab, current.size) {
        when (zone) {
            // The top of the page: the hero and the play row in full.
            PageZone.ACTIONS -> listState.keepInView(PAGE_ITEM_HERO, animate = !heldStep)
            PageZone.TABS -> listState.keepInView(PAGE_ITEM_TABS, animate = !heldStep)
            PageZone.CONTENT -> if (current.isNotEmpty()) {
                listState.keepInView(
                    PAGE_ITEM_FIRST_ROW + row.coerceIn(0, current.lastIndex),
                    animate = !heldStep,
                    under = PAGE_ITEM_TABS,
                )
            }
        }
    }
    fun pressButton(which: PageButton) {
        when (which) {
            PageButton.PRIMARY -> onPrimary()
            PageButton.RUN_WITH -> runWithOpen = true
            PageButton.EDIT_METADATA -> editOpen = true
            PageButton.OPTIONS -> optionsOpen = true
            PageButton.FAVOURITE -> onToggleFavorite()
        }
    }
    val openGameMenu: () -> Unit = onGameMenu ?: { optionsOpen = true }

    // L1/R1, Left/Right on the strip, and a tap: one tab change.
    fun selectTab(next: Int) {
        val clamped = pageTabIndex(next)
        if (clamped != tab) {
            typingRow = null
            EsDeNavigationSounds.play(UiSound.TAB)
        }
        tab = clamped
        row = 0
        if (zone == PageZone.CONTENT && rowsByTab[tabs[clamped]].isNullOrEmpty()) zone = PageZone.TABS
    }

    val shoulderGlyphs = window.showsShoulderGlyphs()
    val shellMenus = LocalShellMenus.current

    // The shell's one footer names this page's buttons (a layer on the hint
    // bar); the page draws no hint row of its own. L1/R1 are named by the
    // glyphs at the tab strip's ends.
    val verb = play.verb
    val hints = remember(zone, selectedButton, row, tab, verb, play.pressable, play.chooseEngine, current, kind) {
        listOf(
            HintBinding(GamepadAction.A, if (zone == PageZone.ACTIONS) pageActionLabel(selectedButton, verb) else "Select") {
                when (zone) {
                    PageZone.ACTIONS -> selectedButton != PageButton.PRIMARY || play.pressable
                    PageZone.TABS -> current.isNotEmpty()
                    PageZone.CONTENT -> current.getOrNull(row)?.let { it.onActivate != null || it.typed != null } == true
                }
            },
            HintBinding(GamepadAction.X, verb) { (play.pressable || play.chooseEngine) && xNamesPlay(zone, selectedButton) },
            HintBinding(GamepadAction.Y, "Favourite"),
            HintBinding(GamepadAction.L2, kind.optionsHint),
            HintBinding(GamepadAction.SELECT, "Copy options") { zone == PageZone.CONTENT && current.getOrNull(row)?.onOptions != null },
            HintBinding(GamepadAction.B, "Back"),
        )
    }
    DeclareLayerHints(hints, menusReachable = true)

    Column(
        modifier = modifier
            .fillMaxSize()
            // B from the outermost node; the cursor's own presses
            // nearer the focus target, so they are answered first.
            .ownPadButtons(onBack = onBack)
            .onPad { press ->
                // While a fact is typed in its row, the pad is the field's.
                if (typingRow != null) return@onPad false
                heldStep = press.repeat
                val handledShortcut = handleGamingPageShortcut(
                    action = press.action,
                    onStepTab = { selectTab(tab + it) },
                    onPrimary = onPrimary,
                    onFavourite = onToggleFavorite,
                    onOptions = openGameMenu,
                    onSelectedRowOptions = current.getOrNull(row)
                        ?.takeIf { zone == PageZone.CONTENT }?.onOptions,
                )
                if (handledShortcut) return@onPad true
                when (press.action) {
                    GamepadAction.UP -> when (zone) {
                        PageZone.ACTIONS -> Unit
                        // A zone is crossed by a fresh press only: a held
                        // direction stops at the edge instead of running
                        // through the whole page.
                        PageZone.TABS -> if (!press.repeat) {
                            EsDeNavigationSounds.play(UiSound.MOVE)
                            zone = PageZone.ACTIONS
                        }
                        PageZone.CONTENT -> if (row > 0) {
                            EsDeNavigationSounds.play(UiSound.MOVE)
                            row -= 1
                        } else if (!press.repeat) {
                            EsDeNavigationSounds.play(UiSound.MOVE)
                            zone = PageZone.TABS
                        }
                    }
                    GamepadAction.DOWN -> when (zone) {
                        PageZone.ACTIONS -> if (!press.repeat) {
                            EsDeNavigationSounds.play(UiSound.MOVE)
                            zone = PageZone.TABS
                        }
                        PageZone.TABS -> if (!press.repeat && current.isNotEmpty()) {
                            EsDeNavigationSounds.play(UiSound.MOVE)
                            zone = PageZone.CONTENT
                            row = 0
                        }
                        PageZone.CONTENT -> {
                            val next = menuStep(row, current.size, +1)
                            if (next != row) EsDeNavigationSounds.play(UiSound.MOVE)
                            row = next
                        }
                    }
                    GamepadAction.LEFT, GamepadAction.RIGHT -> {
                        val step = if (press.action == GamepadAction.LEFT) -1 else 1
                        when (zone) {
                            PageZone.ACTIONS -> {
                                val index = buttons.indexOf(selectedButton)
                                val next = menuStep(index, buttons.size, step)
                                if (next != index) EsDeNavigationSounds.play(UiSound.MOVE)
                                actionCursor = buttons[next]
                            }
                            PageZone.TABS -> selectTab(tab + step)
                            PageZone.CONTENT -> return@onPad false
                        }
                    }
                    // A page in a window of its own never reaches the shell's root handler, so
                    // the two menu pills on the footer are answered here.
                    GamepadAction.START, GamepadAction.R2 -> shellMenus?.handle(press.action)
                    GamepadAction.A -> when (zone) {
                        PageZone.ACTIONS -> pressButton(selectedButton)
                        PageZone.TABS -> if (current.isNotEmpty()) {
                            zone = PageZone.CONTENT
                            row = 0
                        }
                        PageZone.CONTENT -> current.getOrNull(row)?.let { fact ->
                            if (fact.typed != null) typingRow = row else fact.onActivate?.invoke()
                        }
                    }
                    else -> return@onPad false
                }
                true
            }
            // Held: a fact typed in its row takes the cursor into its field, and the page takes it back after.
            .holdKeyFocus(focus)
            .groundBackground(),
    ) {
        // One value column for the tab, content-sized to its widest
        // value (docs/SPEC.md 7k), as the Settings catalog does.
        val measurer = rememberTextMeasurer()
        val valueStyle = MaterialTheme.typography.bodyMedium
        val density = LocalDensity.current
        val valueColumnWidth = remember(current, valueStyle, density.fontScale) {
            val widest = current.mapNotNull { it.value }
                .maxOfOrNull { measurer.measure(it, valueStyle, maxLines = 1, softWrap = false).size.width } ?: 0
            with(density) { widest.toDp() }.coerceIn(MenuTokens.ValueColumnMinWidth, MenuTokens.ValueColumnMaxWidth)
        }
        CompositionLocalProvider(LocalValueColumnWidth provides valueColumnWidth) {
            GamingPageList(state = listState, modifier = Modifier.weight(1f)) {
                gamingPageHeader(
                    hero = { PageHero(entry, statuses) },
                    actionsModifier = Modifier.padding(horizontal = window.edgePadding),
                ) {
                    GamingPageActionBand(
                        verb = play.verb,
                        detailText = play.detail,
                        pressable = play.pressable,
                        progress = play.progress,
                        look = play.look,
                        favourite = entry.favorite,
                        buttons = buttons,
                        selectedButton = if (zone == PageZone.ACTIONS) selectedButton else null,
                        strip = strip,
                        portrait = window.portrait,
                        onPlayPlaced = onPlayPlaced,
                        editModifier = Modifier.anchorFor(editAnchor),
                        optionsModifier = Modifier.anchorFor(optionsAnchor),
                        runWithModifier = Modifier.anchorFor(runWithAnchor),
                        onPress = { which ->
                            zone = PageZone.ACTIONS
                            actionCursor = which
                            pressButton(which)
                        },
                    )
                }
                gamingPageTabs(
                    pageState = listState,
                    tabState = tabState,
                    tabs = tabs,
                    tab = tab,
                    cursorOnTabs = zone == PageZone.TABS,
                    shoulderGlyphs = shoulderGlyphs,
                    onSelect = { index ->
                        zone = PageZone.TABS
                        selectTab(index)
                    },
                    modifier = Modifier.padding(horizontal = window.edgePadding),
                )
                if (current.isEmpty()) {
                    item(key = "empty:$tab") {
                        GamingEmptyPageTab(tabs[tab], kind.done)
                    }
                } else {
                    itemsIndexed(current, key = { index, fact -> "$tab:$index:${fact.title}" }) { index, fact ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = window.edgePadding, vertical = MenuTokens.RowSpacing / 2),
                        ) {
                            val typed = fact.typed
                            if (typed != null && typingRow == index) {
                                dev.droidtop.shell.gamepad.InPlaceTextField(
                                    initial = typed.initial,
                                    hint = typed.hint,
                                    title = fact.title,
                                    onDone = { text ->
                                        typingRow = null
                                        typed.onDone(text)
                                    },
                                )
                            } else MenuRow(
                                title = fact.title,
                                subtitle = fact.subtitle,
                                value = fact.value,
                                switchOn = fact.on,
                                valuePath = fact.path,
                                statusMark = fact.mark,
                                chevron = fact.onActivate != null || fact.typed != null,
                                selected = zone == PageZone.CONTENT && row == index,
                                uniformHeight = true,
                                // A row with no second line keeps no room for one, row by row as Settings' rows do
                                // (CatalogNavigator): decided per tab, one subtitled row (Runner) left every Details row
                                // a four-line box with one line in it (mytop-project/tracker#662, rig 2775).
                                uniformSummaryLines = if (fact.subtitle != null) 2 else 0,
                                ownScrollKeeping = true,
                                onClick = {
                                    zone = PageZone.CONTENT
                                    row = index
                                    if (fact.typed != null) typingRow = index else fact.onActivate?.invoke()
                                },
                                // A copy's Options, Select's on a pad, is a long press by touch (mytop-project/tracker#839).
                                onLongClick = fact.onOptions?.let { options ->
                                    {
                                        zone = PageZone.CONTENT
                                        row = index
                                        options()
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
        // The selected row in full, so no row has to grow to be read:
        // the whole description, a long value, where the facts came
        // from. Only while the cursor is in the rows.
        if (zone == PageZone.CONTENT && current.isNotEmpty()) {
            val selected = current.getOrNull(row)
            CatalogDetailStrip(
                selected?.let { fact ->
                    listOfNotNull(
                        fact.value?.takeIf { it.length > 14 },
                        fact.subtitle,
                        // The long form (a full path, a link) in full, for reading and Info's Copy.
                        fact.tip,
                    ).joinToString("\n")
                }.orEmpty(),
            )
        }
    }
    // Edit metadata and Options, each beside its button (the owner, mytop-project/tracker#845: "Keep "edit metadata" as a
    // button, put "scrape" IN the edit metadata panel, and move the rest to an options menu").
    if (editOpen && editMetadataRows != null) {
        AnchoredMenu(
            anchor = editAnchor.value,
            title = EDIT_METADATA,
            rows = editMetadataRows { editOpen = false },
            onDismiss = { editOpen = false },
        )
    }
    if (optionsOpen) {
        AnchoredMenu(
            anchor = optionsAnchor.value,
            title = OPTIONS,
            rows = optionsRows { optionsOpen = false },
            onDismiss = { optionsOpen = false },
        )
    }
    // How it runs, at the arrow beside Play: where the choice is seen and made, not two menus deep (the owner,
    // 2026-11-27: "It should be under a dropdown arrow next to the "run button"").
    if (runWithOpen && runWithRows != null) {
        AnchoredMenu(
            anchor = runWithAnchor.value,
            title = RUN_WITH,
            rows = runWithRows { runWithOpen = false },
            onDismiss = { runWithOpen = false },
        )
    }
}

/** Where the page's one cursor is: the action band's buttons, the tab strip, or the tab's rows. */
internal enum class PageZone { ACTIONS, TABS, CONTENT }

/** The page's one list: the hero, the action band, the sticky tab strip, then the tab's rows. */
internal const val PAGE_ITEM_HERO = 0
internal const val PAGE_ITEM_TABS = 2
internal const val PAGE_ITEM_FIRST_ROW = 3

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

/** One fact on the page: a row title, what it says, and what A does on it when it does anything. */
internal data class PageFact(
    val title: String,
    val value: String? = null,
    val subtitle: String? = null,
    val onActivate: (() -> Unit)? = null,
    /** The long form of the row (a full path, a link): on the detail strip while the row is selected. */
    val tip: String? = null,
    /**
     * The tab this row lives on, said by every row that makes one: a row is never placed by matching its title,
     * so renaming a row cannot move it, and a new row cannot land on a tab by accident (mytop-project/tracker#678).
     */
    val tab: PageTab,
    /** What Select does on this row (a copy's Options); null for a row that has none. */
    val onOptions: (() -> Unit)? = null,
    /** An on/off row's state, drawn as a switch (show, then say: mytop-project/tracker#738); null for any other row. */
    val on: Boolean? = null,
    /** The value is a place: one line, cut in the middle so the folder at its end shows (mytop-project/tracker#672). */
    val path: Boolean = false,
    /** A state drawn as its glyph beside the title (synced, offline, working); null for none. */
    val mark: dev.droidtop.library.settings.StatusMark? = null,
    /** A value typed in the row itself (no editor, no panel: mytop-project/tracker#954 item 12); A puts the cursor in it. */
    val typed: Typed? = null,
) {
    /** What a typed fact starts from, its hint while blank, and what takes the text when the person is done. */
    class Typed(val initial: String, val hint: String, val onDone: (String) -> Unit)
}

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

/**
 * The band's buttons: the dropdown beside Play when runner rows are available ([hasRunWith]), Edit
 * metadata only on a page that has metadata to edit ([hasEditMetadata]). Pure.
 */
internal fun pageButtons(hasEditMetadata: Boolean, hasRunWith: Boolean = false): List<PageButton> =
    PageButton.values().filter {
        (it != PageButton.EDIT_METADATA || hasEditMetadata) && (it != PageButton.RUN_WITH || hasRunWith)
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
 * Whether the X hint names the primary verb: not while the cursor is on the primary action, where A already says it
 * (mytop-project/tracker#660: "A Play" and "X Play" side by side, one action named twice in a bar that runs short in
 * portrait). X still plays from there; the bar just names it once. Pure.
 */
internal fun xNamesPlay(zone: PageZone, button: PageButton): Boolean = !(zone == PageZone.ACTIONS && button == PageButton.PRIMARY)

internal fun pageActionLabel(button: PageButton, primaryVerb: String): String = when (button) {
    PageButton.PRIMARY -> primaryVerb
    PageButton.RUN_WITH -> RUN_WITH
    PageButton.EDIT_METADATA -> EDIT_METADATA
    PageButton.OPTIONS -> OPTIONS
    PageButton.FAVOURITE -> "Favourite"
}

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
private fun PageHero(entry: LibraryEntry, statuses: List<PageStatus>) {
    GamingPageHero(
        title = GameNaming.displayName(entry.title),
        hero = entry.heroArt().landscape,
        cover = entry.artworkUri,
        logo = entry.logoUri,
        status = { modifier -> if (statuses.isNotEmpty()) PageStatusRow(statuses, modifier) },
    ) { model, label, scale, alignment, modifier, onWidth ->
        AsyncImage(
            model = model,
            contentDescription = label,
            contentScale = scale,
            alignment = alignment,
            modifier = modifier,
            onSuccess = { state -> onWidth?.invoke(state.painter.intrinsicSize.width) },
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
    return listOfNotNull(
        if (play.ready) {
            PageStatus(
                PageStatusKind.READY,
                runsWith?.takeIf { it.isNotBlank() }?.let { "Ready to ${kind.verb} with $it" } ?: "Ready to ${kind.verb}",
                PageStatusTone.GOOD,
            )
        } else {
            PageStatus(PageStatusKind.READY, "Not ready to ${kind.verb}: " + play.detail.ifBlank { play.verb }, PageStatusTone.WAITING)
        },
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

/** The status row's glyphs, each saying its words to a screen reader ([PageStatus.label]); nothing here is pressed. */
@Composable
private fun PageStatusRow(statuses: List<PageStatus>, modifier: Modifier = Modifier) {
    GamingPageStatusRow(
        statuses.map { status ->
            GamingPageStatus(status.label, status.tone) { tint, glyphSize ->
                val mark = status.mark
                if (mark != null) {
                    dev.droidtop.ui.shared.StatusGlyph(mark, MenuTokens.Accent, size = glyphSize)
                } else {
                    Icon(status.kind.glyph(), contentDescription = null, tint = tint, modifier = Modifier.size(glyphSize))
                }
            }
        },
        modifier,
    )
}

/** Each kind's glyph, from the outlined set the catalog and the state glyphs are drawn in. */
private fun PageStatusKind.glyph(): androidx.compose.ui.graphics.vector.ImageVector = when (this) {
    PageStatusKind.READY -> Icons.Outlined.SportsEsports
    PageStatusKind.UPDATE -> Icons.Outlined.SystemUpdate
    PageStatusKind.CLOUD_SAVES -> Icons.Outlined.Cloud
    PageStatusKind.SAVES -> Icons.Outlined.Save
    PageStatusKind.ACHIEVEMENTS -> Icons.Outlined.EmojiEvents
    PageStatusKind.NOT_SCRAPED -> Icons.Outlined.Image
}
