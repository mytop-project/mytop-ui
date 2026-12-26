package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import dev.droidtop.lib.ui.contract.Answer
import dev.droidtop.library.LibraryEntry
import dev.droidtop.shell.gamepad.GamingDetailFactRow
import dev.droidtop.shell.gamepad.GamingLibraryChoiceRow
import dev.droidtop.shell.gamepad.GamingPageFact
import dev.droidtop.shell.gamepad.PageTab
import dev.droidtop.shell.gamepad.GamingMenuPanel
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.ShellLoading
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.ViewStrip
import dev.droidtop.shell.gamepad.gamingGridColumns
import dev.droidtop.shell.gamepad.gamingMenuMove
import dev.droidtop.shell.gamepad.gridDirection
import dev.droidtop.shell.gamepad.gridPadTarget
import dev.droidtop.shell.gamepad.GamingLibrarySortSheet
import dev.droidtop.shell.gamepad.GamingSortChoice
import dev.droidtop.shell.gamepad.host.GamingCollection
import dev.droidtop.shell.gamepad.host.GamingRetroLaunchProblem
import dev.droidtop.shell.gamepad.host.GamingRetroSystem
import dev.droidtop.shell.gamepad.host.GamingRomFolder
import dev.droidtop.shell.gamepad.host.GamingSystemBios
import dev.droidtop.shell.gamepad.host.LAST_PLAYED_RETRO_GAMES
import dev.droidtop.shell.gamepad.host.GamingSystemEmulators
import dev.droidtop.shell.gamepad.host.GamingSystems
import dev.droidtop.shell.gamepad.host.LocalGamingHost
import dev.droidtop.shell.gamepad.host.OTHER_SYSTEM
import dev.droidtop.shell.gamepad.host.gamingRetroTabs
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.requestFocusWhenAttached
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Where Retro Games is, kept by the shell so it is where it was after a game's page. */
class GamingRetroGamesState {
    /** The tab shown, by id, so a system added or removed does not move the person to another one. */
    var system by mutableStateOf<String?>(null)
    var card by mutableIntStateOf(0)
    var options by mutableStateOf(false)

    /** Each tab's sort by tab id; a tab not here has its default ([retroDefaultSort]). */
    val sorts = mutableStateMapOf<String, GamingGridSort>()

    /** The game whose Play the host stopped, and why ([GamingSystems.launchProblem]). */
    var problem by mutableStateOf<Pair<LibraryEntry, GamingRetroLaunchProblem>?>(null)

    /** The system whose emulator choice the launch problem opened. */
    var emulatorFor by mutableStateOf<String?>(null)
}

/** What the options sheet shows: its rows, then the emulator, BIOS or sort sheet one of them opens. */
private enum class RetroSheet { OPTIONS, EMULATOR, BIOS, SORT }

/** A tab's sort before the person picks one: Last played opens newest first, every other tab A to Z. */
internal fun retroDefaultSort(tabId: String): GamingGridSort =
    if (tabId == LAST_PLAYED_RETRO_GAMES) GamingGridSort.PLAYED else GamingGridSort.NAME

/**
 * Retro Games (mytop-project/tracker#1002 Design B): All games, one tab per system that has games, then Favourites,
 * Last played and the person's own collections ([gamingRetroTabs]), changed with L1 and R1, each a grid of its games.
 * A opens a game, X plays it (after [GamingSystems.launchProblem], which may offer a fix or the emulator choice), Y
 * opens the tab's options: Sort by, and on a system's tab the emulator its games run with ([GamingSystems.emulators])
 * and the firmware it needs ([GamingSystems.bios]); artwork ([GamingSystems.scraper]) and game folders
 * ([GamingSystems.romFolders]) where the host has them. The games are the library's, split from PC Games by
 * [GamingSystems.isRetro].
 */
