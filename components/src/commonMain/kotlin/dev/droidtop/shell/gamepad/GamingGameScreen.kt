package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.runtime.withFrameNanos
import dev.droidtop.lib.ui.contract.Answer
import dev.droidtop.library.settings.GamingQuitPrompt
import dev.droidtop.library.LibraryEntry
import dev.droidtop.shell.gamepad.ActionRow
import dev.droidtop.shell.gamepad.ActionSheetItem
import dev.droidtop.shell.gamepad.AnchorRect
import dev.droidtop.shell.gamepad.GamingActionSheet
import dev.droidtop.shell.gamepad.GamingAnchoredMenuLayout
import dev.droidtop.shell.gamepad.GamingInPlaceTextField
import dev.droidtop.shell.gamepad.QuickGlyph
import dev.droidtop.shell.gamepad.gamingFavouriteActionLabel
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.gamingThemeGround
import dev.droidtop.shell.gamepad.GamingMediaViewer
import dev.droidtop.shell.gamepad.host.GamingPageChoice
import dev.droidtop.shell.gamepad.host.GamingCollection
import dev.droidtop.shell.gamepad.host.GamingGameAction
import dev.droidtop.shell.gamepad.host.GamingGameCopy
import dev.droidtop.shell.gamepad.host.GamingGamePageInfo
import dev.droidtop.shell.gamepad.host.GamingMediaItem
import dev.droidtop.shell.gamepad.host.GamingSaveCopy
import dev.droidtop.shell.gamepad.host.GamingTraceEvent
import dev.droidtop.shell.gamepad.host.defaultGamingCopyKinds
import dev.droidtop.shell.gamepad.host.GamingPlayAction
import dev.droidtop.shell.gamepad.host.GamingPlayState
import dev.droidtop.shell.gamepad.host.GamingRunner
import dev.droidtop.shell.gamepad.host.LocalGamingHost
import dev.droidtop.shell.gamepad.input.HintBinding
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private class OpenMenu(val anchor: AnchorRect?, val title: String, val rows: List<ActionRow>, val dismiss: () -> Unit)

/**
 * A menu the page opens itself (a folder's, a question asked first): over the page, until a row or B closes it.
 * [dismissed] runs when B closes it.
 */
private class PageMenu(
    val title: String,
    val rows: List<ActionRow>,
    val summary: String? = null,
    val shown: GamingTraceEvent? = null,
    val dismissed: () -> Unit = {},
)

private val noCollections = MutableStateFlow(emptyList<GamingCollection>())

/**
 * One game's page (docs/SPEC.md 7i, "The game page"; API.md "Game page"), the same frame droidtop draws, filled
 * through the host: Play (or Quit while it runs), how it runs, favourite, options and the tabs. Where the host's
 * [dev.droidtop.shell.gamepad.host.GamingGameDetails.page] answers, the tabs hold its versions, folders, updates,
 * store links, saves, history, pictures and notes, and its rows act through the host's calls; otherwise they list
 * its facts. [hints] receives what the footer should name while the page is up. [onManage], when given, is the
 * Options row for what the host still shows on screens of its own.
 *
 * [launchGame], when given, is what Play does in place of [onPlay]: the page runs it, and a launch that fails says why over
 * the page until it is closed. [playNow] plays once, as the page opens; [optionsNow] opens Options once. Quit game, while
 * the game runs, asks first. What the page does is told to [dev.droidtop.shell.gamepad.host.GamingHost.trace].
 * While [active] is false (a shell menu is drawn over it) the page neither takes nor holds the cursor.
 */
