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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.ShellChip
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.TypeRole

@Composable
fun GamingLibraryGrid(
    state: LazyGridState,
    width: Dp,
    edgePadding: Dp,
    gridTop: Dp,
    modifier: Modifier = Modifier,
    content: LazyGridScope.() -> Unit,
) {
    LazyVerticalGrid(
        state = state,
        columns = GridCells.FixedSize(width),
        contentPadding = PaddingValues(start = edgePadding, end = edgePadding, top = gridTop, bottom = Space.Lg),
        horizontalArrangement = Arrangement.spacedBy(Space.Md, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(Space.Md),
        modifier = modifier.fillMaxSize(),
        content = content,
    )
}

@Composable
fun GamingLibraryEmptyState(
    message: String,
    actionLabel: String = "",
    onAction: (() -> Unit)? = null,
    actionModifier: Modifier = Modifier,
) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Space.Md)) {
            Text(message, color = MenuTokens.OnSurfaceMuted, style = TypeRole.body)
            if (onAction != null) ShellChip(actionLabel, modifier = actionModifier, onClick = onAction)
        }
    }
}
