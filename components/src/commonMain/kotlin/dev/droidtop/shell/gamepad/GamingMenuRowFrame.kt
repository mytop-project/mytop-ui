package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Row size, selection, and scroll-follow for Gaming Mode menus. */
fun Modifier.gamingMenuRowFrame(
    selected: Boolean,
    minHeight: Dp? = null,
    ownScrollKeeping: Boolean = false,
): Modifier = composed {
    val window = LocalShellWindow.current
    val bringIntoView = remember { BringIntoViewRequester() }
    LaunchedEffect(selected, ownScrollKeeping) {
        if (selected && !ownScrollKeeping) bringIntoView.bringIntoView()
    }
    Modifier
        .fillMaxWidth()
        .then(if (ownScrollKeeping) Modifier else Modifier.bringIntoViewRequester(bringIntoView))
        .heightIn(min = maxOf(minHeight ?: MenuTokens.RowMinHeight, if (window.touchFirst) window.pressTarget else 0.dp))
        .clip(MenuTokens.RowShape)
        .selectionFrame(selected, MenuTokens.RowShape, row = true)
}
