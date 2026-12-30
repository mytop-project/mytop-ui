package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.layout.LayoutCoordinates
import dev.droidtop.shell.gamepad.ActionRow
import dev.droidtop.shell.gamepad.ActionSheetItem
import dev.droidtop.shell.gamepad.AnchorRect
import dev.droidtop.shell.gamepad.CatalogDetailStrip
import dev.droidtop.shell.gamepad.GamingDetailFactRow
import dev.droidtop.shell.gamepad.detailText
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.LocalValueColumnWidth
import dev.droidtop.shell.gamepad.rememberGamingValueColumnWidth
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.HintBinding
import dev.droidtop.shell.gamepad.input.LocalShellMenus
import dev.droidtop.shell.gamepad.input.menuStep
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.input.ownPadButtons
import dev.droidtop.shell.gamepad.keepInView
import dev.droidtop.shell.gamepad.requestFocusWhenAttached
import dev.droidtop.shell.gamepad.showsShoulderGlyphs
import dev.droidtop.ui.shared.holdKeyFocus

/** The detail layout and its controller cursor, with platform services supplied by the host. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun <Mark> GamingGamePageFrame(
    pageId: String,
    primaryAction: GamingPrimaryAction,
    primaryShortcutAvailable: Boolean,
    favourite: Boolean,
    strip: List<StripFact>,
    rowsByTab: Map<PageTab, List<GamingPageFact<Mark>>>,
    doneLabel: String,
    optionsHint: String,
    hero: @Composable () -> Unit,
    editMetadataRows: ((() -> Unit) -> List<ActionSheetItem>)?,
    optionsRows: (() -> Unit) -> List<ActionRow>,
    runWithRows: ((() -> Unit) -> List<ActionRow>)?,
    onPrimary: () -> Unit,
    onToggleFavorite: () -> Unit,
    onGameMenu: (() -> Unit)?,
    onBack: () -> Unit,
    focusLabel: String,
    modifier: Modifier = Modifier,
    onPlayPlaced: (LayoutCoordinates) -> Unit = {},
    onCursorMoved: () -> Unit = {},
    onMove: () -> Unit = {},
    onTabChanged: () -> Unit = {},
    ground: Modifier = Modifier,
    declareHints: @Composable (List<HintBinding>) -> Unit,
    anchorFor: @Composable (MutableState<AnchorRect?>) -> Modifier,
    transientMenu: @Composable (AnchorRect?, String, List<ActionSheetItem>, () -> Unit) -> Unit,
    rowModifier: @Composable (GamingPageFact<Mark>) -> Modifier = { Modifier },
    titleAdornment: (@Composable (Mark) -> Unit)? = null,
    editField: @Composable (String, String, String, (String) -> Unit) -> Unit,
    /** A menu or viewer of the host's own is drawn over the page: the page lets it keep the cursor, and takes it back after. */
    overlayOpen: Boolean = false,
    /** Said with the tab shown, on opening and after each tab change. */
    onTabShown: (PageTab) -> Unit = {},
    /** Whether the cursor rests on the primary button with nothing drawn over the page, each time that changes. */
    onPrimaryFocus: (Boolean) -> Unit = {},
    /** Opens the Options menu once, as the page opens (a "Game options" shortcut taken from a list). */
    openOptions: Boolean = false,
    artLed: Boolean = false,
) {
    val window = LocalShellWindow.current
    val tabs = PageTab.entries
    val hasEditMetadata = editMetadataRows != null
    val hasRunWith = runWithRows != null
    val buttons = remember(hasEditMetadata, hasRunWith) { pageButtons(hasEditMetadata, hasRunWith) }
    var editOpen by remember(pageId) { mutableStateOf(false) }
    var optionsOpen by remember(pageId) { mutableStateOf(openOptions) }
    var runWithOpen by remember(pageId) { mutableStateOf(false) }
    val editAnchor = remember { mutableStateOf<AnchorRect?>(null) }
    val optionsAnchor = remember { mutableStateOf<AnchorRect?>(null) }
    val runWithAnchor = remember { mutableStateOf<AnchorRect?>(null) }

    // ONE cursor in three zones: the buttons, the tabs, the tab's rows.
    var zone by remember(pageId) { mutableStateOf(PageZone.ACTIONS) }
    var actionCursor by remember(pageId) { mutableStateOf(PageButton.PRIMARY) }
    val pageTabs = rememberGamingPageTabsState(pageId)
    val tab = pageTabs.index
    var row by remember(pageId) { mutableIntStateOf(0) }
    // The fact typed in its own row, by its index on the tab shown (PageFact.typed); null while none is.
    var typingRow by remember(pageId) { mutableStateOf<Int?>(null) }
    var heldStep by remember { mutableStateOf(false) }
    val current = rowsByTab[tabs[tab]].orEmpty()
    val rowKeys = gamingFactRowKeys("fact:$tab", current)
    val previousRowKeys = remember(pageId, tab) { mutableStateOf(rowKeys) }
    LaunchedEffect(rowKeys) {
        val previous = previousRowKeys.value
        val active = previous.getOrNull(row)
        val retained = active?.let(rowKeys::indexOf)?.takeIf { it >= 0 }
        row = retained ?: row.coerceIn(0, current.lastIndex.coerceAtLeast(0))
        if (zone == PageZone.CONTENT && current.isEmpty()) zone = PageZone.TABS
        typingRow = typingRow?.let { index ->
            previous.getOrNull(index)?.let(rowKeys::indexOf)?.takeIf { it >= 0 }
        }
        previousRowKeys.value = rowKeys
    }
    val selectedButton = actionCursor.takeIf { it in buttons } ?: PageButton.PRIMARY
    LaunchedEffect(buttons) {
        if (actionCursor !in buttons) actionCursor = PageButton.PRIMARY
        if (PageButton.RUN_WITH !in buttons) runWithOpen = false
        if (PageButton.EDIT_METADATA !in buttons) editOpen = false
    }
    // ONE scrolling page, as Steam's: the hero, the play row, the tab strip
    // (sticky: it pins to the top once rows pass under it) and the tab's rows.
    val listState = rememberLazyListState()
    val focus = remember { FocusRequester() }
    val pageCanTakeFocus = typingRow == null && !runWithOpen && !editOpen && !optionsOpen && !overlayOpen
    LaunchedEffect(pageCanTakeFocus) {
        if (pageCanTakeFocus) requestFocusWhenAttached(focus, focusLabel)
    }
    val tabShown by rememberUpdatedState(onTabShown)
    LaunchedEffect(pageId, pageTabs.selected) { tabShown(pageTabs.selected) }
    val primaryFocus by rememberUpdatedState(onPrimaryFocus)
    val primaryFocused = zone == PageZone.ACTIONS && selectedButton == PageButton.PRIMARY && pageCanTakeFocus
    LaunchedEffect(pageId, primaryFocused) { primaryFocus(primaryFocused) }
    val cursorMoved by rememberUpdatedState(onCursorMoved)
    LaunchedEffect(zone, row, tab) { cursorMoved() }
    // The art-led action item contains both the controls and a potentially tall facts panel.
    // Treating that whole item as focused pulls its artwork/title offscreen just to reveal
    // non-interactive facts. Return to the hero once when entering Actions; the action
    // band's selected-button BringIntoViewRequester then reveals the actual control only.
    // A live fact refresh must not reset the scroll of someone reading below the controls.
    LaunchedEffect(pageId, zone, artLed) {
        if (artLed && zone == PageZone.ACTIONS) {
            listState.scrollToItem(DefaultGamingPagePositions.hero)
        }
    }
    LaunchedEffect(zone, row, tab, current.size, artLed) {
        when (zone) {
            // Legacy Retro keeps its existing hero-following behavior.
            PageZone.ACTIONS -> if (!artLed) listState.keepInView(
                DefaultGamingPagePositions.hero, animate = !heldStep,
            )
            PageZone.TABS -> listState.keepInView(DefaultGamingPagePositions.tabs, animate = !heldStep)
            PageZone.CONTENT -> if (current.isNotEmpty()) {
                listState.keepInView(
                    DefaultGamingPagePositions.firstRow + row.coerceIn(0, current.lastIndex),
                    animate = !heldStep,
                    under = DefaultGamingPagePositions.tabs,
                )
            }
        }
    }
    val pageActions = GamingPageActions(
        onPrimary = onPrimary,
        primaryAvailable = primaryAction.pressable,
        primaryShortcutAvailable = primaryAction.pressable || primaryShortcutAvailable,
        onFavourite = onToggleFavorite,
        onOptions = { optionsOpen = true },
        onRunWith = { runWithOpen = true },
        onEditMetadata = { editOpen = true },
    )
    val openGameMenu: () -> Unit = onGameMenu ?: { optionsOpen = true }

    // L1/R1, Left/Right on the strip, and a tap: one tab change.
    fun selectTab(next: Int) {
        if (pageTabs.select(next)) {
            typingRow = null
            onTabChanged()
        }
        row = 0
        if (zone == PageZone.CONTENT && rowsByTab[pageTabs.selected].isNullOrEmpty()) zone = PageZone.TABS
    }

    val shoulderGlyphs = window.showsShoulderGlyphs()
    val shellMenus = LocalShellMenus.current

    // The shell's one footer names this page's buttons (a layer on the hint
    // bar); the page draws no hint row of its own. L1/R1 are named by the
    // glyphs at the tab strip's ends.
    val verb = primaryAction.verb
    val hints = remember(zone, selectedButton, row, tab, verb, primaryAction.pressable, primaryShortcutAvailable, current, optionsHint) {
        gamePageHints(
            confirmLabel = if (zone == PageZone.ACTIONS) pageActionLabel(selectedButton, verb) else "Select",
            confirmAvailable = {
                when (zone) {
                    PageZone.ACTIONS -> selectedButton != PageButton.PRIMARY || primaryAction.pressable
                    PageZone.TABS -> current.isNotEmpty()
                    PageZone.CONTENT -> current.getOrNull(row)?.let { it.onActivate != null || it.typed != null } == true
                }
            },
            primaryVerb = verb,
            primaryAvailable = {
                if (primaryAction.pressable) xNamesPlay(zone, selectedButton) else primaryShortcutAvailable
            },
            optionsLabel = optionsHint,
            rowOptionsAvailable = { zone == PageZone.CONTENT && current.getOrNull(row)?.onOptions != null },
        )
    }
    declareHints(hints)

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
                val handledShortcut = pageActions.shortcut(
                    action = press.action,
                    onStepTab = { selectTab(pageTabs.index + it) },
                    onOptionsShortcut = openGameMenu,
                    onSelectedRowOptions = current.getOrNull(row)
                        ?.takeIf { zone == PageZone.CONTENT }?.onOptions,
                )
                if (handledShortcut) return@onPad true
                when (press.action) {
                    GamepadAction.UP, GamepadAction.DOWN -> {
                        val next = stepGamePageCursor(zone, row, current.size, press.action, press.repeat)
                        if (next != GamePageCursor(zone, row)) {
                            onMove()
                            zone = next.zone
                            row = next.row
                        }
                    }
                    GamepadAction.LEFT, GamepadAction.RIGHT -> {
                        val step = if (press.action == GamepadAction.LEFT) -1 else 1
                        when (zone) {
                            PageZone.ACTIONS -> {
                                val index = buttons.indexOf(selectedButton)
                                val next = menuStep(index, buttons.size, step)
                                if (next != index) onMove()
                                actionCursor = buttons[next]
                            }
                            PageZone.TABS -> selectTab(pageTabs.index + step)
                            PageZone.CONTENT -> return@onPad false
                        }
                    }
                    // A page in a window of its own never reaches the shell's root handler, so
                    // the two menu pills on the footer are answered here.
                    GamepadAction.START, GamepadAction.R2 -> shellMenus?.handle(press.action)
                    GamepadAction.A -> when (zone) {
                        PageZone.ACTIONS -> pageActions.press(selectedButton)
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
            .holdKeyFocus(focus, enabled = typingRow != null || pageCanTakeFocus)
            .then(ground),
    ) {
        // One value column for the tab, content-sized to its widest
        // value (docs/SPEC.md 7k), as the Settings catalog does.
        val valueColumnWidth = rememberGamingValueColumnWidth(current.mapNotNull { it.value })
        val listModifier = Modifier.weight(1f)
        CompositionLocalProvider(LocalValueColumnWidth provides valueColumnWidth) {
            GamingGamePageLayout(
                pageState = listState,
                pageTabs = pageTabs,
                groupTabsAtStart = artLed,
                modifier = listModifier,
                cursorOnTabs = zone == PageZone.TABS,
                shoulderGlyphs = shoulderGlyphs,
                onSelectTab = { index ->
                    zone = PageZone.TABS
                    selectTab(index)
                },
                hero = hero,
                actions = {
                    GamingPageActionBand(
                        primaryAction = primaryAction,
                        favourite = favourite,
                        buttons = buttons,
                        selectedButton = if (zone == PageZone.ACTIONS) selectedButton else null,
                        strip = strip,
                        portrait = window.portrait,
                        artLed = artLed,
                        onPlayPlaced = onPlayPlaced,
                        editModifier = anchorFor(editAnchor),
                        optionsModifier = anchorFor(optionsAnchor),
                        runWithModifier = anchorFor(runWithAnchor),
                        onPress = { which ->
                            zone = PageZone.ACTIONS
                            actionCursor = which
                            pageActions.press(which)
                        },
                    )
                },
            ) { selectedTab ->
                if (current.isEmpty()) {
                    item(key = "empty:${selectedTab.name}") {
                        GamingEmptyPageTab(selectedTab, doneLabel, alignStart = artLed)
                    }
                } else {
                    itemsIndexed(current, key = { index, _ -> rowKeys[index] }) { index, fact ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = window.edgePadding, vertical = MenuTokens.RowSpacing / 2),
                        ) {
                            val typed = fact.typed
                            if (typed != null && typingRow == index) {
                                editField(
                                    typed.initial,
                                    typed.hint,
                                    fact.title,
                                    { text ->
                                        typingRow = null
                                        typed.onDone(text)
                                    },
                                )
                            } else {
                                val mark = fact.mark
                                GamingDetailFactRow(
                                    fact = fact,
                                    selected = zone == PageZone.CONTENT && row == index,
                                    onSelect = {
                                        zone = PageZone.CONTENT
                                        row = index
                                        if (typed != null) typingRow = index else fact.onActivate?.invoke()
                                    },
                                    onLongClick = fact.onOptions?.let { options ->
                                        {
                                            zone = PageZone.CONTENT
                                            row = index
                                            options()
                                        }
                                    },
                                    uniformSummaryLines = if (fact.plainRow) null else if (fact.subtitle != null) 2 else 0,
                                    modifier = rowModifier(fact),
                                    titleAdornment = if (mark != null && titleAdornment != null) {
                                        { titleAdornment(mark) }
                                    } else null,
                                )
                            }
                        }
                    }
                }
            }
        }
        // The selected row in full, so no row has to grow to be read:
        // the whole description, a long value, where the facts came
        // from. Only while the cursor is in the rows.
        if (zone == PageZone.CONTENT && current.isNotEmpty()) {
            CatalogDetailStrip(current.getOrNull(row)?.detailText().orEmpty())
        }
    }
    // Edit metadata and Options, each beside its button (the owner, mytop-project/tracker#845: "Keep "edit metadata" as a
    // button, put "scrape" IN the edit metadata panel, and move the rest to an options menu").
    if (editOpen && editMetadataRows != null) {
        transientMenu(
            editAnchor.value,
            EDIT_METADATA,
            editMetadataRows { editOpen = false },
            { editOpen = false },
        )
    }
    if (optionsOpen) {
        transientMenu(
            optionsAnchor.value,
            OPTIONS,
            optionsRows { optionsOpen = false },
            { optionsOpen = false },
        )
    }
    // How it runs, at the arrow beside Play: where the choice is seen and made, not two menus deep (the owner,
    // 2026-11-27: "It should be under a dropdown arrow next to the "run button"").
    if (runWithOpen && runWithRows != null) {
        transientMenu(
            runWithAnchor.value,
            RUN_WITH,
            runWithRows { runWithOpen = false },
            { runWithOpen = false },
        )
    }
}