@Composable
fun GamingGameScreen(
    entry: LibraryEntry,
    onPlay: () -> Unit,
    onBack: () -> Unit,
    hints: (List<HintBinding>) -> Unit,
    modifier: Modifier = Modifier,
    onManage: (() -> Unit)? = null,
    launchGame: (suspend () -> Answer)? = null,
    playNow: Boolean = false,
    optionsNow: Boolean = false,
    active: Boolean = true,
) {
    val host = LocalGamingHost.current
    val artLed = host.systems?.isRetro(entry) != true
    val trace = host.trace
    val details = host.details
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
    val info by produceState<GamingGamePageInfo?>(null, entry.id, revision) {
        value = details?.page(entry.id)
    }
    val facts by produceState(emptyList<GamingPageFact<Nothing>>(), entry.id, revision) {
        value = details?.facts(entry.id).orEmpty()
    }
    val saves by produceState<List<GamingSaveCopy>?>(null, entry.id, revision) {
        value = details?.saves(entry.id)
    }
    val media by produceState(emptyList<GamingMediaItem>(), entry.id, revision) {
        value = details?.media(entry.id).orEmpty()
    }
    val hostActions by produceState(emptyList<GamingGameAction>(), entry.id, revision) {
        value = details?.actions(entry.id).orEmpty()
    }
    val copyKinds by produceState(defaultGamingCopyKinds, details) {
        value = details?.copyKinds() ?: defaultGamingCopyKinds
    }
    val copyLanguages by produceState(emptyList<GamingPageChoice>(), details) {
        value = details?.copyLanguages().orEmpty()
    }
    val allCollections by (host.collections?.collections ?: noCollections).collectAsState()
    var menu by remember(entry.id) { mutableStateOf<OpenMenu?>(null) }
    var pageMenu by remember(entry.id) { mutableStateOf<PageMenu?>(null) }
    var viewingMedia by remember(entry.id) { mutableStateOf(false) }
    // How the last thing done from the page went, for a few seconds (the shell's own notice does the same).
    var notice by remember(entry.id) { mutableStateOf<String?>(null) }
    LaunchedEffect(notice) {
        if (notice != null) {
            delay(4_000)
            notice = null
        }
    }

    /** Runs one of the host's calls and says how it went; the page reads again after a change. */
    fun act(done: String = "Done.", after: () -> Unit = {}, call: suspend () -> Answer) {
        scope.launch {
            val answer = call()
            notice = gamingAnswerText(answer, done)
            if (answer is Answer.Ok || answer is Answer.Pending) {
                revision++
                after()
            }
        }
    }

    fun ask(
        question: String,
        action: String,
        detail: String? = null,
        danger: Boolean = true,
        shown: GamingTraceEvent? = null,
        onCancel: () -> Unit = {},
        onYes: () -> Unit,
    ) {
        pageMenu = PageMenu(
            question,
            listOf(
                ActionRow(action, danger = danger) {
                    pageMenu = null
                    onYes()
                },
                ActionRow("Cancel") {
                    pageMenu = null
                    onCancel()
                },
            ),
            summary = detail,
            shown = shown,
            dismissed = onCancel,
        )
    }

    /** Quit game asks first: unsaved progress may be lost. */
    fun askQuit() {
        ask(
            GamingQuitPrompt.question(entry.title),
            GamingQuitPrompt.ACTION,
            GamingQuitPrompt.WARNING,
            shown = GamingTraceEvent.QuitAsked(entry.id),
            onCancel = { trace?.invoke(GamingTraceEvent.QuitCancelled(entry.id)) },
        ) {
            act("Quit requested.") { host.launcher.quit(entry.id) }
        }
    }

    /** Play: [launchGame] here, a failure said over the page; otherwise [onPlay]. */
    fun play() {
        val run = launchGame ?: return onPlay()
        scope.launch {
            val failure = when (val answer = run()) {
                is Answer.Error -> answer.message
                is Answer.Unavailable -> answer.message
                else -> null
            }
            revision++
            if (failure != null) {
                pageMenu = PageMenu(
                    "Couldn't start ${entry.title}",
                    listOf(ActionRow("OK") { pageMenu = null }),
                    summary = failure,
                    shown = GamingTraceEvent.LaunchFailed(entry.id, failure),
                )
            }
        }
    }

    fun hostActionRow(action: GamingGameAction): ActionRow = ActionRow(action.title, action.detail, action.danger) {
        pageMenu = null
        fun go() {
            val opens = action.menu
            val run = action.run
            when {
                opens != null -> scope.launch {
                    val next = opens()
                    pageMenu = PageMenu(next.title, next.actions.map(::hostActionRow), next.summary)
                }
                run != null -> act { run() }
            }
        }
        val question = action.confirm
        if (question != null) ask(question, action.title, danger = action.danger) { go() } else go()
    }

    fun copyMenu(copy: GamingGameCopy) {
        val d = details ?: return
        val versions = info?.versions.orEmpty().map { it.version }.filter(String::isNotBlank)
        fun choices(title: String, options: List<GamingPageChoice>, current: String?, pick: (String) -> Unit) {
            pageMenu = PageMenu(title, options.map { choice ->
                ActionRow(choice.label, detail = "Selected".takeIf { choice.key == current.orEmpty() }) {
                    pageMenu = null
                    pick(choice.key)
                }
            })
        }
        pageMenu = PageMenu(copy.path, buildList {
            add(ActionRow("Open folder") { pageMenu = null; act { d.open(copy.path) } })
            add(ActionRow("Look for changes", detail = "A changed or added game in this folder") {
                pageMenu = null
                act("Looking at the folder again.") { d.rescan(copy.path) }
            })
            add(ActionRow("Type", detail = copyKinds.firstOrNull { it.key == copy.kind }?.label ?: copy.kind) {
                choices("Type", copyKinds, copy.kind) { kind -> act { d.setCopy(entry.id, copy.path, kind, null) } }
            })
            if (copyLanguages.isNotEmpty()) {
                add(ActionRow("Language", detail = copyLanguages.firstOrNull { it.key == copy.language }?.label ?: "Not set") {
                    choices("Language", copyLanguages, copy.language) { language ->
                        act { d.setCopy(entry.id, copy.path, null, language) }
                    }
                })
            }
            if (copy.kind != "game" && versions.isNotEmpty()) {
                add(ActionRow("Game version it is for", detail = copy.baseVersion ?: "Not linked") {
                    choices(
                        "Game version it is for",
                        versions.map { GamingPageChoice(it, it) } + GamingPageChoice("", "Not linked"),
                        copy.baseVersion,
                    ) { version -> act { d.linkCopy(entry.id, copy.path, version) } }
                })
            }
        })
    }

    fun collectionsMenu() {
        val collections = host.collections ?: return
        pageMenu = PageMenu("Collections", allCollections.map { collection ->
            val member = entry.id in collection.gameIds
            ActionRow(collection.name, switchOn = member) {
                act(if (member) "Taken out of ${collection.name}." else "Added to ${collection.name}.") {
                    collections.setMember(collection.id, entry.id, !member)
                }
                pageMenu = null
            }
        }, summary = "No collections yet.".takeIf { allCollections.isEmpty() })
    }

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
    var playedNow by remember(entry.id) { mutableStateOf(false) }
    LaunchedEffect(entry.id, playNow, state) {
        if (!playNow || playedNow || state == null) return@LaunchedEffect
        playedNow = true
        if (isRunning) return@LaunchedEffect
        if (state.ready) {
            play()
        } else {
            pageMenu = PageMenu(
                "Couldn't start ${entry.title}",
                listOf(ActionRow("OK") { pageMenu = null }),
                summary = state.reason ?: "This game is not ready to play.",
            )
        }
    }
    val page = info
    val statuses = listOfNotNull(
        state?.let {
            val readiness = gamingPageReadiness(ready = it.ready, runner = it.runner, reason = it.reason, running = isRunning)
            gamingPageStatus(readiness.label, readiness.tone, QuickGlyph.GAMEPAD,
                visibleLabel = if (isRunning) "Running" else if (it.ready) "Ready to play" else "Not ready to play")
        },
    ) + page?.statuses.orEmpty().map { gamingPageStatus(it, PageStatusTone.PLAIN, QuickGlyph.UPDATE) }
    fun toggleFavourite() {
        scope.launch {
            host.library.setFavorite(entry.id, !entry.favorite)
            host.library.rescan()
        }
    }
    val activity = buildList<GamingPageFact<Nothing>> {
        add(gamingActivityFact("Play time", playTimeText(entry.playtimeSeconds)))
        add(gamingActivityFact("Times played", entry.playCount.toString()))
        page?.history.orEmpty().forEach { add(gamingActivityFact(it.what, it.day, it.detail)) }
        val d = details
        val kept = saves
        if (d != null && kept != null) {
            add(GamingPageFact(
                "Back up saves now", tab = PageTab.ACTIVITY, plainRow = true, stableId = "back-up-saves",
                onActivate = { act("Saves backed up.") { d.backUpSaves(entry.id) } },
            ))
            if (kept.isEmpty()) add(gamingActivityFact("Kept saves", "None yet"))
            kept.forEach { save ->
                add(GamingPageFact(
                    save.label, value = "Put back", subtitle = save.detail, tab = PageTab.ACTIVITY, plainRow = true,
                    stableId = "save:${save.id}",
                    onActivate = {
                        ask("Put this copy of the saves back?", "Put back", "The saves there now are replaced by it.") {
                            act("Saves put back.") { d.restoreSave(entry.id, save) }
                        }
                    },
                ))
            }
        }
    }
    val rowsByTab = if (page == null || details == null) {
        (facts + activity).groupBy { it.tab }
    } else {
        gamingGamePageRows(
            entry = entry,
            page = page,
            details = details,
            copyKinds = copyKinds,
            copyLanguages = copyLanguages,
            media = media,
            collections = host.collections?.let { allCollections },
            act = ::act,
            ask = { question, action, detail, onYes -> ask(question, action, detail) { onYes() } },
            openCopy = ::copyMenu,
            openMedia = { viewingMedia = true },
            openCollections = ::collectionsMenu,
            rename = { name ->
                act("Renamed.", after = { scope.launch { host.library.rescan() } }) { host.library.rename(entry.id, name) }
            },
        ).plus(PageTab.ACTIVITY to activity).let { pairs -> pairs.groupBy({ it.first }, { it.second }).mapValues { it.value.flatten() } }
    }
    val artwork = host.artwork
    var primaryFocused by remember(entry.id) { mutableStateOf(false) }
    if (trace != null) {
        LaunchedEffect(entry.id, primaryFocused, primary.pressable, isRunning) {
            if (primaryFocused && primary.pressable) trace(GamingTraceEvent.PrimaryFocused(entry.id, isRunning))
        }
    }

    // A key pressed in a menu over the page and still held after the menu closed (B held on Cancel) must not act on the
    // page: its repeats arrive as new presses to the page, which never saw it go down. They are dropped until it is let go.
    val overlayUp by rememberUpdatedState(menu != null || pageMenu != null || viewingMedia)
    val heldFromOverlay = remember { mutableSetOf<Key>() }
    Box(
        modifier.fillMaxSize().onPreviewKeyEvent { event ->
            when (event.type) {
                KeyEventType.KeyDown -> when {
                    event.key in heldFromOverlay -> !overlayUp
                    else -> {
                        if (overlayUp) heldFromOverlay += event.key
                        false
                    }
                }
                KeyEventType.KeyUp -> {
                    heldFromOverlay -= event.key
                    false
                }
                else -> false
            }
        },
    ) {
        GamingGamePageFrame(
            pageId = entry.id,
            primaryAction = primary,
            artLed = artLed,
            primaryShortcutAvailable = false,
            favourite = entry.favorite,
            strip = listOfNotNull(state?.runner?.let { StripFact("Runs with", it) }),
            rowsByTab = rowsByTab,
            doneLabel = "played",
            optionsHint = "Game options",
            hero = {
                val heroArt = page?.heroArt.orEmpty()
                GamingPageHero(
                    title = entry.title,
                    heroCandidates = if (artwork == null) emptyList() else heroArt.ifEmpty { listOfNotNull(entry.heroUri) },
                    cover = (page?.coverArt ?: entry.artworkUri).takeIf { artwork != null },
                    logo = (page?.logoArt ?: entry.logoUri).takeIf { artwork != null },
                    statuses = statuses,
                    artLed = artLed,
                ) { source, _, scale, _, art, _, failed -> artwork?.Art(source, scale, art, failed) }
            },
            editMetadataRows = null,
            optionsRows = { close ->
                buildList {
                    if (isRunning) {
                        add(ActionRow("Quit game", GamingQuitPrompt.DESCRIPTION, danger = true) {
                            close()
                            askQuit()
                        })
                    } else if (primary.pressable) {
                        add(ActionRow(verb) {
                            close()
                            trace?.invoke(GamingTraceEvent.OptionsPrimary(entry.id))
                            play()
                        })
                    }
                    add(ActionRow(gamingFavouriteActionLabel(entry.favorite)) {
                        close()
                        toggleFavourite()
                    })
                    page?.storePage?.let { store ->
                        add(ActionRow("Open store page") {
                            close()
                            act { details?.open(store) ?: Answer.Unavailable("This can't be opened here.") }
                        })
                    }
                    hostActions.forEach { action ->
                        val row = hostActionRow(action)
                        add(ActionRow(row.title, row.detail, row.danger) {
                            close()
                            row.onSelect?.invoke()
                        })
                    }
                    onManage?.let { manage ->
                        add(ActionRow("Versions, saves and files") {
                            close()
                            manage()
                        })
                    }
                    if (page != null) {
                        add(ActionRow("Remove from library", detail = "Its files stay", danger = true) {
                            close()
                            ask("Remove ${entry.title} from the library?", "Remove", "Its files stay where they are.") {
                                act("Removed from the library.", after = {
                                    scope.launch { host.library.rescan() }
                                    onBack()
                                }) { host.library.forget(entry.id) }
                            }
                        })
                    }
                }
            },
            runWithRows = if (runners.size < 2) {
                null
            } else {
                { close ->
                    runners.map { runner ->
                        ActionRow(runner.label, detail = "Selected".takeIf { runner.selected }) {
                            close()
                            act("Runs with ${runner.label} from now on.") { host.launcher.chooseRunner(entry.id, runner.id) }
                        }
                    }
                }
            },
            onPrimary = {
                if (isRunning) askQuit() else play()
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
                if (title == OPTIONS && trace != null) {
                    LaunchedEffect(entry.id) {
                        // Once the menu is drawn and has taken the cursor.
                        withFrameNanos {}
                        withFrameNanos {}
                        trace(GamingTraceEvent.OptionsOpened(entry.id))
                    }
                }
            },
            editField = { initial, hint, title, done -> GamingInPlaceTextField(initial, hint, done, title = title) },
            overlayOpen = pageMenu != null || viewingMedia || !active,
            onTabShown = { tab -> trace?.invoke(GamingTraceEvent.PageTab(entry.id, tab.name)) },
            onPrimaryFocus = { focused -> primaryFocused = focused },
            openOptions = optionsNow,
        )
        menu?.let { open ->
            GamingAnchoredMenuLayout(open.anchor ?: AnchorRect(0, 0, 0, 0), open.dismiss) {
                GamingActionSheet(open.title, open.rows, open.dismiss)
            }
        }
        pageMenu?.let { open ->
            val dismiss = {
                pageMenu = null
                open.dismissed()
            }
            GamingAnchoredMenuLayout(AnchorRect(0, 0, 0, 0), dismiss) {
                GamingActionSheet(open.title, open.rows, dismiss, subtitle = open.summary)
            }
            val shown = open.shown
            if (shown != null && trace != null) {
                LaunchedEffect(open) {
                    withFrameNanos {}
                    withFrameNanos {}
                    trace(shown)
                }
            }
        }
        if (viewingMedia) {
            GamingMediaViewer(
                title = entry.title,
                images = media,
                imageKey = { it.source },
                imageLabel = { it.label },
                onClose = { viewingMedia = false },
            ) { item, _, art -> artwork?.Art(item.source, ContentScale.Fit, art) {} }
        }
        notice?.let { line ->
            Text(
                line,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.BottomCenter).padding(LocalShellWindow.current.edgePadding),
            )
        }
    }
}

