package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import dev.droidtop.library.LibraryEntry
import dev.droidtop.shell.gamepad.GamingSection
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.displayName
import dev.droidtop.shell.gamepad.ShellLoading
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.host.GamingHomeCardTarget
import dev.droidtop.shell.gamepad.host.LocalGamingHost
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.requestFocusWhenAttached

/** Where Home's cursor is, kept by whoever shows Home so it is where it was after a game's page. */
class GamingHomeCursor {
    var shelf by mutableIntStateOf(0)
    var item by mutableIntStateOf(0)

    /** Where the cursor is on Home's column: a games shelf, the activity strip, or the destinations row. */
    var zone by androidx.compose.runtime.mutableStateOf(HomeZone.SHELF)
    var destination by mutableIntStateOf(0)
    val strip = GamingHomeStripCursor()
}

enum class HomeZone { SHELF, STRIP, DESTINATIONS }

/**
 * Home (docs/SPEC.md 7i): the shelves of the games the host's library holds, with the controller's cursor.
 * A opens a game ([onOpen]); X starts it ([onPlay]). [active] is false while a menu is over the page, and the page
 * takes the cursor back when it closes.
 */
@Composable
fun GamingHomeScreen(
    now: Long,
    active: Boolean,
    onOpen: (LibraryEntry) -> Unit,
    onPlay: (LibraryEntry) -> Unit,
    modifier: Modifier = Modifier,
    cardSize: CardSize = CardSize.STANDARD,
    cursor: GamingHomeCursor = remember { GamingHomeCursor() },
    destinations: List<GamingSection> = emptyList(),
    onDestination: (GamingSection) -> Unit = {},
) {
    val host = LocalGamingHost.current
    val games by host.library.games.collectAsState()
    val list = games
    if (list == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ShellLoading() }
        return
    }
    val feed = host.homeFeed
    val shelves = remember(list, now) { gamingHomeShelves(list, emptyList(), now) }
    val shelf = cursor.shelf.coerceIn(0, shelves.lastIndex.coerceAtLeast(0))
    val games0 = shelves.getOrNull(shelf)?.games.orEmpty()
    val item = cursor.item.coerceIn(0, games0.lastIndex.coerceAtLeast(0))

    val news = feed?.news?.collectAsState()?.value.orEmpty()
    val downloads = feed?.downloads?.collectAsState()?.value.orEmpty()
    val friends = feed?.friends?.collectAsState()?.value
    val stripCursor = cursor.strip
    val tabKinds = homeActivityTabs(friendsAvailable = friends != null, hasDownloads = downloads.isNotEmpty(), keep = stripCursor.tab)
    if (stripCursor.tab !in tabKinds) stripCursor.selectTab(0, tabKinds)
    fun cardsOf(kind: HomeTabKind) = when (kind) {
        HomeTabKind.WHATS_NEW -> news
        HomeTabKind.DOWNLOADS -> downloads
        HomeTabKind.FRIENDS -> friends.orEmpty()
    }
    fun keyOf(kind: HomeTabKind) = when (kind) {
        HomeTabKind.WHATS_NEW -> "news"
        HomeTabKind.DOWNLOADS -> "downloads"
        HomeTabKind.FRIENDS -> "friends"
    }
    val stripTabs = tabKinds.map { GamingHomeStripTab(it.label(cardsOf(it).size), cardsOf(it), it.empty) }
    val activeCards = cardsOf(stripCursor.tab)
    LaunchedEffect(activeCards.map { it.id }, stripCursor.tab) { stripCursor.reconcileCards(activeCards.map { it.id }) }
    val stripState = rememberLazyListState()
    LaunchedEffect(stripCursor.card, stripCursor.tab) { if (activeCards.isNotEmpty()) stripState.animateScrollToItem(stripCursor.card) }

    val hasStrip = feed != null
    val hasDestinations = destinations.isNotEmpty()
    // The column top to bottom: the shelves, the strip after the first, the destinations last.
    val order = buildList {
        shelves.indices.forEach { add(HomeZone.SHELF to it) }
        if (hasStrip) add(minOf(shelves.size, 1), HomeZone.STRIP to 0)
        if (hasDestinations) add(HomeZone.DESTINATIONS to 0)
    }
    val zone = if (order.none { it.first == cursor.zone }) HomeZone.SHELF else cursor.zone

    val columnState = rememberLazyListState()
    val rows = remember { mutableMapOf<String, LazyListState>() }
    val focus = remember { FocusRequester() }
    LaunchedEffect(active) { if (active) requestFocusWhenAttached(focus, "Home") }
    LaunchedEffect(zone, shelf, item) {
        shelves.getOrNull(shelf)?.let { rows[it.id]?.animateScrollToItem(item) }
        val at = order.indexOfFirst { it.first == zone && (zone != HomeZone.SHELF || it.second == shelf) }
        if (at >= 0) columnState.animateScrollToItem(at)
    }

    // A card that stands for a game or a section opens it here; any other is the host's to open.
    fun openCard(cardId: String) {
        val tab = keyOf(stripCursor.tab)
        when (val target = feed?.target(tab, cardId)) {
            is GamingHomeCardTarget.Game -> list.firstOrNull { it.id == target.id }?.let(onOpen) ?: feed?.open(tab, cardId)
            is GamingHomeCardTarget.Section -> onDestination(target.section)
            null -> feed?.open(tab, cardId)
        }
    }

    fun move(down: Boolean) {
        val at = order.indexOfFirst { it.first == zone && (zone != HomeZone.SHELF || it.second == shelf) }
        val next = order.getOrNull(at + if (down) 1 else -1) ?: return
        cursor.zone = next.first
        if (next.first == HomeZone.SHELF) cursor.shelf = next.second
    }

    Column(
        modifier.fillMaxSize().focusRequester(focus).onPad { press ->
            val current = games0.getOrNull(item)
            when (press.action) {
                GamepadAction.UP -> move(down = false)
                GamepadAction.DOWN -> move(down = true)
                GamepadAction.LEFT, GamepadAction.RIGHT -> {
                    val step = if (press.action == GamepadAction.LEFT) -1 else 1
                    when (zone) {
                        HomeZone.SHELF -> cursor.item = (item + step).coerceIn(0, games0.lastIndex.coerceAtLeast(0))
                        HomeZone.STRIP -> stripCursor.stepCard(step, activeCards.size)
                        HomeZone.DESTINATIONS -> cursor.destination = (cursor.destination + step).coerceIn(0, destinations.lastIndex)
                    }
                }
                GamepadAction.L, GamepadAction.R -> {
                    if (zone != HomeZone.STRIP) return@onPad false
                    stripCursor.stepTab(if (press.action == GamepadAction.L) -1 else 1, tabKinds)
                }
                GamepadAction.A -> when (zone) {
                    HomeZone.SHELF -> current?.let(onOpen) ?: return@onPad false
                    HomeZone.STRIP -> activeCards.getOrNull(stripCursor.card)?.let { openCard(it.id) } ?: return@onPad false
                    HomeZone.DESTINATIONS -> destinations.getOrNull(cursor.destination)?.let(onDestination) ?: return@onPad false
                }
                GamepadAction.X -> if (zone == HomeZone.SHELF) current?.let(onPlay) ?: return@onPad false else return@onPad false
                else -> return@onPad false
            }
            true
        }.focusable(),
        verticalArrangement = Arrangement.spacedBy(Space.Md),
    ) {
        if (shelves.isEmpty() && !hasStrip && !hasDestinations) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No games yet.", color = MenuTokens.OnSurfaceMuted, style = TypeRole.body)
            }
        } else {
            GamingShelves(
                shelves = shelves,
                shelfId = { it.id },
                shelfHeading = { it.title },
                entries = { it.games },
                entryId = LibraryEntry::id,
                cardSize = cardSize,
                cursorShelf = if (zone == HomeZone.SHELF && shelves.isNotEmpty()) shelf else null,
                cursorItem = item,
                headingFocused = false,
                rememberedItem = { null },
                columnState = columnState,
                rowState = { id -> rows.getOrPut(id) { LazyListState() } },
                onOpenShelf = {},
                homeBand = null,
                homeStrip = if (!hasStrip) null else ({
                    GamingHomeStrip(
                        tabs = stripTabs,
                        active = stripCursor.tabIndex(tabKinds),
                        selected = if (zone == HomeZone.STRIP) stripCursor.card else null,
                        state = stripState,
                        onTab = { index -> cursor.zone = HomeZone.STRIP; stripCursor.selectTab(index, tabKinds) },
                        onTapCard = { index ->
                            cursor.zone = HomeZone.STRIP
                            stripCursor.card = index
                            activeCards.getOrNull(index)?.let { openCard(it.id) }
                        },
                    )
                }),
                destinations = if (!hasDestinations) null else ({ rowModifier ->
                    GamingHomeDestinations(
                        labels = destinations.map { it.displayName() },
                        onOpen = { index -> cursor.zone = HomeZone.DESTINATIONS; cursor.destination = index; onDestination(destinations[index]) },
                        modifier = rowModifier,
                        selected = if (zone == HomeZone.DESTINATIONS) cursor.destination else null,
                    )
                }),
                capsule = { shelfIndex, itemIndex, entry, selected, width, aspect, hero ->
                    GamingEntryCapsule(
                        entry, now, selected, width, aspect, hero,
                        onTap = {
                            cursor.zone = HomeZone.SHELF
                            cursor.shelf = shelfIndex
                            cursor.item = itemIndex
                            onOpen(entry)
                        },
                    )
                },
            )
        }
    }
}

