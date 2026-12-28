package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import dev.droidtop.shell.gamepad.Corners
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.TypeRole

/**
 * One readable game identity and its real facts. No controls, decorative badges or fabricated
 * metadata; the existing focus handler owns activation. The wash, inks and corners follow
 * the active Gaming palette (including the selected theme's light/dark appearance).
 */
@Composable
fun GamingGameContext(
    title: String,
    facts: String,
    focused: Boolean,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    showTitle: Boolean = true,
) {
    // [showTitle] = false is for a caller whose own visible surface already carries the title (a name plate); the
    // facts then stand alone. Defaults to true so existing callers are unchanged.
    if (!showTitle && facts.isBlank()) return
    Column(
        modifier = modifier.fillMaxWidth().clip(Corners.Tile)
            .background(
                Brush.horizontalGradient(
                    listOf(if (focused) MenuTokens.CardFocused else MenuTokens.Card, MenuTokens.Card),
                ),
            )
            .padding(horizontal = Space.Md, vertical = if (compact) Space.Xs else Space.Sm),
        verticalArrangement = Arrangement.spacedBy(Space.Hair),
    ) {
        if (showTitle) Text(title, color = MenuTokens.OnSurface, style = if (compact) TypeRole.rowTitle else TypeRole.screenTitle,
            maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = if (compact) Modifier.semantics { heading() } else Modifier)
        if (facts.isNotBlank()) Text(facts, color = MenuTokens.OnSurfaceMuted, style = TypeRole.supporting,
            minLines = if (compact) 2 else 1, maxLines = if (compact) 2 else 1, overflow = TextOverflow.Ellipsis)
    }
}
