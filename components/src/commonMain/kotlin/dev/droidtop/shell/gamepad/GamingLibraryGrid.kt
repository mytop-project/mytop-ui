package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.GamingLoadingStatus
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.QuickGlyph
import dev.droidtop.shell.gamepad.QuickGlyphIcon
import dev.droidtop.shell.gamepad.ShellChip
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.requestFocusWhenAttached

@Composable
fun GamingLibraryLoading(label: String = "Loading your game library…") {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        GamingLoadingStatus(label)
    }
}

/** Renders the ordered library with stable identity and one capsule width per card-size tier. */
@Composable
fun <Entry> GamingLibraryGrid(
    entries: List<Entry>,
    state: LazyGridState,
    cardSize: CardSize,
    gridTop: Dp,
    entryKey: (Entry) -> String,
    modifier: Modifier = Modifier,
    footer: (LazyGridScope.() -> Unit)? = null,
    capsule: @Composable (index: Int, entry: Entry, width: Dp) -> Unit,
) {
    val width = capsuleWidth(cardSize)
    val edgePadding = LocalShellWindow.current.edgePadding
    LazyVerticalGrid(
        state = state,
        columns = GridCells.FixedSize(width),
        contentPadding = PaddingValues(start = edgePadding, end = edgePadding, top = gridTop, bottom = Space.Lg),
        horizontalArrangement = Arrangement.spacedBy(Space.Md, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Space.Md),
        modifier = modifier.fillMaxSize(),
    ) {
        itemsIndexed(entries, key = { _, entry -> entryKey(entry) }) { index, entry ->
            capsule(index, entry, width)
        }
        footer?.invoke(this)
    }
}

@Composable
fun GamingLibraryEmptyState(
    message: String,
    actionLabel: String = "",
    onAction: (() -> Unit)? = null,
    actionModifier: Modifier = Modifier,
    actionEnabled: Boolean = true,
    actionSelected: Boolean? = null,
    extra: @Composable () -> Unit = {},
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Md)) {
            Text(message, color = MenuTokens.OnSurfaceMuted, style = TypeRole.body)
            if (onAction != null) {
                ShellChip(
                    actionLabel,
                    modifier = actionModifier,
                    enabled = actionEnabled,
                    selected = actionSelected,
                    onClick = onAction,
                )
            }
            extra()
        }
    }
}

/** Focus targets shared by the first-run view and callers restoring its focus. */
class GamingEmptyLibraryFocus {
    val primary = FocusRequester()
    internal val secondary = FocusRequester()

    fun target(primaryEnabled: Boolean): FocusRequester = if (primaryEnabled) primary else secondary
}

/** The first-run library view. Hosts supply the actions that can populate their library. */
@Composable
fun GamingEmptyLibrary(
    message: String,
    actionLabel: String,
    onAction: () -> Unit,
    focus: GamingEmptyLibraryFocus,
    canPlaceInitialFocus: Boolean = true,
    actionEnabled: Boolean = true,
    secondaryAction: @Composable (Modifier) -> Unit,
    feedback: @Composable () -> Unit = {},
) {
    val initialFocusPlaced = remember { mutableStateOf(false) }
    Box(
        Modifier.fillMaxSize().padding(horizontal = LocalShellWindow.current.edgePadding),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Lg)) {
            QuickGlyphIcon(QuickGlyph.GAMEPAD, MenuTokens.OnSurfaceMuted, Modifier.size(48.dp))
            Text(message, color = MenuTokens.OnSurface, style = TypeRole.body, textAlign = TextAlign.Center)
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Md), verticalAlignment = Alignment.CenterVertically) {
                ShellChip(actionLabel, modifier = Modifier.focusRequester(focus.primary), enabled = actionEnabled, onClick = onAction)
                secondaryAction(Modifier.focusRequester(focus.secondary))
            }
            feedback()
        }
    }
    LaunchedEffect(canPlaceInitialFocus, actionEnabled, focus) {
        if (canPlaceInitialFocus && !initialFocusPlaced.value) {
            val initialTarget = focus.target(actionEnabled)
            initialFocusPlaced.value = requestFocusWhenAttached(initialTarget, "Empty library")
        }
    }
}

/** Confirm opens the selected entry. The Play shortcut is available when the host supplies it. */
fun handleGamingLibraryEntryAction(
    action: GamepadAction,
    onOpen: () -> Unit,
    onPlay: (() -> Unit)? = null,
    onOptions: (() -> Unit)? = null,
): Boolean {
    val activate = when (action) {
        GamepadAction.A -> onOpen
        GamepadAction.X -> onPlay
        GamepadAction.L2 -> onOptions
        else -> null
    } ?: return false
    activate()
    return true
}

data class GamingLibraryDisplayOption(
    val label: String,
    val checked: Boolean? = null,
    val value: String? = null,
    val onSelect: () -> Unit,
)

fun gamingLibraryDisplayOptions(
    namesUnderImages: Boolean,
    cardSize: CardSize,
    onNamesUnderImages: (Boolean) -> Unit,
    onCardSize: (CardSize) -> Unit,
): List<GamingLibraryDisplayOption> = listOf(
    GamingLibraryDisplayOption("Show names under images", checked = namesUnderImages) {
        onNamesUnderImages(!namesUnderImages)
    },
    GamingLibraryDisplayOption("Card size", value = cardSize.label) {
        onCardSize(cardSize.next())
    },
)

/** Controls for the unthemed library grid, with the host managing data and saves. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GamingLibraryControls(
    filterCount: Int,
    sortLabel: String,
    displayOptions: List<GamingLibraryDisplayOption>,
    displayOptionsEnabled: Boolean,
    refreshLabel: String,
    refreshing: Boolean,
    onFilter: () -> Unit,
    onSort: () -> Unit,
    onRefresh: () -> Unit,
    filterModifier: Modifier = Modifier,
    sortModifier: Modifier = Modifier,
    extra: @Composable () -> Unit = {},
) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(Space.Sm)) {
        ShellChip(
            if (filterCount == 0) "Filter" else "Filter · $filterCount",
            on = filterCount > 0,
            modifier = filterModifier,
            onClick = onFilter,
        )
        ShellChip("Sort by $sortLabel", modifier = sortModifier, onClick = onSort)
        for (option in displayOptions) {
            ShellChip(
                label = option.value?.let { "${option.label} · $it" } ?: option.label,
                on = option.checked == true,
                enabled = displayOptionsEnabled,
                onClick = option.onSelect,
            )
        }
        ShellChip(refreshLabel, enabled = !refreshing, onClick = onRefresh)
        extra()
    }
}