@Composable
internal fun GamingEntryCapsule(
    entry: LibraryEntry,
    now: Long,
    selected: Boolean,
    width: androidx.compose.ui.unit.Dp,
    aspect: Float,
    hero: Boolean,
    onTap: () -> Unit,
) {
    val artwork = LocalGamingHost.current.artwork
    val wide = entry.heroUri.takeIf { hero }
    GamingPcCapsule(
        id = entry.id,
        title = entry.title,
        kindLabel = if (entry.pcInfo != null) "PC game" else "Game",
        favorite = entry.favorite,
        art = artwork?.let { wide ?: entry.artworkUri.takeUnless { hero } },
        boxOverBlur = artwork?.let { entry.artworkUri },
        caption = gamingHeroCaption(now, entry.lastPlayedEpochMs, entry.playtimeSeconds),
        selected = selected,
        ring = selected,
        width = width,
        onTap = onTap,
        onLongPress = {},
        modifier = Modifier,
        hero = hero,
        aspect = aspect,
        nameUnder = false,
        onSelectedBounds = null,
        capsuleArt = { source, _, _, failed -> artwork?.Art(source, ContentScale.Crop, Modifier.matchParentSize(), failed) },
        softArt = { source -> artwork?.Art(source, ContentScale.Crop, Modifier.fillMaxSize(), {}) },
        portraitArt = { source, art -> artwork?.Art(source, ContentScale.Crop, art, {}) },
        badges = {},
    )
}
