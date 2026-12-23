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
import dev.droidtop.shell.gamepad.GamingLibraryChoiceRow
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
import dev.droidtop.shell.gamepad.host.GamingSystemBios
import dev.droidtop.shell.gamepad.host.GamingSystemEmulators
import dev.droidtop.shell.gamepad.host.GamingSystems
import dev.droidtop.shell.gamepad.host.LocalGamingHost
import dev.droidtop.shell.gamepad.host.OTHER_SYSTEM
import dev.droidtop.shell.gamepad.host.gamingRetroSystems
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadPress
import dev.droidtop.shell.gamepad.input.onPad
import dev.droidtop.shell.gamepad.requestFocusWhenAttached
import kotlinx.coroutines.launch

/** Where Retro Games is, kept by the shell so it is where it was after a game's page. */
class GamingRetroGamesState {
    /** The system shown, by id, so a system added or removed does not move the person to another one. */
    var system by mutableStateOf<String?>(null)
    var card by mutableIntStateOf(0)
    var options by mutableStateOf(false)
}

/** What the system options sheet shows: its rows, then the emulator or BIOS sheet one of them opens. */
private enum class RetroSheet { OPTIONS, EMULATOR, BIOS }

/**
 * Retro Games (mytop-project/tracker#1002 Design B): one tab per system that has games, changed with L1 and R1, each a
 * grid of that system's games. A opens a game, X plays it, Y opens the system's options: the emulator its games run
 * with ([GamingSystems.emulators]) and the firmware it needs ([GamingSystems.bios]). The games are the library's,
 * split from PC Games by [GamingSystems.isRetro].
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
    val list = games
    if (list == null) {
        Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) { ShellLoading() }
        return
    }
    val grouped = remember(list, systems) { gamingRetroSystems(list, systems) }
    // Names are read as the screen draws, so a host that learns them after the games arrive shows them when it does.
    val groups = grouped.map { if (it.id == OTHER_SYSTEM) it else it.copy(name = systems.systemName(it.id)) }.sortedBy { it.name.lowercase() }
    val tab = groups.indexOfFirst { it.id == state.system }.coerceAtLeast(0)
    val group = groups.getOrNull(tab)
    val entries = group?.games.orEmpty()
    val card = state.card.coerceIn(0, entries.lastIndex.coerceAtLeast(0))
    val gridState = rememberLazyGridState()
    val focus = remember { FocusRequester() }
    LaunchedEffect(active, state.options) { if (active && !state.options) requestFocusWhenAttached(focus, "Retro Games") }
    LaunchedEffect(tab, card) { if (entries.isNotEmpty()) gridState.animateScrollToItem(card) }

    fun showTab(next: Int) {
        val target = groups.getOrNull(next.coerceIn(0, groups.lastIndex.coerceAtLeast(0))) ?: return
        if (target.id != group?.id) {
            state.system = target.id
            state.card = 0
        }
    }

    Box(modifier.fillMaxSize()) {
        Column(
            Modifier.fillMaxSize().focusRequester(focus).onPad { press ->
                val current = entries.getOrNull(card)
                when (press.action) {
                    GamepadAction.L -> showTab(tab - 1)
                    GamepadAction.R -> showTab(tab + 1)
                    GamepadAction.A -> current?.let(onOpen) ?: return@onPad false
                    GamepadAction.X -> current?.let(onPlay) ?: return@onPad false
                    GamepadAction.Y -> if (group != null && group.id != OTHER_SYSTEM) state.options = true else return@onPad false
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
                RetroEmptyLine("No retro games yet. Add a folder of ROMs in Settings, or a system folder such as ROMs/snes.")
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
            GamingRetroSystemOptions(systems, group.id, group.name, onDismiss = { state.options = false })
        }
    }
}

/**
 * One system's options: the emulator its games run with and the firmware it needs. Each answer the host gives shows
 * under the rows until the sheet closes.
 */
