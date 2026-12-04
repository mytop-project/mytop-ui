package dev.droidtop.shell.gamepad

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset

data class AnchorRect(val left: Int, val top: Int, val right: Int, val bottom: Int)

/**
 * Where an anchored menu's panel goes (its top-left corner) in a window [windowWidth] by [windowHeight], all in
 * pixels: start-aligned with [anchor] ([rtl] aligns the right edges), [gap] below it, or [gap] above it when it does
 * not fit below; when it fits on neither side, on the side with more room. Then held inside the window by [margin] on
 * every edge, so a panel near a corner moves in rather than off the screen; a panel larger than the room left starts
 * at the margin. Pure.
 */
fun anchoredMenuPosition(
    anchor: AnchorRect,
    panelWidth: Int,
    panelHeight: Int,
    windowWidth: Int,
    windowHeight: Int,
    margin: Int,
    gap: Int = 0,
    rtl: Boolean = false,
): IntOffset {
    val below = anchor.bottom + gap
    val above = anchor.top - gap - panelHeight
    val fitsBelow = below + panelHeight <= windowHeight - margin
    val fitsAbove = above >= margin
    val y = when {
        fitsBelow -> below
        fitsAbove -> above
        windowHeight - anchor.bottom >= anchor.top -> below
        else -> above
    }
    val x = if (rtl) anchor.right - panelWidth else anchor.left
    return IntOffset(
        x = holdInside(x, panelWidth, windowWidth, margin),
        y = holdInside(y, panelHeight, windowHeight, margin),
    )
}

/** [start] moved so [size] from it stays [margin] inside [extent]; [margin] when it cannot. */
private fun holdInside(start: Int, size: Int, extent: Int, margin: Int): Int =
    maxOf(margin, minOf(start, extent - margin - size))

/** Geometry shared by anchored action menus on Android and desktop. */
object GamingAnchoredMenuSize {
    val width = 360.dp
    val gap = 8.dp
    const val visibleRows = 8

    fun maxHeight(pressTarget: Dp, rowSpacing: Dp): Dp =
        40.dp + (pressTarget + rowSpacing) * visibleRows + 40.dp
}
