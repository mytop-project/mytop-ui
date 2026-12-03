package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.droidtop.shell.gamepad.LocalGamingHintLabels
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.HintBinding

@Composable
fun GamingPageList(
    state: LazyListState,
    modifier: Modifier = Modifier,
    arrangement: Arrangement.Vertical = Arrangement.Top,
    content: LazyListScope.() -> Unit,
) {
    LazyColumn(
        modifier = modifier.fillMaxWidth(),
        state = state,
        contentPadding = PaddingValues(bottom = Space.Lg),
        verticalArrangement = arrangement,
        content = content,
    )
}

private const val GAMING_PAGE_ACTIONS_KEY = "band"

/** Item positions shared by the page list and its focus and scroll handlers. */
class GamingPagePositions(
    hasLeadingControl: Boolean = false,
    hasActionStatus: Boolean = false,
) {
    val hero = if (hasLeadingControl) 1 else 0
    val actions = hero + 1
    val tabs = actions + if (hasActionStatus) 2 else 1
    val firstRow = tabs + 1
}

internal val DefaultGamingPagePositions = GamingPagePositions()

/** Keep the artwork and controls in independently scrollable items above the sticky tabs. */
fun LazyListScope.gamingPageHeader(
    hero: @Composable () -> Unit,
    actionsModifier: Modifier = Modifier,
    actions: @Composable () -> Unit,
) {
    item(key = "hero") { hero() }
    item(key = GAMING_PAGE_ACTIONS_KEY) { Column(actionsModifier) { actions() } }
}

/** The shared order of the artwork, controls, optional host status and sticky tabs. */
private fun LazyListScope.gamingPageChrome(
    pageState: LazyListState,
    tabState: LazyListState,
    tabs: List<PageTab>,
    tab: Int,
    cursorOnTabs: Boolean,
    shoulderGlyphs: Boolean,
    onSelectTab: (Int) -> Unit,
    hero: @Composable () -> Unit,
    actions: @Composable () -> Unit,
    controlsModifier: Modifier = Modifier,
    previousLabel: String = "L1",
    nextLabel: String = "R1",
    useComposeFocus: Boolean = false,
    actionStatus: (@Composable () -> Unit)? = null,
) {
    gamingPageHeader(hero, controlsModifier, actions)
    if (actionStatus != null) item(key = "game-action-status") {
        Column(controlsModifier) { actionStatus() }
    }
    gamingPageTabs(
        pageState, tabState, tabs, tab, cursorOnTabs, shoulderGlyphs, onSelectTab,
        controlsModifier, previousLabel, nextLabel, useComposeFocus,
    )
}

/** The same scroll surface and sticky detail chrome for either controller cursor or Compose focus. */
@Composable
fun GamingGamePageLayout(
    pageState: LazyListState,
    pageTabs: GamingPageTabsState,
    modifier: Modifier = Modifier,
    arrangement: Arrangement.Vertical = Arrangement.Top,
    cursorOnTabs: Boolean = false,
    shoulderGlyphs: Boolean,
    onSelectTab: (Int) -> Unit,
    hero: @Composable () -> Unit,
    actions: @Composable () -> Unit,
    controlsModifier: Modifier = Modifier.padding(horizontal = LocalShellWindow.current.edgePadding),
    previousLabel: String = LocalGamingHintLabels.current?.invoke(GamepadAction.L) ?: "L1",
    nextLabel: String = LocalGamingHintLabels.current?.invoke(GamepadAction.R) ?: "R1",
    useComposeFocus: Boolean = false,
    ready: Boolean = true,
    leadingControl: (@Composable () -> Unit)? = null,
    actionStatus: (@Composable () -> Unit)? = null,
    unavailable: (@Composable () -> Unit)? = null,
    tabContent: LazyListScope.(PageTab) -> Unit,
) {
    GamingPageList(pageState, modifier, arrangement) {
        if (leadingControl != null) item(key = "game-leading-control") {
            Column(controlsModifier) { leadingControl() }
        }
        if (ready) {
            gamingPageChrome(
                pageState = pageState,
                tabState = pageTabs.scrollState,
                tabs = PageTab.entries,
                tab = pageTabs.index,
                cursorOnTabs = cursorOnTabs,
                shoulderGlyphs = shoulderGlyphs,
                onSelectTab = onSelectTab,
                hero = hero,
                actions = actions,
                controlsModifier = controlsModifier,
                previousLabel = previousLabel,
                nextLabel = nextLabel,
                useComposeFocus = useComposeFocus,
                actionStatus = actionStatus,
            )
            tabContent(pageTabs.selected)
        } else if (unavailable != null) {
            item(key = "game-unavailable") {
                Column(controlsModifier) { unavailable() }
            }
        }
    }
}

