package dev.droidtop.shell.gamepad

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad

/** Shared Quick Menu settings pane. Hosts provide the controls and execute their actions. */
@Composable
fun <Tile> GamingQuickSettingsPane(
    tiles: List<Tile>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onActivate: (Tile) -> Unit,
    tileKey: (Tile) -> Any,
    sliderCount: Int = 0,
    onAdjust: (Int, Int) -> Unit = { _, _ -> },
    onBack: (() -> Unit)? = null,
    focusOnEntry: Boolean = false,
    moveCue: (moved: Boolean, repeat: Boolean) -> Unit = { _, _ -> },
    header: @Composable () -> Unit = {},
    sliders: @Composable () -> Unit = {},
    footer: @Composable () -> Unit = {},
    tile: @Composable (Tile, Boolean, () -> Unit) -> Unit,
) {
    val total = sliderCount + tiles.size
    val cursor = selected.coerceIn(0, (total - 1).coerceAtLeast(0))
    LaunchedEffect(selected, total) { if (cursor != selected) onSelect(cursor) }
    var repeatedMove by remember { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    if (focusOnEntry) LaunchedEffect(Unit) { requestFocusWhenAttached(focus, "Quick settings") }
    val columns = gamingQuickTileColumns(LocalShellWindow.current.widthDp)
    Column(
        Modifier.fillMaxSize().focusRequester(focus).onFocusChanged { focused = it.isFocused }
            .onPad { press ->
                if (press.action == GamepadAction.B && onBack != null) {
                    onBack()
                    true
                } else {
                    val handled = handleGamingQuickTilePress(
                        press, cursor, sliderCount, tiles.size, columns,
                        onMove = { index, repeat ->
                            repeatedMove = repeat
                            moveCue(index != cursor, repeat)
                            onSelect(index)
                        },
                        onActivate = { onActivate(tiles[it]) },
                        onAdjust = onAdjust,
                    )
                    handled || focusOnEntry
                }
            }
            .focusable(),
    ) {
        header()
        sliders()
        GamingQuickTileGrid(
            tiles = tiles,
            selectedTile = cursor - sliderCount,
            modifier = Modifier.weight(1f),
            columns = columns,
            repeatedMove = repeatedMove,
            tileKey = tileKey,
        ) { index, item ->
            val pick = sliderCount + index
            tile(item, cursor == pick && (focusOnEntry || focused)) {
                if (cursor != pick) onSelect(pick)
                onActivate(item)
            }
        }
        footer()
    }
}

/** Keeps the selected tile visible without pinning every row to the top of the grid. */
@Composable
private fun <Tile> GamingQuickTileGrid(
    tiles: List<Tile>,
    selectedTile: Int,
    modifier: Modifier = Modifier,
    columns: Int = gamingQuickTileColumns(LocalShellWindow.current.widthDp),
    repeatedMove: Boolean = false,
    tileKey: (Tile) -> Any,
    tile: @Composable (Int, Tile) -> Unit,
) {
    val state = rememberLazyGridState()
    LaunchedEffect(selectedTile, tiles.size, columns) {
        if (tiles.isNotEmpty()) {
            val target = selectedTile.coerceIn(tiles.indices)
            state.keepInView(target, animate = !repeatedMove)
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = state,
        modifier = modifier.fillMaxWidth().padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(tiles.size, key = { tileKey(tiles[it]) }) { index ->
            tile(index, tiles[index])
        }
    }
}
