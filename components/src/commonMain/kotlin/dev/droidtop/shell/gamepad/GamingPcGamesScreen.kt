package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import dev.droidtop.library.LibraryEntry
import dev.droidtop.shell.gamepad.GamingLibrarySortSheet
import dev.droidtop.shell.gamepad.GamingSortChoice
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.ShellLoading
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.ViewStrip
import dev.droidtop.shell.gamepad.gamingGridColumns
import dev.droidtop.shell.gamepad.gridDirection
import dev.droidtop.shell.gamepad.gridPadTarget
import dev.droidtop.shell.gamepad.host.LocalGamingHost
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.requestFocusWhenAttached

/** Where PC Games is, kept by the shell so it is where it was after a game's page. */
class GamingPcGamesState {
    /** 0 is Overview, then [GamingGridTab] in order. */
    var tab by mutableIntStateOf(0)
    var shelf by mutableIntStateOf(0)
    var item by mutableIntStateOf(0)
    var card by mutableIntStateOf(0)
    var shelfId: String? by mutableStateOf(null)
    var gameId: String? by mutableStateOf(null)
    val remembered = androidx.compose.runtime.mutableStateMapOf<String, ShelfItemFocus>()
    var cardFocus: ShelfItemFocus? by mutableStateOf(null)
    var sort by mutableStateOf(GamingGridSort.NAME)
    var sorting by mutableStateOf(false)
}

/**
 * PC Games (docs/SPEC.md 7i): Overview's shelves, then All games, Installed and Favourites as grids, changed with L1
 * and R1. Retro games are left out when the host has Retro Games ([dev.droidtop.shell.gamepad.host.GamingHost.systems]). A opens a game, X plays it, Y sorts a grid. B on a grid goes back to Overview. [onManage], when given, is
 * Select: what the host still does on screens of its own (adding games, filters).
 */