/** What an answer says on the page: [done] for ok, the host's own words for anything else. */
internal fun gamingAnswerText(answer: Answer, done: String): String = when (answer) {
    is Answer.Ok -> done
    is Answer.Pending -> "Working on it…"
    is Answer.Unavailable -> answer.message
    is Answer.Error -> answer.message
}

/**
 * The tabs of a page the host answers in full (API.md "Game page"), except Activity, which the screen adds: Overview,
 * Details (title and notes typed in their rows), Versions (which one Play starts, reported updates, each folder),
 * Extras (pictures, collections) and Show thread (store links, linking one). Pure apart from the calls its rows make.
 */
internal fun gamingGamePageRows(
    entry: LibraryEntry,
    page: GamingGamePageInfo,
    details: dev.droidtop.shell.gamepad.host.GamingGameDetails,
    copyKinds: List<GamingPageChoice>,
    copyLanguages: List<GamingPageChoice>,
    media: List<GamingMediaItem>,
    collections: List<GamingCollection>?,
    act: (String, () -> Unit, suspend () -> Answer) -> Unit,
    ask: (String, String, String?, () -> Unit) -> Unit,
    openCopy: (GamingGameCopy) -> Unit,
    openMedia: () -> Unit,
    openCollections: () -> Unit,
    rename: (String?) -> Unit,
): List<Pair<PageTab, List<GamingPageFact<Nothing>>>> {
    val id = entry.id
    val overview = buildList<GamingPageFact<Nothing>> {
        if (page.launchNotes.isNotEmpty()) {
            add(GamingPageFact(
                "How Play starts it", subtitle = page.launchNotes.joinToString("\n"), tab = PageTab.OVERVIEW,
                plainRow = true, stableId = "launch-notes",
            ))
        }
        addAll(gamingOverviewFacts(page.description, entry.pcInfo?.installed, page.platforms))
    }
    val detailRows = buildList<GamingPageFact<Nothing>> {
        add(GamingPageFact(
            "Title", value = entry.title, tab = PageTab.DETAILS, stableId = "title",
            typed = GamingPageFact.Typed(entry.title, "The game's name") { text ->
                val name = text.trim()
                if (name != entry.title) rename(name.ifEmpty { null })
            },
        ))
        page.metadata.forEach { (label, value) -> if (value.isNotBlank()) add(gamingDetailMetadataFact(label, value)) }
        page.notes?.let { notes ->
            add(GamingPageFact(
                "Notes", subtitle = notes.ifBlank { "None yet" }, tab = PageTab.DETAILS, stableId = "notes",
                typed = GamingPageFact.Typed(notes, "Your notes on this game") { text ->
                    if (text != notes) act("Notes saved.", {}) { details.setNotes(id, text) }
                },
            ))
        }
    }
    val versions = buildList<GamingPageFact<Nothing>> {
        val known = page.versions
        if (known.isNotEmpty()) {
            addAll(gamingVersionPreferenceFacts(
                versions = known.map { it.version },
                preferred = known.firstOrNull { it.preferred }?.version.orEmpty(),
                local = known.filter { it.onThisMachine }.map { it.version }.toSet(),
                launchable = known.filter { it.playable }.map { it.version }.toSet(),
                choose = { version ->
                    act(if (version.isBlank()) "Play chooses the version." else "Play starts $version.", {}) {
                        details.preferVersion(id, version.ifBlank { null })
                    }
                },
            ))
        }
        page.updates.forEach { update ->
            add(gamingVersionUpdateFact(
                update.version, update.source, update.copy,
                actionLabel = update.link?.let { update.linkLabel ?: "Open" },
                onOpen = update.link?.let { link -> { act("Opened.", {}) { details.open(link) } } },
            ))
        }
        page.copies.forEach { copy ->
            val kind = copyKinds.firstOrNull { it.key == copy.kind }?.label ?: copy.kind
            val language = copy.language?.takeIf(String::isNotBlank)?.let { key ->
                copyLanguages.firstOrNull { it.key == key }?.label ?: key
            }
            add(GamingPageFact(
                title = listOfNotNull(kind, copy.version?.takeIf(String::isNotBlank)).joinToString(" "),
                value = copy.path,
                subtitle = listOfNotNull(language, copy.baseVersion?.let { "For version $it" }).joinToString(" · ").ifBlank { null },
                tip = copy.path,
                tab = PageTab.VERSIONS,
                path = true,
                onActivate = { openCopy(copy) },
                onOptions = { openCopy(copy) },
                stableId = "copy:${copy.path}",
            ))
        }
    }
    val extras = buildList<GamingPageFact<Nothing>> {
        if (media.isNotEmpty()) add(gamingExtraFact("Screenshots", media.size.toString(), onActivate = openMedia))
        if (collections != null) {
            val member = collections.filter { id in it.gameIds }.map { it.name }
            add(gamingExtraFact("Collections", member.joinToString(", ").ifBlank { "None" }, onActivate = openCollections))
        }
    }
    val thread = buildList<GamingPageFact<Nothing>> {
        page.storePage?.let { store ->
            add(gamingSourceLinkFact("Store page", "Open", tip = store, onActivate = { act("Opened.", {}) { details.open(store) } }))
        }
        page.storeLinks.forEach { link ->
            add(gamingSourceLinkFact(
                link.storeName,
                value = link.id.ifBlank { null },
                subtitle = listOfNotNull(
                    link.copy?.let { "For $it" },
                    when (link.updateChecks) {
                        true -> "Updates are looked for here"
                        false -> "No update checks for this store"
                        null -> null
                    },
                ).joinToString("\n").ifBlank { null },
                onActivate = if (!link.removable) null else {
                    {
                        ask("Remove the ${link.storeName} link?", "Remove link", link.copy?.let { "From $it" }) {
                            act("Link removed.", {}) { details.unlinkStore(id, link.copy, link.store) }
                        }
                    }
                },
            ))
        }
        if (page.canLinkStores) {
            add(GamingPageFact(
                "Link a store page", subtitle = "Its address, or the store's code for the game", tab = PageTab.THREAD,
                plainRow = true, stableId = "link-store",
                typed = GamingPageFact.Typed("", "Store page address or code") { text ->
                    if (text.isNotBlank()) act("Store page linked.", {}) { details.linkStore(id, null, text.trim()) }
                },
            ))
        }
    }
    return listOf(
        PageTab.OVERVIEW to overview,
        PageTab.VERSIONS to versions,
        PageTab.EXTRAS to extras,
        PageTab.DETAILS to detailRows,
        PageTab.THREAD to thread,
    )
}

internal fun playTimeText(seconds: Long): String = when {
    seconds < 60 -> "None yet"
    seconds < 3600 -> "${seconds / 60} min"
    else -> "${seconds / 3600} h ${(seconds % 3600) / 60} min"
}
