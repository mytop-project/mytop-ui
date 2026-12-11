package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.droidtop.library.LibraryEntry
import dev.droidtop.shell.gamepad.host.LocalGamingHost
import kotlinx.coroutines.launch

private class QuickAction(val label: String, val glyph: QuickGlyph, val run: () -> Unit)

/**
 * The Quick Menu over the shell (docs/SPEC.md 7f, "Quick Menu"): the games that are running, each to open or close,
 * and the way to the places the host offers. The sections that read the machine (sound, display, network, power)
 * come as the host answers for them.
 */
@Composable
internal fun GamingShellQuickMenu(
    onDismiss: () -> Unit,
    openMainMenu: () -> Unit,
    openGame: (LibraryEntry) -> Unit,
    openSection: (GamingSection) -> Unit,
) {
    val host = LocalGamingHost.current
    val scope = rememberCoroutineScope()
    val games by host.library.games.collectAsState()
    val running by host.launcher.running.collectAsState()
    val open = games.orEmpty().filter { it.id in running }
    var tile by remember { mutableIntStateOf(0) }
    val actions = host.sections.filter { it != GamingSection.HOME }.map { section ->
        QuickAction(section.displayName(), section.quickGlyph) {
            onDismiss()
            openSection(section)
        }
    } + QuickAction("Check for new games", QuickGlyph.UPDATE) {
        scope.launch { host.library.rescan() }
        onDismiss()
    }

    GamingQuickMenu(
        window = LocalShellWindow.current,
        onDismiss = onDismiss,
        openMainMenu = openMainMenu,
        startSection = null,
        dialog = { _, panel -> panel() },
        sectionState = {
            GamingQuickMenuSections(
                listOf(QuickSection.APPS, QuickSection.SYSTEM),
                if (open.isEmpty()) QuickSection.SYSTEM else QuickSection.APPS,
            )
        },
        capturePanelFocus = true,
    ) { section, close ->
        Box(Modifier.weight(1f).padding(horizontal = LocalShellWindow.current.edgePadding)) {
            if (section == QuickSection.APPS) {
                GamingRunningAppsPane(empty = open.isEmpty(), emptyLabel = "No game is running.") {
                    open.forEach { game ->
                        GamingRunningAppRow(
                            title = game.title,
                            onOpen = {
                                close()
                                openGame(game)
                            },
                            openLabel = "Open",
                            closeLabel = "Quit",
                            onClose = { scope.launch { host.launcher.quit(game.id) } },
                        )
                    }
                }
            } else {
                GamingQuickSettingsPane(
                    tiles = actions,
                    selected = tile.coerceIn(0, actions.lastIndex),
                    onSelect = { tile = it },
                    onActivate = { it.run() },
                    tileKey = { it.label },
                    focusOnEntry = true,
                ) { action, focused, onClick ->
                    GamingQuickTile(label = action.label, glyph = action.glyph, focused = focused, opens = true, onClick = onClick)
                }
            }
        }
    }
}
