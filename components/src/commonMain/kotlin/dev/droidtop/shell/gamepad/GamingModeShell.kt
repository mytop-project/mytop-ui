package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import dev.droidtop.lib.ui.contract.Answer
import dev.droidtop.library.LibraryEntry
import dev.droidtop.lib.ui.tokens.ThemePalette
import dev.droidtop.lib.ui.tokens.defaultGamingPalette
import dev.droidtop.shell.gamepad.host.GamingHost
import dev.droidtop.shell.gamepad.host.LocalGamingHost
import dev.droidtop.shell.gamepad.input.activeHintPairs
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.HintBinding
import dev.droidtop.shell.gamepad.input.ShellMenus
import dev.droidtop.shell.gamepad.input.gamingShellShortcuts
import dev.droidtop.shell.gamepad.pc.GamingGameScreen
import dev.droidtop.shell.gamepad.pc.GamingHomeCursor
import dev.droidtop.shell.gamepad.pc.GamingHomeScreen
import dev.droidtop.shell.gamepad.pc.GamingPcGamesScreen
import dev.droidtop.shell.gamepad.pc.GamingPcGamesState
import dev.droidtop.shell.gamepad.pc.GamingRetroGamesScreen
import dev.droidtop.shell.gamepad.pc.GamingRetroGamesState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The whole of Gaming Mode for a program that answers [GamingHost]: the shell, its left menu (Start) and Home.
 * [page] draws a section that has not moved into the library yet; [onManageGame] opens what the host still has of a
 * game on screens of its own.
 */
@Composable
fun GamingModeShell(
    host: GamingHost,
    window: ShellWindow,
    palette: ThemePalette = defaultGamingPalette(false),
    now: () -> Long = { kotlin.time.Clock.System.now().toEpochMilliseconds() },
    menuOpenAtStart: Boolean = false,
    onManageGame: ((LibraryEntry) -> Unit)? = null,
    openGameAtStart: String? = null,
    onManageLibrary: (() -> Unit)? = null,
    sectionAtStart: GamingSection = GamingSection.HOME,
    quickOpenAtStart: Boolean = false,
    page: @Composable (GamingSection) -> Unit = { GamingSectionNotYet(it) },
) {
    GamingMode(
        theme = { body -> GamingModeTheme(palette, content = body) },
        window = { GamingModeWindow(window) },
    ) {
        GamingShellContent(
            host, now, menuOpenAtStart, onManageGame, openGameAtStart, onManageLibrary, sectionAtStart, quickOpenAtStart, page,
        )
    }
}

/**
 * [GamingModeShell] without the Gaming Mode frame around it, for a program that already draws inside [GamingMode] with
 * its own theme, window and key mapping.
 */
@Composable
fun GamingShellContent(
    host: GamingHost,
    now: () -> Long = { kotlin.time.Clock.System.now().toEpochMilliseconds() },
    menuOpenAtStart: Boolean = false,
    onManageGame: ((LibraryEntry) -> Unit)? = null,
    openGameAtStart: String? = null,
    onManageLibrary: (() -> Unit)? = null,
    sectionAtStart: GamingSection = GamingSection.HOME,
    quickOpenAtStart: Boolean = false,
    page: @Composable (GamingSection) -> Unit = { GamingSectionNotYet(it) },
) {
    CompositionLocalProvider(LocalGamingHost provides host) {
        ShellBody(now, menuOpenAtStart, onManageGame, openGameAtStart, onManageLibrary, sectionAtStart, quickOpenAtStart, page)
    }
}

/** What a section says until its screens are in the library. */
@Composable
fun GamingSectionNotYet(section: GamingSection) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text("${section.displayName()} is not here yet.", color = MenuTokens.OnSurfaceMuted, style = TypeRole.body)
    }
}

