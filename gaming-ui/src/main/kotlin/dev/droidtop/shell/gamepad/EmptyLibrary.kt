package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.droidtop.library.settings.GamingSettingsCatalog
import dev.droidtop.library.settings.SettingsScreenRegistry
import dev.droidtop.library.settings.words
import dev.droidtop.shell.gamepad.pc.GamingEmptyLibrary
import dev.droidtop.shell.gamepad.pc.GamingEmptyLibraryFocus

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
        focus = remember { GamingEmptyLibraryFocus() },
        secondaryAction = { modifier ->
            Row(horizontalArrangement = Arrangement.spacedBy(Space.Md), verticalAlignment = Alignment.CenterVertically) {
                GetGamesChip(modifier, pc = pc, onChanged = onChanged)
                WhereToStartChip()
            }
        },
    )
}

/**
 * Settings > System > Help's first page, from an empty library (mytop-project/tracker#628, the owner's option 2 on
 * 2026-12-11): where games come from and how to find the way around. Opens the page in a sheet over the library; draws
 * nothing in a build that registers no Help page.
 */
@Composable
internal fun WhereToStartChip(modifier: Modifier = Modifier) {
    val help = remember { SettingsScreenRegistry.get(GamingSettingsCatalog.HELP_SCREEN_ID) } ?: return
    var open by remember { mutableStateOf(false) }
    ShellChip(words(dev.droidtop.runtime.R.string.help_where_to_start_chip), modifier = modifier, onClick = { open = true })
    if (open) {
        CatalogSheet(root = help, initialFocusId = HELP_FIRST_PAGE_ID, onExit = { open = false })
    }
}

/** Help's "Where to start" row, where the sheet opens with focus. */
internal const val HELP_FIRST_PAGE_ID = "help_start"