internal fun <Mark> LazyListScope.gamingDetailFacts(
    tab: PageTab,
    facts: List<GamingPageFact<Mark>>,
    done: String = "played",
    keys: List<String> = gamingFactRowKeys("fact:$tab", facts),
    row: @Composable (Int, GamingPageFact<Mark>) -> Unit,
) {
    if (facts.isEmpty()) {
        item(key = "empty:${tab.name}") { GamingEmptyPageTab(tab, done) }
    } else {
        itemsIndexed(facts, key = { index, _ -> keys[index] }) { index, fact -> row(index, fact) }
    }
}

/** Platform callbacks for the actions shown on a game detail page. */
class GamingPageActions(
    private val onPrimary: () -> Unit,
    private val onFavourite: () -> Unit,
    private val onOptions: () -> Unit,
    private val onRunWith: () -> Unit,
    private val onEditMetadata: () -> Unit = {},
    private val primaryAvailable: Boolean = true,
    private val primaryShortcutAvailable: Boolean = primaryAvailable,
    val secondaryAvailable: Boolean = true,
) {
    fun press(button: PageButton) {
        if (button != PageButton.PRIMARY && !secondaryAvailable) return
        when (button) {
            PageButton.PRIMARY -> if (primaryAvailable) onPrimary()
            PageButton.RUN_WITH -> onRunWith()
            PageButton.EDIT_METADATA -> onEditMetadata()
            PageButton.OPTIONS -> onOptions()
            PageButton.FAVOURITE -> onFavourite()
        }
    }

    /** Details-page shortcuts work regardless of which page control has focus. */
    fun shortcut(
        action: GamepadAction,
        onStepTab: (Int) -> Unit,
        onOptionsShortcut: () -> Unit = onOptions,
        onSelectedRowOptions: (() -> Unit)? = null,
    ): Boolean {
        when (action) {
            GamepadAction.L -> onStepTab(-1)
            GamepadAction.R -> onStepTab(1)
            GamepadAction.X -> if (primaryShortcutAvailable) onPrimary()
            GamepadAction.Y -> press(PageButton.FAVOURITE)
            GamepadAction.L2 -> if (secondaryAvailable) onOptionsShortcut()
            GamepadAction.SELECT -> if (secondaryAvailable) (onSelectedRowOptions ?: onOptionsShortcut)()
            else -> return false
        }
        return true
    }
}

/** Footer labels for the actions handled by a game detail page. */
fun gamePageHints(
    primaryVerb: String,
    primaryAvailable: () -> Boolean,
    confirmLabel: String = "Select",
    confirmAvailable: () -> Boolean = { true },
    optionsLabel: String = "Game options",
    rowOptionsAvailable: () -> Boolean = { false },
    secondaryAvailable: () -> Boolean = { true },
): List<HintBinding> = listOf(
    HintBinding(GamepadAction.A, confirmLabel, confirmAvailable),
    HintBinding(GamepadAction.X, primaryVerb, primaryAvailable),
    HintBinding(GamepadAction.Y, "Favourite", secondaryAvailable),
    HintBinding(GamepadAction.L2, optionsLabel, secondaryAvailable),
    HintBinding(GamepadAction.SELECT, "Copy options") { secondaryAvailable() && rowOptionsAvailable() },
    HintBinding(GamepadAction.B, "Back"),
)
