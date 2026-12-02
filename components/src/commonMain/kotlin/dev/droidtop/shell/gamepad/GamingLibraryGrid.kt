package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.ShellChip
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.input.GamepadAction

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
    extra: @Composable () -> Unit = {},
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Md)) {
            Text(message, color = MenuTokens.OnSurfaceMuted, style = TypeRole.body)
            if (onAction != null) ShellChip(actionLabel, modifier = actionModifier, enabled = actionEnabled, onClick = onAction)
            extra()
        }
    }
}

/** Confirm opens the selected entry. The Play shortcut is available when the host supplies it. */
fun handleGamingLibraryEntryAction(
    action: GamepadAction,
    onOpen: () -> Unit,
    onPlay: (() -> Unit)? = null,
): Boolean {
    val activate = when (action) {
        GamepadAction.A -> onOpen
        GamepadAction.X -> onPlay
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