/** One fact on the page: a row title, what it says, and what A does on it when it does anything. */
data class GamingPageFact<out Mark>(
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
    val mark: Mark? = null,
    /** A value typed in the row itself (no editor, no panel: mytop-project/tracker#954 item 12); A puts the cursor in it. */
    val typed: Typed? = null,
    val plainRow: Boolean = false,
    val stableId: String? = null,
) {
    /** What a typed fact starts from, its hint while blank, and what takes the text when the person is done. */
    class Typed(val initial: String, val hint: String, val onDone: (String) -> Unit)
}

/** Keeps keyed facts attached to the same focus target as adjacent rows appear or disappear. */
internal fun gamingFactRowKeys(prefix: String, facts: List<GamingPageFact<*>>): List<String> {
    val occurrences = mutableMapOf<String, Int>()
    return facts.mapIndexed { index, fact ->
        val id = fact.stableId
        if (id == null) "$prefix:position:$index:${fact.title}"
        else {
            val occurrence = occurrences.getOrPut(id) { 0 }
            occurrences[id] = occurrence + 1
            "$prefix:fact:$occurrence:$id"
        }
    }
}

/** Overview facts available from both library adapters. Unknown installation state has no row. */
fun gamingOverviewFacts(
    description: String?,
    installed: Boolean?,
    platformsAndRunners: List<String> = emptyList(),
): List<GamingPageFact<Nothing>> = buildList {
    if (platformsAndRunners.isNotEmpty()) {
        add(GamingPageFact(
            "Platforms and runners", platformsAndRunners.distinct().joinToString(" · "),
            tab = PageTab.OVERVIEW, plainRow = true, stableId = "platforms",
        ))
    }
    if (!description.isNullOrBlank()) {
        add(GamingPageFact("About", subtitle = description, tab = PageTab.OVERVIEW, plainRow = true, stableId = "about"))
    }
    if (installed == false) {
        add(GamingPageFact("Install state", "Not installed", tab = PageTab.OVERVIEW, plainRow = true, stableId = "install-state"))
    }
}

/** A related asset or action supplied by the library adapter. */
fun gamingExtraFact(
    title: String,
    value: String? = null,
    subtitle: String? = null,
    tip: String? = null,
    onActivate: (() -> Unit)? = null,
) = GamingPageFact<Nothing>(
    title, value, subtitle, onActivate, tip = tip, tab = PageTab.EXTRAS, plainRow = true,
)
