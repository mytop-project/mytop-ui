package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.lib.ui.format.ValueFormat
import dev.droidtop.library.settings.JobLook
import dev.droidtop.shell.gamepad.Corners
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.ShellProgressBar
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.ViewStrip
import dev.droidtop.shell.gamepad.focusRing
import dev.droidtop.shell.gamepad.input.menuStep
import dev.droidtop.shell.gamepad.padRow

const val HOME_NEWS_CAP = 12
const val HOME_NEWS_MORE_ID = "more"

/** Dated news appears first, newest to oldest. Equal dates retain their feed order. */
fun <Card> orderHomeNews(cards: List<Pair<Long?, Card>>): List<Card> =
    cards.sortedByDescending { it.first }.map { it.second }

/** Reserves the last visible news card for a link to the remaining updates. */
fun <Card> capHomeNews(ordered: List<Card>, more: (Int) -> Card): List<Card> {
    if (ordered.size <= HOME_NEWS_CAP) return ordered
    val visible = HOME_NEWS_CAP - 1
    return ordered.take(visible) + more(ordered.size - visible)
}

data class GamingHomeStripCard(
    val id: String,
    val title: String,
    val line: String,
    val progress: Float? = null,
    val look: JobLook? = null,
)

/** Presents an addition using the same stable key and copy in both hosts. */
fun gamingHomeAdditionCard(
    placeKey: String,
    placeName: String,
    count: Int,
    newestAt: Long,
    now: Long,
    singleTitle: String?,
): GamingHomeStripCard = GamingHomeStripCard(
    id = "added:$placeKey:${newestAt / HOME_NEWS_DAY_MS}",
    title = singleTitle ?: if (count == 1) "1 game added to $placeName" else "$count games added to $placeName",
    line = "Added ${ValueFormat.daysAgo(now, newestAt)}",
)

fun gamingHomeMoreCard(hidden: Int): GamingHomeStripCard =
    GamingHomeStripCard(HOME_NEWS_MORE_ID, "+$hidden more", "What's new")

enum class HomeTabKind(val empty: String, private val title: String) {
    WHATS_NEW("Nothing new here", "What's new"),
    FRIENDS("No friends online", "Friends"),
    DOWNLOADS("Nothing downloading", "Downloads");

    fun label(count: Int): String = if (count > 0 && this != WHATS_NEW) "$title · $count" else title
}

fun homeActivityTabs(
    friendsAvailable: Boolean,
    hasDownloads: Boolean,
    keep: HomeTabKind? = null,
): List<HomeTabKind> = buildList {
    add(HomeTabKind.WHATS_NEW)
    if (friendsAvailable || keep == HomeTabKind.FRIENDS) add(HomeTabKind.FRIENDS)
    if (hasDownloads || keep == HomeTabKind.DOWNLOADS) add(HomeTabKind.DOWNLOADS)
}

data class GamingHomeStripTab(val label: String, val cards: List<GamingHomeStripCard>, val empty: String)

/** Selection shared by touch and controller navigation in the Home activity strip. */
class GamingHomeStripCursor {
    var tab by mutableStateOf(HomeTabKind.WHATS_NEW)
        private set
    var card by mutableIntStateOf(0)
    private var visibleCards = emptyList<String>()

    /** Preserve the selected card by identity when the current list is refreshed. */
    fun reconcileCards(ids: List<String>) {
        val selected = visibleCards.getOrNull(card)
        val index = if (selected == null) -1 else ids.indexOf(selected)
        card = if (index >= 0) index else menuStep(card, ids.size, 0)
        visibleCards = ids
    }

    fun tabIndex(tabs: List<HomeTabKind>): Int = tabs.indexOf(tab).coerceAtLeast(0)

    fun selectTab(index: Int, tabs: List<HomeTabKind>, resetOnReselect: Boolean = true): Boolean {
        val next = tabs.getOrNull(menuStep(index, tabs.size, 0)) ?: return false
        val changed = next != tab
        tab = next
        if (changed || resetOnReselect) {
            card = 0
            visibleCards = emptyList()
        }
        return changed
    }

    /** A shoulder at either end leaves both the tab and its card selected. */
    fun stepTab(step: Int, tabs: List<HomeTabKind>): Boolean =
        selectTab(tabIndex(tabs) + step, tabs, resetOnReselect = false)

    fun stepCard(step: Int, count: Int): Boolean {
        val next = menuStep(menuStep(card, count, 0), count, step)
        val changed = next != card
        card = next
        return changed
    }
}

/**
 * The strip: the tab pills (L1/R1 step them; not a stop) and the active tab's cards. [selected] is the card
 * under the cursor, null when the cursor is elsewhere.
 */
@Composable
fun GamingHomeStrip(
    tabs: List<GamingHomeStripTab>,
    active: Int,
    selected: Int?,
    state: LazyListState,
    onTab: (Int) -> Unit,
    onTapCard: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val window = LocalShellWindow.current
    val tab = tabs.getOrNull(active) ?: return
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Space.Sm)) {
        ViewStrip(
            labels = tabs.map { it.label },
            active = active,
            focused = null,
            pill = null,
            onSelect = onTab,
            onClearPill = {},
        )
        if (tab.cards.isEmpty()) {
            Text(
                tab.empty,
                color = MenuTokens.OnSurfaceMuted,
                style = TypeRole.body,
                modifier = Modifier
                    .padding(horizontal = window.edgePadding)
                    .focusRing(selected != null, Corners.Tile)
                    .padding(vertical = Space.Sm, horizontal = Space.Md),
            )
        } else {
            LazyRow(
                state = state,
                contentPadding = PaddingValues(horizontal = window.edgePadding),
                horizontalArrangement = Arrangement.spacedBy(Space.Md),
                modifier = Modifier.fillMaxWidth(),
            ) {
                itemsIndexed(tab.cards, key = { _, card -> card.id }) { index, card ->
                    HomeCardView(card, selected == index, onClick = { onTapCard(index) })
                }
            }
        }
    }
}

@Composable
private fun HomeCardView(card: GamingHomeStripCard, selected: Boolean, onClick: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(Space.Xs),
        modifier = Modifier
            .width(HOME_CARD_WIDTH)
            .heightIn(min = HOME_CARD_HEIGHT)
            .focusRing(selected, Corners.Tile)
            .background(if (selected) MenuTokens.CardFocused else MenuTokens.Card, Corners.Tile)
            .padRow(onClick = onClick)
            .padding(Space.Md),
    ) {
        val name = rememberCardTitle(card.title)
        Text(name.text, color = MenuTokens.OnSurface, style = TypeRole.rowTitle, maxLines = 2, softWrap = name.softWrap, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.weight(1f, fill = false))
        Text(card.line, color = MenuTokens.OnSurfaceMuted, style = TypeRole.supporting, maxLines = 1, overflow = TextOverflow.Ellipsis)
        // Missing/out-of-range telemetry is not completion. Keep the real line and no made-up bar.
        card.progress?.takeIf { it.isFinite() && it in 0f..1f }?.let {
            val look = card.look ?: JobLook.of(it)
            if (look != null) ShellProgressBar(it, Modifier.fillMaxWidth(), look)
        }
    }
}

internal val HOME_CARD_WIDTH: Dp = 220.dp
internal val HOME_CARD_HEIGHT: Dp = 110.dp