@Composable
fun GamingRetroGamesScreen(
    systems: GamingSystems,
    state: GamingRetroGamesState,
    now: Long,
    active: Boolean,
    onOpen: (LibraryEntry) -> Unit,
    onPlay: (LibraryEntry) -> Unit,
    modifier: Modifier = Modifier,
    cardSize: CardSize = CardSize.STANDARD,
) {
    val host = LocalGamingHost.current
    val games by host.library.games.collectAsState()
    val noCollections = remember { MutableStateFlow(emptyList<GamingCollection>()) }
    val own by (host.collections?.collections ?: noCollections).collectAsState()
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    val list = games
    if (list == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ShellLoading() }
        return
    }
    val tabs = remember(list, systems, own) { gamingRetroTabs(list, systems, own) }
    // Names are read as the screen draws, so a host that learns them after the games arrive shows them when it does;
    // the systems stay in name order between All games and the collections.
    val groups = run {
        val named = tabs.map { if (it.collection || it.id == OTHER_SYSTEM) it else it.copy(name = systems.systemName(it.id)) }
        val lead = named.takeWhile { it.collection }
        val middle = named.drop(lead.size).takeWhile { !it.collection }.sortedBy { it.name.lowercase() }
        lead + middle + named.drop(lead.size + middle.size)
    }
    val tab = groups.indexOfFirst { it.id == state.system }.coerceAtLeast(0)
    val group = groups.getOrNull(tab)
    val sort = group?.let { state.sorts[it.id] ?: retroDefaultSort(it.id) } ?: GamingGridSort.NAME
    val entries = remember(group, sort) { group?.games?.let { gamingSorted(it, sort) }.orEmpty() }
    val card = state.card.coerceIn(0, entries.lastIndex.coerceAtLeast(0))
    val gridState = rememberLazyGridState()
    val focus = remember { FocusRequester() }
    val overlay = state.options || state.problem != null || state.emulatorFor != null
    LaunchedEffect(active, overlay) { if (active && !overlay) requestFocusWhenAttached(focus, "Retro Games") }
    LaunchedEffect(tab, card) { if (entries.isNotEmpty()) gridState.animateScrollToItem(card) }

    fun showTab(next: Int) {
        val target = groups.getOrNull(next.coerceIn(0, groups.lastIndex.coerceAtLeast(0))) ?: return
        if (target.id != group?.id) {
            state.system = target.id
            state.card = 0
        }
    }

    fun play(entry: LibraryEntry) {
        scope.launch {
            val problem = systems.launchProblem(entry)
            if (problem == null) onPlay(entry) else state.problem = entry to problem
        }
    }

    fun setUpFolders() {
        val folders = systems.romFolders ?: return
        scope.launch { message = answerLine(folders.setUp(), null) }
    }

    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().focusRequester(focus).onPad { press ->
                val current = entries.getOrNull(card)
                when (press.action) {
                    GamepadAction.L -> showTab(tab - 1)
                    GamepadAction.R -> showTab(tab + 1)
                    GamepadAction.A -> when {
                        current != null -> onOpen(current)
                        groups.isEmpty() && systems.romFolders != null -> setUpFolders()
                        else -> return@onPad false
                    }
                    GamepadAction.X -> current?.let(::play) ?: return@onPad false
                    GamepadAction.Y -> if (group != null) state.options = true else return@onPad false
                    GamepadAction.UP, GamepadAction.DOWN, GamepadAction.LEFT, GamepadAction.RIGHT -> {
                        val direction = gridDirection(press.action) ?: return@onPad false
                        val columns = gridState.layoutInfo.gamingGridColumns(entries.size)
                        gridPadTarget(card, entries.size, columns, direction)?.let { state.card = it }
                    }
                    else -> return@onPad false
                }
                true
            }.focusable(),
        ) {
            if (groups.isEmpty()) {
                RetroEmptyLine(
                    if (systems.romFolders != null) {
                        "No retro games yet. Press A to set up your game folders, or add a system folder such as ROMs/snes."
                    } else {
                        "No retro games yet. Add a folder of ROMs in Settings, or a system folder such as ROMs/snes."
                    },
                    message,
                )
            } else {
                ViewStrip(
                    labels = groups.map { "${it.name} · ${it.games.size}" },
                    active = tab,
                    focused = null,
                    pill = null,
                    onSelect = ::showTab,
                    onClearPill = {},
                )
                GamingLibraryGrid(
                    entries = entries,
                    state = gridState,
                    cardSize = cardSize,
                    gridTop = 12.dp,
                    entryKey = LibraryEntry::id,
                ) { index, entry, width ->
                    GamingEntryCapsule(entry, now, index == card, width, CAPSULE_ASPECT, hero = false) {
                        state.card = index
                        onOpen(entry)
                    }
                }
            }
        }
        if (state.options && group != null) {
            GamingRetroListOptions(
                systems = systems,
                tab = group,
                sort = sort,
                onSort = {
                    state.sorts[group.id] = it
                    state.card = 0
                },
                onDismiss = { state.options = false },
            )
        }
        state.problem?.let { (entry, problem) ->
            GamingRetroLaunchProblemSheet(
                systems = systems,
                entry = entry,
                problem = problem,
                onChooseEmulator = {
                    state.problem = null
                    state.emulatorFor = entry.systemId
                },
                onDismiss = { state.problem = null },
            )
        }
        state.emulatorFor?.let { systemId ->
            RetroOptions(
                systems = systems,
                systemId = systemId,
                title = systems.systemName(systemId),
                gameIds = emptyList(),
                sort = null,
                onSort = {},
                start = RetroSheet.EMULATOR,
                onDismiss = { state.emulatorFor = null },
            )
        }
    }
}

