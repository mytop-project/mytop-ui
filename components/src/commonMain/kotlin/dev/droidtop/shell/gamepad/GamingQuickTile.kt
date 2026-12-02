package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.PadModality
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress

/** The number of tiles per row at the width available beside the Quick Menu rail. */
fun gamingQuickTileColumns(paneWidthDp: Int): Int = when {
    paneWidthDp >= 620 -> 3
    paneWidthDp >= 300 -> 2
    else -> 1
}

internal enum class QuickMove { UP, DOWN, LEFT, RIGHT }

/**
 * Focus across the whole tab as one index: the sliders first (one
 * per row), then the tiles in grid order. Left/Right inside the
 * slider strip is an ADJUST, not a move, so it returns the same
 * index and the caller adjusts instead.
 */
internal fun gamingQuickTileMove(index: Int, sliderCount: Int, tileCount: Int, columns: Int, direction: QuickMove): Int {
    val total = sliderCount + tileCount
    if (total == 0) return 0
    val current = index.coerceIn(0, total - 1)
    val inSliders = current < sliderCount
    return when (direction) {
        QuickMove.UP -> when {
            inSliders -> (current - 1).coerceAtLeast(0)
            current - sliderCount < columns -> if (sliderCount > 0) sliderCount - 1 else current
            else -> current - columns
        }
        QuickMove.DOWN -> when {
            inSliders && current < sliderCount - 1 -> current + 1
            inSliders -> if (tileCount > 0) sliderCount else current
            else -> (current + columns).coerceAtMost(total - 1)
        }
        QuickMove.LEFT -> if (inSliders) current else (current - 1).coerceAtLeast(sliderCount)
        QuickMove.RIGHT -> if (inSliders) current else (current + 1).coerceAtMost(total - 1)
    }
}

/** Routes directions and confirm within a Quick Menu panel. The host owns its settings actions. */
fun handleGamingQuickTilePress(
    press: PadPress,
    selected: Int,
    sliderCount: Int,
    tileCount: Int,
    columns: Int,
    onMove: (index: Int, repeat: Boolean) -> Unit,
    onActivate: (tileIndex: Int) -> Unit,
    onAdjust: (sliderIndex: Int, step: Int) -> Unit = { _, _ -> },
): Boolean {
    val direction = when (press.action) {
        GamepadAction.UP -> QuickMove.UP
        GamepadAction.DOWN -> QuickMove.DOWN
        GamepadAction.LEFT -> QuickMove.LEFT
        GamepadAction.RIGHT -> QuickMove.RIGHT
        GamepadAction.A -> {
            val tile = selected - sliderCount
            if (tile in 0 until tileCount) onActivate(tile)
            return true
        }
        else -> return false
    }
    if (selected in 0 until sliderCount && (direction == QuickMove.LEFT || direction == QuickMove.RIGHT)) {
        onAdjust(selected, if (direction == QuickMove.LEFT) -1 else 1)
    } else {
        onMove(gamingQuickTileMove(selected, sliderCount, tileCount, columns, direction), press.repeat)
    }
    return true
}

/** Keeps the selected tile visible without pinning every row to the top of the grid. */
@Composable
fun <Tile> GamingQuickTileGrid(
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

/**
 * One tile. Lit means on (a toggle that is on); dim means off or "this
 * is a value, not a switch" -- the quick-settings cue, kept literal so a
 * glance answers "what is on right now" without reading a word.
 */
@Composable
fun GamingQuickTile(
    label: String,
    glyph: QuickGlyph,
    modifier: Modifier = Modifier,
    focused: Boolean,
    on: Boolean? = null,
    opens: Boolean = false,
    confirmArmed: Boolean = false,
    detail: String? = null,
    onClick: () -> Unit,
) {
    val lit = on == true
    val shape = Corners.Plate
    // The selection is drawn only while a pad drives (docs/SPEC.md 6e).
    val ring = focused && PadModality.showsFocus
    val background = when {
        confirmArmed -> MenuTokens.NoticeDanger.copy(alpha = 0.22f)
        lit -> MenuTokens.Accent.copy(alpha = 0.24f)
        ring -> MenuTokens.SurfaceSelected
        else -> MenuTokens.Surface
    }
    val tint = when {
        confirmArmed -> MenuTokens.NoticeDanger
        lit -> MenuTokens.Accent
        else -> MenuTokens.Value
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 104.dp)
            .clip(shape)
            .background(background)
            .focusRing(ring, shape)
            .padRow(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            QuickGlyphIcon(glyph = glyph, tint = tint, modifier = Modifier.size(24.dp))
            Spacer(Modifier.weight(1f))
            when {
                // The one switch look, Settings' too (ShellSwitch); a flip is one A, as before.
                on != null -> ShellSwitch(on)
                opens -> Text("›", color = MenuTokens.Placeholder, style = MaterialTheme.typography.bodyLarge)
            }
        }
        Spacer(Modifier.weight(1f))
        Text(
            label,
            color = if (confirmArmed) MenuTokens.NoticeDanger else MenuTokens.OnSurface,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            maxLines = if (focused) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.focusMarquee(focused),
        )
        if (detail != null) {
            Text(
                detail,
                color = MenuTokens.OnSurfaceMuted,
                style = MaterialTheme.typography.labelMedium,
                maxLines = if (focused) 1 else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.focusMarquee(focused),
            )
        }
    }
}
