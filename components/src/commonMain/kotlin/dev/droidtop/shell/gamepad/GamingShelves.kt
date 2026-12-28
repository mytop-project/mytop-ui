package dev.droidtop.shell.gamepad.pc

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import dev.droidtop.shell.gamepad.Corners
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.ShellChip
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.focusRing
import dev.droidtop.shell.gamepad.padRow
import dev.droidtop.shell.gamepad.rise
import dev.droidtop.ui.shared.Motion

@Composable
fun <Shelf, Entry> GamingShelves(
    shelves: List<Shelf>,
    shelfId: (Shelf) -> String,
    shelfHeading: (Shelf) -> String,
    entries: (Shelf) -> List<Entry>,
    entryId: (Entry) -> String,
    cardSize: CardSize,
    cursorShelf: Int?,
    cursorItem: Int,
    headingFocused: Boolean,
    rememberedItem: (String) -> Int?,
    columnState: LazyListState,
    rowState: (String) -> LazyListState,
    onOpenShelf: (Shelf) -> Unit,
    homeBand: (@Composable () -> Unit)?,
    homeStrip: (@Composable () -> Unit)?,
    destinations: (@Composable (Modifier) -> Unit)?,
    emptyMessage: String? = null,
    canOpenShelf: (Shelf) -> Boolean = { false },
    capsule: @Composable (Int, Int, Entry, Boolean, Dp, Float, Boolean) -> Unit,
) {
    val window = LocalShellWindow.current
    val width = capsuleWidth(cardSize)
    val heroCardWidth = heroWidth(width)
    // The shelves rise in one after another when the page first appears
    // (docs/SPEC.md "Gaming motion and focus"); a shelf scrolled back into
    // view later is simply there.
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(Motion.ms(Motion.RiseMs + Motion.riseDelay(Motion.RiseMaxSteps)))
        entered = true
    }
    Column(Modifier.fillMaxSize()) {
        homeBand?.invoke()
        LazyColumn(
            state = columnState,
            // What is left under the band, not the whole page: the full height ran the list's end off the screen, where
            // a row the cursor reached counted as shown and was never scrolled to (mytop-project/tracker#616).
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(
                top = Space.Sm,
                bottom = Space.Lg,
            ),
            // Steam's home spacing: 24dp between shelves, 12dp between capsules.
            verticalArrangement = Arrangement.spacedBy(Space.Xl),
        ) {
            // Home with nothing played or added yet: the strip and Your library still hold the cursor.
            if (homeStrip != null && shelves.isEmpty()) {
                item(key = "home-strip") {
                    Column(verticalArrangement = Arrangement.spacedBy(Space.Md)) {
                        if (emptyMessage != null) GamingShelfEmptyMessage(emptyMessage)
                        homeStrip()
                    }
                }
            }
            if (shelves.isEmpty() && emptyMessage != null && homeStrip == null && destinations == null) {
                item(key = "home-empty") { GamingShelfEmptyMessage(emptyMessage) }
            }
            shelves.forEachIndexed { shelfIndex, shelf ->
                val id = shelfId(shelf)
                item(key = id) {
                    val onThisShelf = cursorShelf == shelfIndex
                    // The feature shelf has its own theme-derived wash, not a new palette or a
                    // full-screen image decode. Artwork remains the focal point and the other
                    // shelves remain visually quiet. This is shared by Android and desktop.
                    val featureWash = if (shelfIndex == 0) {
                        Modifier.fillMaxWidth().background(
                            Brush.verticalGradient(listOf(MenuTokens.Card.copy(alpha = 0.72f), MenuTokens.Ground.copy(alpha = 0f))),
                        ).padding(vertical = Space.Md)
                    } else Modifier
                    Column((if (entered) Modifier else Modifier.rise(shelfIndex)).then(featureWash)) {
                        // The hero row of what was being played carries no heading,
                        // as the Deck's recent row has none: the hero card's own
                        // caption ("Played today · 2 h") says what the row is.
                        // Steam's shelf heading: the heading weight, quieter until
                        // the cursor is on the shelf.
                        // Home's games row is headed "Recent games" (the final design on tracker#485, B.2).
                        if (homeStrip != null || !(shelfIndex == 0 && id == SHELF_CONTINUE)) Text(
                            shelfHeading(shelf),
                            color = if (onThisShelf) MenuTokens.OnSurface else MenuTokens.OnSurfaceMuted,
                            style = TypeRole.screenTitle,
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            modifier = Modifier
                                .padding(
                                    start = window.edgePadding,
                                    end = window.edgePadding,
                                    bottom = Space.Sm,
                                )
                                .focusRing(onThisShelf && headingFocused, dev.droidtop.shell.gamepad.Corners.Crisp)
                                .then(if (canOpenShelf(shelf)) Modifier.padRow { onOpenShelf(shelf) } else Modifier),
                        )
                        val heroAt = heroItem(onThisShelf, cursorItem, rememberedItem(id))
                        LazyRow(
                            state = rowState(id),
                            contentPadding = PaddingValues(horizontal = window.edgePadding),
                            horizontalArrangement = Arrangement.spacedBy(Space.Md),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            itemsIndexed(entries(shelf), key = { _, entry -> entryId(entry) }) { itemIndex, entry ->
                                // The card under the cursor on the first shelf widens into a
                                // landscape hero card (docs/SPEC.md 7i, "Home art"); the width
                                // moves, the height stays the capsules', so the row keeps one baseline.
                                val hero = isHeroCard(shelfIndex, itemIndex, heroAt)
                                val cardWidth by animateDpAsState(if (hero) heroCardWidth else width, Motion.focus(), label = "hero width")
                                capsule(
                                    shelfIndex, itemIndex, entry,
                                    onThisShelf && !headingFocused && cursorItem == itemIndex,
                                    cardWidth, CAPSULE_ASPECT * (cardWidth / width), hero,
                                )
                            }
                        }
                    }
                }
                // Home's strip sits under the games row (docs/SPEC.md 7i, "Home"), as an item of its own, so following
                // the cursor along the games row never scrolls to the strip and back ([HomeColumn]).
                if (homeStrip != null && homeMovesToStrip(shelfIndex, down = true)) item(key = "home-strip") { homeStrip() }
            }
            // Home's way to the libraries: the Retro and PC menus, the last stop of
            // the one list rather than a bar above it.
            if (destinations != null) item(key = "home-destinations") {
                Column(verticalArrangement = Arrangement.spacedBy(Space.Md)) {
                    if (shelves.isEmpty() && homeStrip == null && emptyMessage != null) GamingShelfEmptyMessage(emptyMessage)
                    destinations(if (entered) Modifier else Modifier.rise(shelves.size))
                }
            }
        }
    }
}

