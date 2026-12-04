package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.pc.rememberCardTitle

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun GamingGameCard(
    title: String,
    kindLabel: String,
    favorite: Boolean,
    artwork: (@Composable (Modifier) -> Unit)?,
    modifier: Modifier = Modifier,
    onActivate: () -> Unit,
    onShowDetail: () -> Unit,
    onOptions: () -> Unit = onShowDetail,
    onFocused: () -> Unit = {},
    onToggleFavorite: () -> Unit = {},
    statusBadge: @Composable BoxScope.() -> Unit = {},
) {
    var focused by remember { mutableStateOf(false) }
    val lift = rememberFocusLift(focused)
    val name = rememberCardTitle(title)
    val window = LocalShellWindow.current
    Box(
        modifier = modifier
            // A 220dp card is a third of a phone's width and two
            // thirds of a console row; the card follows the window
            // rather than the console it was drawn for.
            .size(
                width = window.gridItemMinWidth,
                height = window.gridItemMinWidth * 260f / 220f,
            )
            .onFocusChanged {
                focused = it.isFocused
                if (it.isFocused) onFocused()
            }
            // A screen's own key handling goes AHEAD of the focus
            // targets in the chain, never behind them. Compose
            // dispatches a key event to the key-input modifiers that
            // sit between the ACTIVE focus target and the root
            // (FocusOwnerImpl.dispatchKeyEvent; lastLocalKeyInputNode
            // stops at the next FocusTarget in the same chain), and
            // `clickable` brings a focus target of its own -- so a
            // handler written after it is never reached. What hid
            // that for two years is Android's own key-character-map
            // fallback: an unhandled BUTTON_A is re-sent as
            // DPAD_CENTER (Generic.kcm), which `clickable` treats as
            // a click, so A looked like it worked while X, Y and
            // every hint-bar tap -- a direct dispatchKeyEvent, which
            // gets no fallback -- did nothing (rig, build 548).
            .onPad { press ->
                when (press.action) {
                    GamepadAction.A -> {
                        onActivate()
                        true
                    }
                    GamepadAction.Y -> {
                        onShowDetail()
                        true
                    }
                    // L2 is the focused game's menu everywhere in Gaming (proposal 6.A, mytop-project/tracker#644 slice
                    // 4), a Retro game's too (mytop-project/tracker#621 M6).
                    GamepadAction.L2 -> {
                        onOptions()
                        true
                    }
                    // X toggles LibraryEntry.favorite, which themes draw as
                    // a badge. This is the shell's one place that sets it.
                    GamepadAction.X -> {
                        onToggleFavorite()
                        true
                    }
                    else -> false
                }
            }
            .focusable()
            // The click handler is what makes the card respond to touch:
            // .focusable() alone does not respond to taps, only to focus
            // and the onKeyEvent below. It also gives DPAD_CENTER/Enter
            // clickable's own default key handling on a focused node. A
            // controller's face button (A / cross) still
            // reports as a distinct keycode on most Android gamepad
            // mappings, so it's still handled explicitly below rather than
            // relying on clickable() to cover it. Y opens the detail screen
            // (§7).
            // A long press is the touch path to L2: the game's own menu
            // (mytop-project/tracker#621), Android's list convention.
            .padRow(onClick = onActivate, onLongClick = onOptions)
            // ONE selection idiom across the shell: the menus' own
            // accent border over a brightened surface (MenuTokens), not a
            // third one beside the menus' brightened card and the theme's
            // own highlight.
            // The card rises and its art grows inside its edge (focusZoom): that is the cursor, with no ring.
            .focusRise(lift, Corners.Tile)
            .selectionFrame(
                selected = focused,
                shape = Corners.Tile,
                rest = MenuTokens.Surface,
                restOutline = MenuTokens.CardOutline,
                art = true,
            )
            .focusZoom(lift, Corners.Tile),
    ) {
        if (artwork != null) {
            artwork(Modifier.fillMaxSize())
            // Bottom scrim so the title stays legible over arbitrary artwork.
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.BottomStart)
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, MenuTokens.Scrim)),
                    )
                    .padding(12.dp),
            ) {
                Column {
                    // Constrained to the tile, so a long name (an app
                    // named after its own class is the longest of all)
                    // never runs past the card into its neighbour's.
                    Text(
                        name.text,
                        color = MenuTokens.OnSurface,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        softWrap = name.softWrap,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        kindLabel,
                        color = MenuTokens.Value,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.focusMarquee(focused),
                    )
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Bottom) {
                Text(
                    name.text,
                    color = MenuTokens.OnSurface,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 2,
                    softWrap = name.softWrap,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    kindLabel,
                    color = MenuTokens.OnSurfaceMuted,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.focusMarquee(focused),
                )
            }
        }
        if (favorite) {
            Text(
                "★",
                color = MenuTokens.Favourite,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
            )
        }
        // The same state badge a PC capsule carries (installed, update,
        // missing), from what the entry already says.
        statusBadge()
    }
}