@Composable
private fun ShellBody(
    now: () -> Long,
    menuOpenAtStart: Boolean,
    onManageGame: ((LibraryEntry) -> Unit)?,
    openGameAtStart: String?,
    onManageLibrary: (() -> Unit)?,
    sectionAtStart: GamingSection,
    quickOpenAtStart: Boolean,
    page: @Composable (GamingSection) -> Unit,
) {
    val host = LocalGamingHost.current
    val nav = remember { ShellBackStack(sectionAtStart) }
    var menuOpen by remember { mutableStateOf(menuOpenAtStart) }
    var quickOpen by remember { mutableStateOf(quickOpenAtStart) }
    val menus = remember {
        ShellMenus(
            openLeft = {
                quickOpen = false
                menuOpen = true
            },
            openQuick = {
                menuOpen = false
                quickOpen = true
            },
        )
    }
    val shoulders = remember { ShoulderStripRegistry() }
    val anchor = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val games by host.library.games.collectAsState()
    val running by host.launcher.running.collectAsState()
    val runningGame = games?.firstOrNull { it.id in running }
    val opened = remember { now() }
    val homeCursor = remember { GamingHomeCursor() }
    val pcGames = remember { GamingPcGamesState() }
    val retroGames = remember { GamingRetroGamesState() }
    var openId by remember { mutableStateOf(openGameAtStart) }
    var pageHints by remember { mutableStateOf<List<HintBinding>>(emptyList()) }
    val openGame = openId?.let { id -> games?.firstOrNull { it.id == id } }
    // Why the last Play did not start the game, until the next try or a few seconds pass.
    var notice by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(6_000)
            notice = null
        }
    }
    fun play(game: LibraryEntry) {
        notice = "Starting ${game.title}…"
        scope.launch {
            notice = when (val answer = host.launcher.launch(game.id)) {
                is Answer.Ok -> null
                is Answer.Error -> answer.message
                is Answer.Unavailable -> answer.message
                is Answer.Pending -> "Starting ${game.title}…"
            }
        }
    }

    val catalogFooter = remember { CatalogFooterController() }
    val catalogActive = openGame == null && host.catalogFor(nav.section) != null
    val currentManageLibrary by rememberUpdatedState(onManageLibrary)
    fun canManagePcLibrary(): Boolean =
        nav.section == GamingSection.PC_GAMES &&
            host.library.games.value?.any { it.id == openId } != true &&
            !menuOpen && !quickOpen && !pcGames.sorting && currentManageLibrary != null
    val hints = buildList {
        if (openGame != null) {
            pageHints.filter { it.bound() }.forEach { add(it.action to it.label) }
        } else if (nav.section == GamingSection.HOME) {
            add(GamepadAction.A to "Open")
            add(GamepadAction.X to "Play")
        } else if (nav.section == GamingSection.PC_GAMES) {
            add(GamepadAction.A to "Open")
            add(GamepadAction.X to "Play")
            if (pcGames.tab > 0) add(GamepadAction.Y to "Sort")
            if (canManagePcLibrary()) add(GamepadAction.SELECT to "Add games")
        } else if (nav.section == GamingSection.GAMES && host.systems != null) {
            add(GamepadAction.A to "Open")
            add(GamepadAction.X to "Play")
            add(GamepadAction.Y to "System options")
        }
        if (!catalogActive && nav.section == GamingSection.SETTINGS && host.settings != null && openGame == null) {
            add(GamepadAction.A to "Change")
            add(GamepadAction.B to "Back")
        }
        add(GamepadAction.START to "Menu")
        add(GamepadAction.R2 to "Quick menu")
    }

    Box(
        Modifier.fillMaxSize().gamingShellShortcuts(
            menus, shoulders, detailOpen = openGame != null, enabled = !menuOpen && !quickOpen,
        ),
    ) {
        Column(Modifier.fillMaxSize()) {
            GamingShellFrame(
                screenKey = nav.section,
                focusAnchor = anchor,
                helpOwner = HelpRowOwner.SHELL,
                helpClaim = HelpRowClaim.NONE,
                helpSlot = null,
                helpRow = { background ->
                    // Read the current catalog declaration inside the footer's own composition scope.
                    val shownHints = if (!catalogActive) hints else if (catalogFooter.blocked) emptyList()
                    else activeHintPairs(catalogFooter.bindings) +
                        listOf(GamepadAction.START to "Menu", GamepadAction.R2 to "Quick menu")
                    GamingHintBar(
                        hints = shownHints,
                        press = { action ->
                            if (!catalogActive) {
                                if (action == GamepadAction.SELECT && canManagePcLibrary()) currentManageLibrary?.invoke()
                                else menus.handle(action)
                            } else if (!menuOpen && !quickOpen && !catalogFooter.blocked && !menus.handle(action)) {
                                catalogFooter.dispatch(action)
                            }
                        },
                        background = background,
                    )
                },
                status = { modifier ->
                    val device = host.device
                    if (device != null) {
                        FloatingGamingStatus(
                            activity = {},
                            readout = {
                                GamingStatusReadout(
                                    clock = device.clock(),
                                    status = device.status(),
                                    showBatteryPercent = true,
                                    onClick = { menus.openQuick() },
                                )
                            },
                            modifier = modifier,
                        )
                    }
                },
                animateScreenChanges = false,
                menus = menus,
                shoulderStrips = shoulders,
            ) { section ->
                val sectionCatalog = host.catalogFor(section)
                if (openGame != null) {
                    GamingGameScreen(
                        entry = openGame,
                        onPlay = { play(openGame) },
                        onBack = { openId = null },
                        hints = { pageHints = it },
                        onManage = onManageGame?.let { manage -> { manage(openGame) } },
                        active = !menuOpen && !quickOpen,
                    )
                } else if (section == GamingSection.HOME) {
                    GamingHomeScreen(
                        now = opened,
                        active = !menuOpen && !quickOpen,
                        onOpen = { openId = it.id },
                        onPlay = ::play,
                        cursor = homeCursor,
                        destinations = host.sections.filter { it != GamingSection.HOME },
                        onDestination = { nav.openSection(it) },
                    )
                } else if (section == GamingSection.PC_GAMES) {
                    GamingPcGamesScreen(
                        state = pcGames,
                        now = opened,
                        active = !menuOpen && !quickOpen,
                        onOpen = { openId = it.id },
                        onPlay = ::play,
                        onManage = onManageLibrary,
                    )
                } else if (section == GamingSection.GAMES && host.systems != null) {
                    GamingRetroGamesScreen(
                        systems = host.systems,
                        state = retroGames,
                        now = opened,
                        active = !menuOpen && !quickOpen,
                        onOpen = { openId = it.id },
                        onPlay = ::play,
                    )
                } else if (sectionCatalog != null) {
                    // Both catalogs share exact nested Back handling. Only Settings has global search.
                    CatalogNavigator(
                        root = sectionCatalog,
                        onExit = { nav.openSection(host.sections.first()) },
                        showSearch = section == GamingSection.SETTINGS,
                        footer = catalogFooter,
                    )
                } else if (section == GamingSection.SETTINGS && host.settings != null) {
                    GamingSettingsScreen(host.settings)
                } else if (section == GamingSection.DOWNLOADS && host.downloads != null) {
                    GamingSettingsScreen(host.downloads, refreshMs = 3_000)
                } else {
                    page(section)
                }
            }
        }
        notice?.let { message ->
            Text(
                message,
                color = MenuTokens.OnSurfaceMuted,
                style = TypeRole.body,
                modifier = Modifier.align(Alignment.TopEnd).padding(Space.Md),
            )
        }
        if (quickOpen) {
            GamingShellQuickMenu(
                onDismiss = { quickOpen = false },
                openMainMenu = {
                    quickOpen = false
                    menuOpen = true
                },
                openGame = { openId = it.id },
                openSection = {
                    openId = null
                    nav.openSection(it)
                },
            )
        }
        if (menuOpen) {
            val entries = remember(host.sections) { leftMenuEntries(host.sections) }
            GamingMainMenu(
                window = LocalShellWindow.current,
                destinations = entries,
                initialDestination = leftMenuStartIndex(entries, nav.section),
                runningTitle = runningGame?.title,
                runningLabel = "Resume",
                destinationKey = { it.key },
                destinationLabel = { it.label },
                isCurrent = { it.isAt(nav.section) },
                onRunningGame = {
                    menuOpen = false
                    openId = runningGame?.id
                },
                onDestination = {
                    openId = null
                    nav.openSection(it.section)
                    menuOpen = false
                },
                onOpenQuickMenu = {
                    menuOpen = false
                    quickOpen = true
                },
                onDismiss = { menuOpen = false },
                dialog = { _, panel -> panel() },
                footer = { footerHints, press ->
                    GamingHintBar(hints = footerHints, press = press, background = Color.Transparent, modifier = Modifier.fillMaxWidth())
                },
                icon = { entry, tint, modifier -> QuickGlyphIcon(entry.section.quickGlyph, tint, modifier) },
            )
        }
    }
}