@Composable
fun GamingPcGamesScreen(
    state: GamingPcGamesState,
    now: Long,
    active: Boolean,
    onOpen: (LibraryEntry) -> Unit,
    onPlay: (LibraryEntry) -> Unit,
    modifier: Modifier = Modifier,
    onManage: (() -> Unit)? = null,
    cardSize: CardSize = CardSize.STANDARD,
) {
    val host = LocalGamingHost.current
    val games by host.library.games.collectAsState()
    // A host with Retro Games lists its retro games there, not here (mytop-project/tracker#1002 Design B).
    val systems = host.systems
    val list = remember(games, systems) { if (systems == null) games else games?.filterNot(systems::isRetro) }
    if (list == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ShellLoading() }
        return
    }
    val shelves = remember(list, now) { gamingPcOverviewShelves(list, now) }
    val grids = remember(list, state.sort) { GamingGridTab.entries.map { gamingGridGames(list, it, state.sort) } }
    val tab = state.tab.coerceIn(0, GamingGridTab.entries.size)
    val gridTab = GamingGridTab.entries.getOrNull(tab - 1)
    val gridGames = if (gridTab == null) emptyList() else grids[tab - 1]
    val card = state.cardFocus?.resolve(gridGames, LibraryEntry::id)
        ?: state.card.coerceIn(0, gridGames.lastIndex.coerceAtLeast(0))
    val (shelf, item) = shelfFocusAfter(
        shelves, state.shelfId, state.gameId, state.shelf, state.item,
        { it.id }, { it.games }, LibraryEntry::id,
    )
    val shelfGames = shelves.getOrNull(shelf)?.games.orEmpty()
    fun selectGame(row: Int, index: Int) {
        val selectedShelf = shelves.getOrNull(row) ?: return
        state.shelf = row
        state.item = index.coerceIn(0, selectedShelf.games.lastIndex.coerceAtLeast(0))
        state.shelfId = selectedShelf.id
        state.gameId = selectedShelf.games.getOrNull(state.item)?.id
        state.gameId?.let { state.remembered[selectedShelf.id] = ShelfItemFocus(it, state.item) }
    }
    fun selectRow(row: Int) {
        val target = shelves.getOrNull(row) ?: return
        selectGame(row, state.remembered[target.id]?.resolve(target.games, LibraryEntry::id) ?: 0)
    }
    fun selectCard(index: Int) {
        state.card = index.coerceIn(0, gridGames.lastIndex.coerceAtLeast(0))
        state.cardFocus = gridGames.getOrNull(state.card)?.let { ShelfItemFocus(it.id, state.card) }
    }
    LaunchedEffect(shelves.map { it.id to it.games.map(LibraryEntry::id) }) {
        if (shelves.isNotEmpty()) selectGame(shelf, item)
    }
    LaunchedEffect(tab, gridGames.map(LibraryEntry::id)) {
        if (gridTab != null) selectCard(card)
    }

    val columnState = rememberLazyListState()
    val rows = remember { mutableMapOf<String, LazyListState>() }
    val gridState = rememberLazyGridState()
    val focus = remember { FocusRequester() }
    LaunchedEffect(active, state.sorting) { if (active && !state.sorting) requestFocusWhenAttached(focus, "PC Games") }
    LaunchedEffect(tab, shelf, item) {
        if (gridTab == null && shelves.isNotEmpty()) {
            rows[shelves[shelf].id]?.animateScrollToItem(item)
            columnState.animateScrollToItem(shelf)
        }
    }
    LaunchedEffect(tab, card) { if (gridTab != null && gridGames.isNotEmpty()) gridState.animateScrollToItem(card) }

    fun showTab(next: Int) {
        val to = next.coerceIn(0, GamingGridTab.entries.size)
        if (to != state.tab) {
            state.tab = to
            state.card = 0
            state.cardFocus = null
        }
    }

    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().focusRequester(focus).onPad { press ->
                val current = if (gridTab == null) shelfGames.getOrNull(item) else gridGames.getOrNull(card)
                when (press.action) {
                    GamepadAction.L -> showTab(tab - 1)
                    GamepadAction.R -> showTab(tab + 1)
                    GamepadAction.A -> current?.let(onOpen) ?: return@onPad false
                    GamepadAction.X -> current?.let(onPlay) ?: return@onPad false
                    GamepadAction.Y -> if (gridTab != null) state.sorting = true else return@onPad false
                    GamepadAction.SELECT -> onManage?.invoke() ?: return@onPad false
                    GamepadAction.BACK, GamepadAction.B -> if (gridTab != null) showTab(0) else return@onPad false
                    GamepadAction.UP, GamepadAction.DOWN, GamepadAction.LEFT, GamepadAction.RIGHT -> {
                        if (gridTab == null) {
                            when (press.action) {
                                GamepadAction.LEFT -> selectGame(shelf, item - 1)
                                GamepadAction.RIGHT -> selectGame(shelf, item + 1)
                                GamepadAction.UP -> if (shelf > 0) selectRow(shelf - 1)
                                else -> if (shelf < shelves.lastIndex) selectRow(shelf + 1)
                            }
                        } else {
                            val direction = gridDirection(press.action) ?: return@onPad false
                            val columns = gridState.layoutInfo.gamingGridColumns(gridGames.size)
                            gridPadTarget(card, gridGames.size, columns, direction)?.let(::selectCard)
                        }
                    }
                    else -> return@onPad false
                }
                true
            }.focusable(),
        ) {
            ViewStrip(
                labels = listOf("Overview") + GamingGridTab.entries.mapIndexed { index, it -> "${it.label} · ${grids[index].size}" },
                active = tab,
                focused = null,
                pill = null,
                onSelect = ::showTab,
                onClearPill = {},
            )
            when {
                gridTab == null && shelves.isEmpty() -> EmptyLine("No games yet.")
                gridTab == null -> GamingShelves(
                    shelves = shelves,
                    shelfId = { it.id },
                    shelfHeading = { it.title },
                    entries = { it.games },
                    entryId = LibraryEntry::id,
                    cardSize = cardSize,
                    cursorShelf = shelf,
                    cursorItem = item,
                    headingFocused = false,
                    rememberedItem = { id -> shelves.firstOrNull { it.id == id }?.let { state.remembered[id]?.resolve(it.games, LibraryEntry::id) } },
                    columnState = columnState,
                    rowState = { id -> rows.getOrPut(id) { LazyListState() } },
                    onOpenShelf = {},
                    homeBand = null,
                    homeStrip = null,
                    destinations = null,
                    capsule = { shelfIndex, itemIndex, entry, selected, width, aspect, hero ->
                        GamingEntryCapsule(entry, now, selected, width, aspect, hero) {
                            selectGame(shelfIndex, itemIndex)
                            onOpen(entry)
                        }
                    },
                )
                gridGames.isEmpty() -> EmptyLine(
                    when (gridTab) {
                        GamingGridTab.ALL -> "No games yet."
                        GamingGridTab.INSTALLED -> "Nothing is installed yet."
                        GamingGridTab.FAVOURITES -> "Press Y on a game's page to add it to your favourites."
                    },
                )
                else -> GamingLibraryGrid(
                    modifier = Modifier.weight(1f),
                    entries = gridGames,
                    state = gridState,
                    cardSize = cardSize,
                    gridTop = 12.dp,
                    entryKey = LibraryEntry::id,
                ) { index, entry, width ->
                    GamingEntryCapsule(entry, now, index == card, width, CAPSULE_ASPECT, hero = false) {
                        selectCard(index)
                        onOpen(entry)
                    }
                }
            }
            if (gridTab != null) gridGames.getOrNull(card)?.let { entry ->
                GamingGameContext(
                    title = entry.title,
                    facts = gamingLibraryEntryFacts(entry),
                    focused = true,
                )
            }
        }
        if (state.sorting) {
            GamingLibrarySortSheet(
                choices = GamingGridSort.entries.map { GamingSortChoice(it.title, it.order) },
                current = state.sort.ordinal,
                onChoose = {
                    state.sort = GamingGridSort.entries[it]
                    state.sorting = false
                },
                onDismiss = { state.sorting = false },
            )
        }
    }
}

@Composable
private fun EmptyLine(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = MenuTokens.OnSurfaceMuted, style = TypeRole.body)
    }
}