/**
 * One system's options: the emulator its games run with and the firmware it needs (and artwork and game folders where
 * the host has them). Each answer the host gives shows under the rows until the sheet closes.
 */
@Composable
fun GamingRetroSystemOptions(systems: GamingSystems, systemId: String, systemName: String, onDismiss: () -> Unit) {
    RetroOptions(systems, systemId, systemName, emptyList(), sort = null, onSort = {}, start = RetroSheet.OPTIONS, onDismiss = onDismiss)
}

/**
 * A Retro Games tab's options: Sort by, then for a system's tab its emulator and BIOS, then artwork for the tab's games
 * and the game folders, where the host has them.
 */
@Composable
fun GamingRetroListOptions(
    systems: GamingSystems,
    tab: GamingRetroSystem,
    sort: GamingGridSort,
    onSort: (GamingGridSort) -> Unit,
    onDismiss: () -> Unit,
) {
    val systemId = tab.id.takeUnless { tab.collection || it == OTHER_SYSTEM }
    RetroOptions(systems, systemId, tab.name, tab.games.map { it.id }, sort, onSort, RetroSheet.OPTIONS, onDismiss)
}

/** Why Play stopped, with the host's fix and the system's emulator choice. */
@Composable
fun GamingRetroLaunchProblemSheet(
    systems: GamingSystems,
    entry: LibraryEntry,
    problem: GamingRetroLaunchProblem,
    onChooseEmulator: () -> Unit,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var message by remember(entry.id) { mutableStateOf<String?>(null) }
    val rows = buildList {
        problem.fix?.let { fix ->
            add(
                RetroRow(fix, null, null, opens = true) {
                    scope.launch {
                        val answer = systems.fixLaunchProblem(entry)
                        if (answer is Answer.Ok) onDismiss() else message = answerLine(answer, null)
                    }
                },
            )
        }
        if (systems.emulators != null && entry.systemId != null) {
            add(RetroRow("Choose an emulator", null, null, opens = true, onChoose = onChooseEmulator))
        }
        add(RetroRow("Close", null, null, opens = true, onChoose = onDismiss))
    }
    RetroSheetPanel(entry.title, rows, lead = problem.message, footer = message, onDismiss = onDismiss)
}

