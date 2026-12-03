package dev.droidtop.shell.gamepad

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.focus.FocusRequester
import dev.droidtop.shell.gamepad.pc.GamingEmptyLibrary

@Composable
internal fun EmptyLibrary(
    line: String,
    actionLabel: String,
    onAction: () -> Unit,
    // PC Games' Get games searches for PC games; Retro Games and Home search every source.
    pc: Boolean = false,
    onChanged: () -> Unit = {},
) {
    GamingEmptyLibrary(
        message = line,
        actionLabel = actionLabel,
        onAction = onAction,
        actionFocus = remember { FocusRequester() },
        secondaryAction = { modifier -> GetGamesChip(modifier, pc = pc, onChanged = onChanged) },
    )
}
