package dev.droidtop.shell.gamepad.pc

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.ui.shared.Motion
import dev.droidtop.shell.gamepad.ShellChip
import dev.droidtop.shell.gamepad.ShoulderGlyph
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.fadeWhileMoreSideways
import dev.droidtop.shell.gamepad.keepInView

/** The page's tabs, in the order the strip draws them (docs/SPEC.md 7i, "The game page"). */
enum class PageTab(val label: String) {
    OVERVIEW("Overview"),
    VERSIONS("Versions"),
    // How the person has played it (the owner, mytop-project/tracker#845: an Activity tab).
    ACTIVITY("Activity"),
    EXTRAS("Extras"),
    DETAILS("Details"),
    // The source's own thread (the owner, mytop-project/tracker#845: "put a "show thread" tab"); its first post comes later.
    THREAD("Show thread"),
    ;

    /** What this tab says with no row, so an empty tab is an answer and not a blank, worded for what the person has [done]. Pure. */
    fun emptyLine(done: String = "played"): String = when (this) {
        OVERVIEW -> "Nothing known yet"
        VERSIONS -> "No versions"
        ACTIVITY -> "Not $done yet"
        EXTRAS -> "No extras"
        DETAILS -> "No details"
        THREAD -> "No thread linked"
    }
}

/** The detail tabs stop at the endpoints for shoulder buttons, arrow keys and pointer selection. */
fun pageTabIndex(requested: Int): Int = requested.coerceIn(0, PageTab.entries.lastIndex)

/** Tab selection and horizontal scrolling for a single game page. */
class GamingPageTabsState internal constructor(val scrollState: LazyListState) {
    var index by mutableIntStateOf(PageTab.OVERVIEW.ordinal)
        private set

    val selected: PageTab get() = PageTab.entries[index]

    fun select(
        requested: Int,
        pageState: LazyListState? = null,
        positions: GamingPagePositions = DefaultGamingPagePositions,
    ): Boolean {
        val next = pageTabIndex(requested)
        if (next == index) return false
        // When focus is managed by Compose, reset a scrolled tab body before the old row keys disappear.
        if (pageState != null && pageState.firstVisibleItemIndex > positions.tabs) {
            pageState.requestScrollToItem(positions.tabs)
        }
        index = next
        return true
    }
}

@Composable
fun rememberGamingPageTabsState(gameId: String): GamingPageTabsState {
    val scroll = rememberLazyListState()
    val tabs = remember(gameId, scroll) { GamingPageTabsState(scroll) }
    LaunchedEffect(tabs, tabs.index) { scroll.keepInView(tabs.index) }
    return tabs
}

/**
 * The tab strip, L1 and R1 at its ends: while the page is open it owns
 * the shoulders. Every tab is drawn, an empty one too (the owner, mytop-project/tracker#845: "Empty tabs
 * shouldn't be hidden"). Where its names do not fit (a large text size, portrait) it scrolls sideways,
 * and the end it can scroll to fades, so a tab cut at the edge says there is more (mytop-project/tracker#661).
 */
@Composable
fun GamingPageTabStrip(
    tabs: List<PageTab>,
    tab: Int,
    cursorOnTabs: Boolean,
    state: LazyListState,
    shoulderGlyphs: Boolean,
    onSelect: (Int) -> Unit,
    previousLabel: String = "L1",
    nextLabel: String = "R1",
    useComposeFocus: Boolean = false,
    groupAtStart: Boolean = false,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // A shoulder with nowhere to go is drawn at half strength, as on the library's strip.
        if (shoulderGlyphs) ShoulderGlyph(previousLabel, badge = true, dimmed = tab <= 0, modifier = Modifier.padding(end = Space.Sm))
        LazyRow(
            state = state,
            contentPadding = PaddingValues(vertical = Space.Sm),
            // Keep the shoulders next to the tabs when they fit. A narrow strip
            // still takes all the space between them and scrolls to the selected tab.
            horizontalArrangement = Arrangement.spacedBy(Space.Sm, if (groupAtStart) Alignment.Start else Alignment.CenterHorizontally),
            modifier = Modifier.weight(1f, fill = !groupAtStart).fadeWhileMoreSideways(state),
        ) {
            items(count = tabs.size, key = { "tab:$it" }) { index ->
                ShellChip(
                    tabs[index].label,
                    on = index == tab,
                    tab = true,
                    selected = if (useComposeFocus) null else cursorOnTabs && index == tab,
                    onClick = { onSelect(index) },
                )
            }
        }
        if (shoulderGlyphs) {
            ShoulderGlyph(nextLabel, badge = true, dimmed = tab >= tabs.lastIndex, modifier = Modifier.padding(start = Space.Sm))
        }
    }
}


private const val DETAIL_TABS_KEY = "game-detail-tabs"

/** Places the game's tab strip between the action band and scrolling tab content. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun LazyListScope.gamingPageTabs(
    pageState: LazyListState,
    tabState: LazyListState,
    tabs: List<PageTab>,
    tab: Int,
    cursorOnTabs: Boolean,
    shoulderGlyphs: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    previousLabel: String = "L1",
    nextLabel: String = "R1",
    useComposeFocus: Boolean = false,
    groupAtStart: Boolean = false,
) {
    stickyHeader(key = DETAIL_TABS_KEY) {
        GamingPageTabHeader(pageState, DETAIL_TABS_KEY, modifier) {
            GamingPageTabStrip(
                tabs, tab, cursorOnTabs, tabState, shoulderGlyphs, onSelect,
                previousLabel, nextLabel, useComposeFocus, groupAtStart,
            )
        }
    }
}

/** Draws a plate and shadow once the header is pinned over scrolling content. */
@Composable
fun GamingPageTabHeader(
    pageState: LazyListState,
    headerKey: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val stuck by remember(pageState, headerKey) {
        derivedStateOf {
            val headerIndex = pageState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == headerKey }?.index
                ?: return@derivedStateOf false
            val first = pageState.firstVisibleItemIndex
            first > headerIndex || (first == headerIndex && pageState.firstVisibleItemScrollOffset > 0)
        }
    }
    val plate = animateFloatAsState(if (stuck) 1f else 0f, Motion.tw(100), label = "tab plate")
    Box(
        Modifier.fillMaxWidth().drawBehind {
            val alpha = plate.value
            if (alpha > 0.01f) {
                drawRect(MenuTokens.Scrim, alpha = alpha)
                val depth = 10.dp.toPx()
                drawRect(
                    brush = Brush.verticalGradient(
                        listOf(Color.Black.copy(alpha = 0.5f * alpha), Color.Transparent),
                        startY = size.height,
                        endY = size.height + depth,
                    ),
                    topLeft = Offset(0f, size.height),
                    size = Size(size.width, depth),
                )
            }
        }.then(modifier),
    ) { content() }
}


@Composable
fun GamingEmptyPageTab(tab: PageTab, done: String = "played", alignStart: Boolean = false) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(
            horizontal = if (alignStart) dev.droidtop.shell.gamepad.LocalShellWindow.current.edgePadding else 0.dp,
            vertical = if (alignStart) Space.Sm else Space.Xxxl,
        ),
        contentAlignment = if (alignStart) Alignment.CenterStart else Alignment.Center,
    ) {
        Text(tab.emptyLine(done), color = MenuTokens.OnSurfaceMuted, style = TypeRole.body)
    }
}
