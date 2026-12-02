package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadModality
import dev.droidtop.shell.gamepad.input.onPad

/** The number of tiles per row at the width available beside the Quick Menu rail. */
fun gamingQuickTileColumns(paneWidthDp: Int): Int = when {
    paneWidthDp >= 620 -> 3
    paneWidthDp >= 300 -> 2
    else -> 1
}

@Composable
fun GamingQuickTileGrid(
    modifier: Modifier = Modifier,
    columns: Int = gamingQuickTileColumns(LocalShellWindow.current.widthDp),
    state: LazyGridState = rememberLazyGridState(),
    content: LazyGridScope.() -> Unit,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        state = state,
        modifier = modifier.fillMaxWidth().padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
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
    focused: Boolean? = null,
    on: Boolean? = null,
    opens: Boolean = false,
    confirmArmed: Boolean = false,
    detail: String? = null,
    onClick: () -> Unit,
) {
    var nativeFocused by remember { mutableStateOf(false) }
    val selected = focused ?: nativeFocused
    val input = if (focused == null) {
        Modifier.onFocusChanged { nativeFocused = it.isFocused }
            .onPad { press ->
                if (press.action != GamepadAction.A) return@onPad false
                onClick()
                true
            }
            .focusable()
    } else Modifier
    val lit = on == true
    val shape = Corners.Plate
    // The selection is drawn only while a pad drives (docs/SPEC.md 6e).
    val ring = selected && PadModality.showsFocus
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
        modifier = modifier.then(input)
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
            maxLines = if (selected) 1 else 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.focusMarquee(selected),
        )
        if (detail != null) {
            Text(
                detail,
                color = MenuTokens.OnSurfaceMuted,
                style = MaterialTheme.typography.labelMedium,
                maxLines = if (selected) 1 else 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.focusMarquee(selected),
            )
        }
    }
}