@Composable
private fun RetroOptions(
    systems: GamingSystems,
    systemId: String?,
    title: String,
    gameIds: List<String>,
    sort: GamingGridSort?,
    onSort: (GamingGridSort) -> Unit,
    start: RetroSheet,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var emulators by remember(systemId) { mutableStateOf<GamingSystemEmulators?>(null) }
    var bios by remember(systemId) { mutableStateOf<GamingSystemBios?>(null) }
    var folders by remember { mutableStateOf<List<GamingRomFolder>?>(null) }
    var loaded by remember(systemId) { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var sheet by remember { mutableStateOf(start) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(systemId, reload) {
        if (systemId != null) {
            emulators = systems.emulators?.forSystem(systemId)
            bios = systems.bios?.forSystem(systemId)
        }
        folders = systems.romFolders?.folders()
        loaded = true
    }
    val current = emulators
    val firmware = bios
    // Back from a sheet the options row opened returns to the options; from the one the sheet opened on, closes it.
    val back: () -> Unit = { if (start == RetroSheet.OPTIONS) sheet = RetroSheet.OPTIONS else onDismiss() }
    when (sheet) {
        RetroSheet.OPTIONS -> {
            val rows = buildList {
                if (sort != null) add(RetroRow("Sort by", sort.title, sort.order, opens = true) { sheet = RetroSheet.SORT })
                if (systemId != null && systems.emulators != null) {
                    add(
                        RetroRow(
                            title = "Emulator",
                            value = if (!loaded) "Loading…" else emulatorSummary(current),
                            subtitle = current?.let { emulatorDetail(it) },
                            opens = current != null && current.choices.isNotEmpty(),
                        ) { sheet = RetroSheet.EMULATOR },
                    )
                }
                if (systemId != null && systems.bios != null) {
                    add(
                        RetroRow(
                            title = "BIOS",
                            value = if (!loaded) "Loading…" else biosSummary(firmware),
                            subtitle = null,
                            opens = firmware != null && firmware.files.isNotEmpty(),
                        ) { sheet = RetroSheet.BIOS },
                    )
                }
                systems.scraper?.let { scraper ->
                    add(
                        RetroRow("Get artwork and details", null, "For the games in $title", opens = systemId != null || gameIds.isNotEmpty()) {
                            scope.launch {
                                val answer = if (systemId != null) scraper.scrapeSystem(systemId) else scraper.scrapeGames(gameIds)
                                message = answerLine(answer, "Getting artwork and details for $title")
                            }
                        },
                    )
                }
                systems.romFolders?.let { romFolders ->
                    add(
                        RetroRow("Game folders", if (!loaded) "Loading…" else folderSummary(folders.orEmpty()), folders?.firstOrNull { !it.present }?.let { "Not found: ${it.path}" }, opens = true) {
                            scope.launch {
                                val answer = romFolders.setUp()
                                if (answer is Answer.Ok) onDismiss() else message = answerLine(answer, null)
                            }
                        },
                    )
                }
            }
            RetroSheetPanel(title, rows, lead = null, footer = message, onDismiss = onDismiss)
        }
        RetroSheet.SORT -> GamingLibrarySortSheet(
            choices = GamingGridSort.entries.map { GamingSortChoice(it.title, it.order) },
            current = (sort ?: GamingGridSort.NAME).ordinal,
            onChoose = {
                onSort(GamingGridSort.entries[it])
                onDismiss()
            },
            onDismiss = { sheet = RetroSheet.OPTIONS },
        )
        RetroSheet.EMULATOR -> {
            val id = systemId ?: return
            val choices = current?.choices.orEmpty()
            val rows = listOf(
                RetroRow("Default", if (current?.chosenByPerson == false) "✓" else null, "Whatever ${appName()} picks for $title", true) {
                    scope.launch {
                        message = answerLine(systems.emulators?.choose(id, null), "Back to the default emulator")
                        reload++
                    }
                    sheet = RetroSheet.OPTIONS
                },
            ) + choices.map { choice ->
                RetroRow(
                    title = choice.name,
                    value = if (current?.chosenByPerson == true && current.chosen == choice.id) "✓" else if (!choice.installed) "Not installed" else null,
                    subtitle = if (!choice.installed) choice.installHint else if (choice.isDefault) "The default" else null,
                    opens = true,
                ) {
                    scope.launch {
                        message = answerLine(systems.emulators?.choose(id, choice.id), "$title games run with ${choice.name}")
                        reload++
                    }
                    sheet = RetroSheet.OPTIONS
                }
            }
            RetroSheetPanel("Emulator", rows, lead = if (!loaded) "Loading…" else null, footer = null, onDismiss = back)
        }
        RetroSheet.BIOS -> {
            val rows = firmware?.files.orEmpty().map { file ->
                RetroRow(file.file, file.state.label, file.found, opens = false) {}
            }
            RetroSheetPanel("BIOS", rows, lead = null, footer = null, onDismiss = back)
        }
    }
}

/** The game folders row's value: how many folders are read, and how many of them are missing. */
internal fun folderSummary(folders: List<GamingRomFolder>): String {
    if (folders.isEmpty()) return "None set up"
    val missing = folders.count { !it.present }
    val count = if (folders.size == 1) "1 folder" else "${folders.size} folders"
    return if (missing == 0) count else "$count, $missing not found"
}

private fun appName(): String = "Gaming Mode"

private fun answerLine(answer: Answer?, ok: String?): String? = when (answer) {
    null, is Answer.Ok -> ok
    is Answer.Error -> answer.message
    is Answer.Unavailable -> answer.message
    is Answer.Pending -> ok
}

/** The emulator row's value: what runs the games now. */
internal fun emulatorSummary(emulators: GamingSystemEmulators?): String {
    emulators ?: return "None known"
    val chosen = emulators.choices.firstOrNull { it.id == emulators.chosen } ?: return "None installed"
    return chosen.name
}

/** The emulator row's second line: whose choice it is, and whether it can run now. */
internal fun emulatorDetail(emulators: GamingSystemEmulators): String? {
    val chosen = emulators.choices.firstOrNull { it.id == emulators.chosen }
        ?: return emulators.choices.firstOrNull { it.installHint != null }?.installHint
    val whose = if (emulators.chosenByPerson) "Your choice" else "The default"
    return if (emulators.ready) whose else "$whose, not ready: ${chosen.installHint ?: "install it first"}"
}

/** The BIOS row's value: ready, or how many files are missing or wrong. */
internal fun biosSummary(bios: GamingSystemBios?): String {
    bios ?: return "Not needed"
    if (bios.ready) return "Ready"
    val bad = bios.files.count { it.state == dev.droidtop.shell.gamepad.host.GamingBiosState.MISSING || it.state == dev.droidtop.shell.gamepad.host.GamingBiosState.WRONG_CHECKSUM }
    return "$bad of ${bios.files.size} missing or wrong"
}

private class RetroRow(
    val title: String,
    val value: String?,
    val subtitle: String?,
    val opens: Boolean,
    val onChoose: () -> Unit,
)

/** Pick an actionable row, preserving it when rows finish loading. No action means no cursor. */
internal fun retroSelectedRow(actionable: List<Int>, previousRow: Int): Int? =
    previousRow.takeIf { it in actionable } ?: actionable.firstOrNull { it >= previousRow } ?: actionable.lastOrNull()

@Composable
private fun RetroSheetPanel(title: String, rows: List<RetroRow>, lead: String?, footer: String?, onDismiss: () -> Unit) {
    var index by remember(title) { mutableIntStateOf(0) }
    val actionable = rows.indices.filter { rows[it].opens }
    val selected = retroSelectedRow(actionable, index)
    val modifier = Modifier.width(LocalShellWindow.current.panelWidth(560.dp))
    GamingMenuPanel(modifier, title, title, { press: PadPress ->
        when (press.action) {
            GamepadAction.UP, GamepadAction.DOWN -> {
                // Use the same panel edge handling for an entirely read-only
                // BIOS list, so D-pad scrolling still reaches its last fact.
                val next = gamingMenuMove((selected?.let(actionable::indexOf) ?: 0).coerceAtLeast(0), actionable.size, press)
                actionable.getOrNull(next)?.let { index = it }
            }
            GamepadAction.A -> {
                val row = selected?.let { rows.getOrNull(it) } ?: return@GamingMenuPanel false
                row.onChoose()
            }
            GamepadAction.B, GamepadAction.BACK, GamepadAction.Y -> onDismiss()
            else -> return@GamingMenuPanel false
        }
        true
    }) {
        lead?.let { Text(it, color = MenuTokens.OnSurface, style = TypeRole.body) }
        if (rows.isEmpty()) {
            Text("Nothing to show.", color = MenuTokens.OnSurfaceMuted, style = TypeRole.body)
        }
        rows.forEachIndexed { position, row ->
            if (row.opens) {
                GamingLibraryChoiceRow(
                    title = row.title,
                    value = row.value,
                    selected = selected == position,
                    subtitle = row.subtitle,
                    chevron = row.value != "✓",
                    onClick = row.onChoose,
                )
            } else {
                // A status is readable, not a disabled action or a phantom
                // focus stop. It has no tap/press accessibility action.
                GamingDetailFactRow(
                    fact = GamingPageFact<Nothing>(row.title, row.value, row.subtitle, tab = PageTab.DETAILS, plainRow = true),
                )
            }
        }
        footer?.let { Text(it, color = MenuTokens.OnSurfaceMuted, style = TypeRole.body) }
    }
}

@Composable
private fun RetroEmptyLine(text: String, message: String?) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(text, color = MenuTokens.OnSurfaceMuted, style = TypeRole.body)
            message?.let { Text(it, color = MenuTokens.OnSurfaceMuted, style = TypeRole.body) }
        }
    }
}