@Composable
fun GamingRetroSystemOptions(systems: GamingSystems, systemId: String, systemName: String, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var emulators by remember(systemId) { mutableStateOf<GamingSystemEmulators?>(null) }
    var bios by remember(systemId) { mutableStateOf<GamingSystemBios?>(null) }
    var loaded by remember(systemId) { mutableStateOf(false) }
    var reload by remember { mutableIntStateOf(0) }
    var sheet by remember { mutableStateOf(RetroSheet.OPTIONS) }
    var message by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(systemId, reload) {
        emulators = systems.emulators?.forSystem(systemId)
        bios = systems.bios?.forSystem(systemId)
        loaded = true
    }
    val current = emulators
    val firmware = bios
    when (sheet) {
        RetroSheet.OPTIONS -> {
            val rows = buildList {
                if (systems.emulators != null) {
                    add(
                        RetroRow(
                            title = "Emulator",
                            value = if (!loaded) "Loading…" else emulatorSummary(current),
                            subtitle = current?.let { emulatorDetail(it) },
                            opens = current != null && current.choices.isNotEmpty(),
                        ) { sheet = RetroSheet.EMULATOR },
                    )
                }
                if (systems.bios != null) {
                    add(
                        RetroRow(
                            title = "BIOS",
                            value = if (!loaded) "Loading…" else biosSummary(firmware),
                            subtitle = null,
                            opens = firmware != null && firmware.files.isNotEmpty(),
                        ) { sheet = RetroSheet.BIOS },
                    )
                }
            }
            RetroSheetPanel(systemName, rows, footer = message, onDismiss = onDismiss)
        }
        RetroSheet.EMULATOR -> {
            val choices = current?.choices.orEmpty()
            val rows = listOf(
                RetroRow("Default", if (current?.chosenByPerson == false) "✓" else null, "Whatever ${appName()} picks for $systemName", true) {
                    scope.launch {
                        message = answerLine(systems.emulators?.choose(systemId, null), "Back to the default emulator")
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
                        message = answerLine(systems.emulators?.choose(systemId, choice.id), "$systemName games run with ${choice.name}")
                        reload++
                    }
                    sheet = RetroSheet.OPTIONS
                }
            }
            RetroSheetPanel("Emulator", rows, footer = null, onDismiss = { sheet = RetroSheet.OPTIONS })
        }
        RetroSheet.BIOS -> {
            val rows = firmware?.files.orEmpty().map { file ->
                RetroRow(file.file, file.state.label, file.found, opens = false) {}
            }
            RetroSheetPanel("BIOS", rows, footer = null, onDismiss = { sheet = RetroSheet.OPTIONS })
        }
    }
}

private fun appName(): String = "Gaming Mode"

private fun answerLine(answer: Answer?, ok: String): String = when (answer) {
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

@Composable
private fun RetroSheetPanel(title: String, rows: List<RetroRow>, footer: String?, onDismiss: () -> Unit) {
    var index by remember(title, rows.size) { mutableIntStateOf(0) }
    val modifier = Modifier.width(LocalShellWindow.current.panelWidth(560.dp))
    GamingMenuPanel(modifier, title, title, { press: PadPress ->
        when (press.action) {
            GamepadAction.UP, GamepadAction.DOWN -> index = gamingMenuMove(index, rows.size, press)
            GamepadAction.A -> rows.getOrNull(index)?.takeIf { it.opens }?.onChoose?.invoke()
            GamepadAction.B, GamepadAction.BACK, GamepadAction.Y -> onDismiss()
            else -> Unit
        }
        true
    }) {
        if (rows.isEmpty()) {
            Text("Nothing to show.", color = MenuTokens.OnSurfaceMuted, style = TypeRole.body)
        }
        rows.forEachIndexed { position, row ->
            GamingLibraryChoiceRow(
                title = row.title,
                value = row.value,
                selected = index == position,
                subtitle = row.subtitle,
                chevron = row.opens && row.value != "✓",
                onClick = { if (row.opens) row.onChoose() },
            )
        }
        footer?.let { Text(it, color = MenuTokens.OnSurfaceMuted, style = TypeRole.body) }
    }
}

@Composable
private fun RetroEmptyLine(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = MenuTokens.OnSurfaceMuted, style = TypeRole.body)
    }
}