@Composable
private fun GamingShelfEmptyMessage(message: String) {
    Text(
        message,
        modifier = Modifier.fillMaxWidth().padding(horizontal = LocalShellWindow.current.edgePadding),
        color = MenuTokens.OnSurfaceMuted,
        style = TypeRole.body,
        textAlign = TextAlign.Center,
    )
}

/**
 * Home's large library destinations. A host can supply focus modifiers for its native controls. The tiles wrap onto
 * a second line when they don't fit, as at a large Interface size: in one row the last tile was squeezed to a clipped
 * dot (tracker#656, rig check 2026-11-05 at 150%).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamingHomeDestinations(
    labels: List<String>,
    onOpen: (Int) -> Unit,
    modifier: Modifier = Modifier,
    selected: Int? = null,
    tileModifier: (Int) -> Modifier = { Modifier },
    heading: String = "Browse",
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = LocalShellWindow.current.edgePadding),
        verticalArrangement = Arrangement.spacedBy(Space.Sm),
    ) {
        Text(heading, style = TypeRole.screenTitle, color = MenuTokens.OnSurface)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(Space.Md),
            verticalArrangement = Arrangement.spacedBy(Space.Md),
            modifier = Modifier.fillMaxWidth(),
        ) {
            labels.forEachIndexed { index, label ->
                ShellChip(
                    label,
                    modifier = tileModifier(index),
                    large = true,
                    selected = selected == index,
                    onClick = { onOpen(index) },
                )
            }
        }
    }
}

/** A remembered game is not the focused game when another Home/PC region owns the cursor. */
fun visibleGameShelfIndex(
    shelfIndex: Int,
    shelfCount: Int,
    stripFocused: Boolean = false,
    destinationsFocused: Boolean = false,
    activityFocused: Boolean = false,
    computersFocused: Boolean = false,
): Int? = shelfIndex.takeIf {
    it in 0 until shelfCount && !stripFocused && !destinationsFocused && !activityFocused && !computersFocused
}

private const val HOME_STRIP_SHELF_BOUNDARY = 1

/** Positions in the shelf column, accounting for the activity strip inserted after the first shelf. */
object HomeColumn {
    fun shelf(home: Boolean, shelf: Int): Int =
        if (home && shelf >= HOME_STRIP_SHELF_BOUNDARY) shelf + 1 else shelf

    fun strip(shelfCount: Int): Int = minOf(shelfCount, HOME_STRIP_SHELF_BOUNDARY)

    fun destinations(home: Boolean, shelfCount: Int): Int = if (home) shelfCount + 1 else shelfCount
}

/** The shelf reached by moving from the strip, if there is one in that direction. */
fun homeShelfFromStrip(shelfCount: Int, down: Boolean): Int? {
    val index = if (down) HOME_STRIP_SHELF_BOUNDARY else HOME_STRIP_SHELF_BOUNDARY - 1
    return index.takeIf { it < shelfCount }
}

/** Whether moving from this shelf in the given direction reaches the activity strip. */
fun homeMovesToStrip(shelfIndex: Int, down: Boolean): Boolean =
    shelfIndex == if (down) HOME_STRIP_SHELF_BOUNDARY - 1 else HOME_STRIP_SHELF_BOUNDARY

const val SHELF_CONTINUE = "continue"

/**
 * Which card of the first shelf is the hero card (docs/SPEC.md 7i, "Home
 * art"): the one under the cursor while the cursor is on that shelf, else the
 * one it was last on there ([remembered]), else the first, so the page opens
 * on the game most likely wanted and the card that widens is the one being
 * looked at (mytop-project/tracker#253). Pure.
 */
fun heroItem(cursorOnShelf: Boolean, cursorItem: Int, remembered: Int?): Int =
    if (cursorOnShelf) cursorItem else remembered ?: 0

/**
 * Whether a card is the hero card, drawn landscape: card [heroItem] of the
 * first shelf. Usually Continue playing's; on a library nothing has been
 * played from yet, whatever shelf leads, so the page always shows one large
 * piece of art. Pure.
 */
fun isHeroCard(shelfIndex: Int, itemIndex: Int, heroItem: Int = 0): Boolean =
    shelfIndex == 0 && itemIndex == heroItem
