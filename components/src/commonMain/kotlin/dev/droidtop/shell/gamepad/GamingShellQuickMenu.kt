package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import dev.droidtop.library.LibraryEntry
import dev.droidtop.shell.gamepad.host.LocalGamingHost
import dev.droidtop.shell.gamepad.host.gamingQuickSections
import dev.droidtop.shell.gamepad.input.GamepadAction
import kotlinx.coroutines.launch

private class QuickAction(val label: String, val glyph: QuickGlyph, val run: () -> Unit)

/**
 * The Quick Menu over the shell (docs/SPEC.md 7f, "Quick Menu"): the games that are running, each to open or close,
 * and the way to the places the host offers. The sections that read the machine (sound, display, performance and the
 * rest) are the host's [dev.droidtop.shell.gamepad.host.GamingQuickPanels], each drawn as pages of rows.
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

    val catalogs = host.quickPanels?.sections.orEmpty()
        .filterNot { it == QuickSection.APPS || it == QuickSection.SYSTEM }
        .mapNotNull { section -> host.quickPanels?.catalogPanel(section)?.let { section to it } }
        .toMap()

    var catalogBack by remember { mutableStateOf<(() -> Unit)?>(null) }
    val registerCatalogBack: ((() -> Unit)?) -> Unit = remember { { catalogBack = it } }

    GamingQuickMenu(
        window = LocalShellWindow.current,
        onDismiss = onDismiss,
        openMainMenu = openMainMenu,
        startSection = null,
        dialog = { _, panel -> panel() },
        sectionState = {
            GamingQuickMenuSections(
                gamingQuickSections(host.quickPanels),
                if (open.isEmpty()) QuickSection.SYSTEM else QuickSection.APPS,
            )
        },
        footer = { close ->
            GamingHintBar(
                hints = listOf(GamepadAction.START to "Menu", GamepadAction.B to
                    if (catalogBack == null) "Close" else "Back"),
                press = { action ->
                    when (action) {
                        GamepadAction.START -> openMainMenu()
                        GamepadAction.B -> (catalogBack ?: close)()
                        else -> Unit
                    }
                },
            )
        },
        capturePanelFocus = true,
        panelOwnsBack = { it in catalogs },
    ) { section, close ->
        val catalog = catalogs[section]
        // CatalogPane already supplies the section's own gutters; don't squeeze it a second time.
        val panePadding = if (catalog == null) Modifier.padding(horizontal = LocalShellWindow.current.edgePadding) else Modifier
        Box(Modifier.weight(1f).then(panePadding)) {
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
            } else if (section != QuickSection.SYSTEM) {
                if (catalog != null) {
                    CompositionLocalProvider(LocalSheetNamesPage provides true) {
                        CatalogNavigator(root = catalog, onExit = close, registerBack = registerCatalogBack)
                    }
                } else {
                    val panel = host.quickPanels?.panel(section)
                    if (panel != null) GamingSettingsScreen(panel, refreshMs = 3_000)
                    else GamingSectionNotYetText(section.label)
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

/** What a Quick Menu section says while its host has nothing for it. */
@Composable
private fun GamingSectionNotYetText(label: String) {
    androidx.compose.material3.Text("$label has nothing to show yet.", color = MenuTokens.OnSurfaceMuted, style = TypeRole.body)
}
