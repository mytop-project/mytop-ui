package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import dev.droidtop.library.LibraryEntry
import dev.droidtop.shell.gamepad.ActionRow
import dev.droidtop.shell.gamepad.ActionSheetItem
import dev.droidtop.shell.gamepad.AnchorRect
import dev.droidtop.shell.gamepad.GamingActionSheet
import dev.droidtop.shell.gamepad.GamingAnchoredMenuLayout
import dev.droidtop.shell.gamepad.GamingInPlaceTextField
import dev.droidtop.shell.gamepad.QuickGlyph
import dev.droidtop.shell.gamepad.gamingFavouriteActionLabel
import dev.droidtop.shell.gamepad.gamingThemeGround
import dev.droidtop.shell.gamepad.host.GamingPlayAction
import dev.droidtop.shell.gamepad.host.GamingPlayState
import dev.droidtop.shell.gamepad.host.GamingRunner
import dev.droidtop.shell.gamepad.host.LocalGamingHost
import dev.droidtop.shell.gamepad.input.HintBinding
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private class OpenMenu(val anchor: AnchorRect?, val title: String, val rows: List<ActionRow>, val dismiss: () -> Unit)

/**
 * One game's page (docs/SPEC.md 7i, "The game page"), the same frame droidtop draws, filled through the host:
 * Play (or Quit while it runs), how it runs, favourite, options and the tabs of facts. [hints] receives what the
 * footer should name while the page is up. [onManage], when given, is the Options row for what the host still shows
 * on screens of its own.
 */
@Composable
fun GamingGameScreen(
    entry: LibraryEntry,
    onPlay: () -> Unit,
    onBack: () -> Unit,
    hints: (List<HintBinding>) -> Unit,
    modifier: Modifier = Modifier,
    onManage: (() -> Unit)? = null,
) {
    val host = LocalGamingHost.current
    val scope = rememberCoroutineScope()
    val running by host.launcher.running.collectAsState()
    val isRunning = entry.id in running
    var revision by remember(entry.id) { mutableIntStateOf(0) }
    val play by produceState<GamingPlayState?>(null, entry.id, isRunning, revision) {
        value = host.launcher.playState(entry.id)
    }
    val runners by produceState(emptyList<GamingRunner>(), entry.id, revision) {
        value = host.launcher.runners(entry.id)
    }
    val details by produceState(emptyList<GamingPageFact<Nothing>>(), entry.id, revision) {
        value = host.details?.facts(entry.id).orEmpty()
    }
    var menu by remember(entry.id) { mutableStateOf<OpenMenu?>(null) }

    val state = play
    val verb = when {
        isRunning -> "Quit game"
        state == null -> "Checking…"
        state.action == GamingPlayAction.INSTALL -> "Install"
        state.action == GamingPlayAction.UPDATE -> "Update"
        else -> "Play"
    }
    val primary = GamingPrimaryAction(
        verb = verb,
        detailText = if (isRunning) "" else state?.reason.orEmpty(),
        pressable = isRunning || state?.ready == true,
    )
    val statuses = listOfNotNull(
        state?.let {
            val readiness = gamingPageReadiness(ready = it.ready, runner = it.runner, reason = it.reason, running = isRunning)
            gamingPageStatus(readiness.label, readiness.tone, QuickGlyph.GAMEPAD)
        },
    )
    fun toggleFavourite() {
        scope.launch {
            host.library.setFavorite(entry.id, !entry.favorite)
            host.library.rescan()
        }
    }
    val activity = listOf<GamingPageFact<Nothing>>(
        GamingPageFact("Play time", value = playTimeText(entry.playtimeSeconds), tab = PageTab.ACTIVITY),
        GamingPageFact("Times played", value = entry.playCount.toString(), tab = PageTab.ACTIVITY),
    )
    val rowsByTab = (details + activity).groupBy { it.tab }
    val artwork = host.artwork

    Box(modifier.fillMaxSize()) {
        GamingGamePageFrame(
            pageId = entry.id,
            primaryAction = primary,
            primaryShortcutAvailable = false,
            favourite = entry.favorite,
            strip = listOfNotNull(state?.runner?.let { StripFact("Runs with", it) }),
            rowsByTab = rowsByTab,
            doneLabel = "played",
            optionsHint = "Game options",
            hero = {
                GamingPageHero(
                    title = entry.title,
                    heroCandidates = listOfNotNull(entry.heroUri.takeIf { artwork != null }),
                    cover = entry.artworkUri.takeIf { artwork != null },
                    logo = entry.logoUri.takeIf { artwork != null },
                    statuses = statuses,
                ) { source, _, scale, _, art, _, failed -> artwork?.Art(source, scale, art, failed) }
            },
            editMetadataRows = null,
            optionsRows = { close ->
                listOfNotNull(
                    ActionRow(gamingFavouriteActionLabel(entry.favorite)) {
                        close()
                        toggleFavourite()
                    },
                    onManage?.let { manage ->
                        ActionRow("Versions, saves and files") {
                            close()
                            manage()
                        }
                    },
                )
            },
            runWithRows = if (runners.size < 2) {
                null
            } else {
                { close ->
                    runners.map { runner ->
                        ActionRow(runner.label, detail = "Selected".takeIf { runner.selected }) {
                            close()
                            scope.launch {
                                host.launcher.chooseRunner(entry.id, runner.id)
                                revision++
                            }
                        }
                    }
                }
            },
            onPrimary = {
                if (isRunning) scope.launch { host.launcher.quit(entry.id) } else onPlay()
            },
            onToggleFavorite = ::toggleFavourite,
            onGameMenu = null,
            onBack = onBack,
            focusLabel = "Game page",
            ground = Modifier.gamingThemeGround(),
            declareHints = { bindings -> SideEffect { hints(bindings) } },
            anchorFor = { anchor ->
                Modifier.onGloballyPositioned {
                    val bounds = it.boundsInWindow()
                    anchor.value = AnchorRect(
                        bounds.left.roundToInt(), bounds.top.roundToInt(),
                        bounds.right.roundToInt(), bounds.bottom.roundToInt(),
                    )
                }
            },
            // The frame says which menu is open; it is drawn over the whole page below.
            transientMenu = { anchor, title, rows: List<ActionSheetItem>, dismiss ->
                val open = OpenMenu(anchor, title, rows.filterIsInstance<ActionRow>(), dismiss)
                SideEffect { menu = open }
                DisposableEffect(title) { onDispose { menu = null } }
            },
            editField = { initial, hint, title, done -> GamingInPlaceTextField(initial, hint, done, title = title) },
        )
        menu?.let { open ->
            GamingAnchoredMenuLayout(open.anchor ?: AnchorRect(0, 0, 0, 0), open.dismiss) {
                GamingActionSheet(open.title, open.rows, open.dismiss)
            }
        }
    }
}

internal fun playTimeText(seconds: Long): String = when {
    seconds < 60 -> "None yet"
    seconds < 3600 -> "${seconds / 60} min"
    else -> "${seconds / 3600} h ${(seconds % 3600) / 60} min"
}
