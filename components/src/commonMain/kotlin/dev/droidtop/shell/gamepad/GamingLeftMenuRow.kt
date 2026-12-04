package dev.droidtop.shell.gamepad

import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.HoverInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.PadModality

fun Modifier.sideMenuFocus(selected: Boolean, onClick: () -> Unit, onHover: () -> Unit, current: Boolean = false): Modifier = composed {
    val shown = selected && PadModality.showsFocus
    // A pointer over a row moves the cursor to it: pointer and focus are one selection (docs/SPEC.md 7j).
    val source = remember { MutableInteractionSource() }
    val hovered = rememberUpdatedState(onHover)
    LaunchedEffect(source) {
        source.interactions.collect { if (it is HoverInteraction.Enter) hovered.value() }
    }
    Modifier
        .fillMaxWidth()
        .heightIn(min = sideMenuRowHeight())
        .hoverable(source)
        .rowFocus(shown, current = current)
        // No indication of its own: the cursor above is the one selection. The default one drew a grey plate on the
        // row under the pointer or with Android's focus while the cursor sat on another (mytop-project/tracker#639).
        .padRow(silent = true, interactionSource = source, onClick = onClick)
}

/** A side-menu row's height: Steam's 48dp, and at least one touch target where fingers are the input. */
@Composable
private fun sideMenuRowHeight(): Dp {
    val window = LocalShellWindow.current
    return maxOf(SideMenu.RowHeight, if (window.touchFirst) window.pressTarget else 0.dp)
}

/**
 * One destination row: an icon and a label, flat to the panel's edges. The
 * destination the user is on carries a short accent pill at the panel's edge
 * (Steam's "you are here"); [waiting] adds an accent dot or a job ring after the label.
 * The cursor and the mark are [sideMenuFocus], and the menu opens with the cursor on the current row.
 */
@Composable
fun GamingLeftMenuRow(
    label: String,
    isCurrent: Boolean,
    selected: Boolean,
    onClick: () -> Unit,
    onHover: () -> Unit,
    icon: (@Composable (Color, Modifier) -> Unit)? = null,
    badge: @Composable () -> Unit = {},
) {
    Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.sideMenuFocus(selected, onClick, onHover, current = isCurrent)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = SideMenu.RowPaddingStart, end = SideMenu.RowPaddingEnd),
        ) {
            if (icon != null) {
                icon(if (selected || isCurrent) MenuTokens.OnSurface else MenuTokens.OnSurfaceMuted, Modifier.size(SideMenu.IconSize))
                Spacer(Modifier.width(SideMenu.IconGap))
            }
            // Two lines, so a long name ("Downloads and Updates") is said whole, never cut (mytop-project/tracker#639); the row
            // grows past its 48dp for it.
            Text(
                label,
                color = MenuTokens.OnSurface,
                fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Medium,
                style = TypeRole.rowTitle,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            badge()
        }
    }
}
