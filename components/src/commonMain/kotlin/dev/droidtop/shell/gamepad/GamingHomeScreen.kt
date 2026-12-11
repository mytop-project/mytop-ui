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
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.ShellLoading
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.host.LocalGamingHost
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.requestFocusWhenAttached

/** Where Home's cursor is, kept by whoever shows Home so it is where it was after a game's page. */
class GamingHomeCursor {
    var shelf by mutableIntStateOf(0)
    var item by mutableIntStateOf(0)
}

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
) {
    val host = LocalGamingHost.current
    val games by host.library.games.collectAsState()
    val list = games
    if (list == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ShellLoading() }
        return
    }
    val shelves = remember(list, now) { gamingHomeShelves(list, emptyList(), now) }
    val shelf = cursor.shelf.coerceIn(0, shelves.lastIndex.coerceAtLeast(0))
    val games0 = shelves.getOrNull(shelf)?.games.orEmpty()
    val item = cursor.item.coerceIn(0, games0.lastIndex.coerceAtLeast(0))

    val columnState = rememberLazyListState()
    val rows = remember { mutableMapOf<String, LazyListState>() }
    val focus = remember { FocusRequester() }
    LaunchedEffect(active) { if (active) requestFocusWhenAttached(focus, "Home") }
    LaunchedEffect(shelf, item) {
        shelves.getOrNull(shelf)?.let { rows[it.id]?.animateScrollToItem(item) }
        if (shelves.isNotEmpty()) columnState.animateScrollToItem(shelf)
    }

    Column(
        modifier.fillMaxSize().focusRequester(focus).onPad { press ->
            val current = games0.getOrNull(item)
            when (press.action) {
                GamepadAction.LEFT -> cursor.item = (item - 1).coerceAtLeast(0)
                GamepadAction.RIGHT -> cursor.item = (item + 1).coerceAtMost(games0.lastIndex.coerceAtLeast(0))
                GamepadAction.UP -> cursor.shelf = (shelf - 1).coerceAtLeast(0)
                GamepadAction.DOWN -> cursor.shelf = (shelf + 1).coerceAtMost(shelves.lastIndex.coerceAtLeast(0))
                GamepadAction.A -> current?.let(onOpen) ?: return@onPad false
                GamepadAction.X -> current?.let(onPlay) ?: return@onPad false
                else -> return@onPad false
            }
            true
        }.focusable(),
        verticalArrangement = Arrangement.spacedBy(Space.Md),
    ) {
        if (shelves.isEmpty()) {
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
                cursorShelf = shelf,
                cursorItem = item,
                headingFocused = false,
                rememberedItem = { null },
                columnState = columnState,
                rowState = { id -> rows.getOrPut(id) { LazyListState() } },
                onOpenShelf = {},
                homeBand = null,
                homeStrip = null,
                destinations = null,
                capsule = { shelfIndex, itemIndex, entry, selected, width, aspect, hero ->
                    GamingEntryCapsule(
                        entry, now, selected, width, aspect, hero,
                        onTap = {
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
