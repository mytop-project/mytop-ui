package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.CatalogDetailStrip
import dev.droidtop.shell.gamepad.GamingDetailFactRow
import dev.droidtop.shell.gamepad.GamingLoadingStatus
import dev.droidtop.shell.gamepad.LocalFocusedDetailText
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.ShellChip
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.PadModality
import dev.droidtop.shell.gamepad.input.activeHintPairs
import dev.droidtop.shell.gamepad.input.onPad

/** Common game details for hosts whose controls participate in Compose focus traversal. */
@Composable
fun GamingFocusedGamePage(
    pageState: LazyListState,
    pageTabs: GamingPageTabsState,
    focus: GamingPageFocus,
    primary: GamingPrimaryAction,
    favourite: Boolean,
    hasRunWith: Boolean,
    strip: List<StripFact>,
    actions: GamingPageActions?,
    shortcutsEnabled: Boolean,
    backLabel: String,
    onBack: () -> Unit,
    onSelectTab: (Int) -> Unit,
    onOptionsShortcut: () -> Unit,
    publishHints: (List<Pair<GamepadAction, String>>, (GamepadAction) -> Unit) -> Unit,
    hero: @Composable () -> Unit,
    launchStatus: @Composable () -> Unit,
    actionStatus: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    unavailable: @Composable () -> Unit,
    tabContent: LazyListScope.(PageTab) -> Unit,
) {
    fun shortcut(action: GamepadAction): Boolean = actions?.shortcut(
        action,
        onStepTab = { onSelectTab(pageTabs.index + it) },
        onOptionsShortcut = onOptionsShortcut,
    ) == true
    val buttons = pageButtons(hasEditMetadata = false, hasRunWith = hasRunWith)
    val focusedAction = focus.focusedAction?.takeIf { it in buttons }
    val hints = if (actions != null && shortcutsEnabled) {
        activeHintPairs(gamePageHints(
            primaryVerb = primary.verb,
            primaryAvailable = { primary.pressable && focusedAction != PageButton.PRIMARY },
            confirmLabel = focusedAction?.let { pageActionLabel(it, primary.verb) } ?: "Select",
            confirmAvailable = {
                when (focusedAction) {
                    null -> false
                    PageButton.PRIMARY -> primary.pressable
                    else -> actions.secondaryAvailable
                }
            },
            secondaryAvailable = { actions.secondaryAvailable },
        ))
    } else listOf(GamepadAction.B to "Back")
    val currentHintAction by rememberUpdatedState<(GamepadAction) -> Unit> { action ->
        if (hints.any { it.first == action }) {
            when (action) {
                GamepadAction.A -> focusedAction?.let { actions?.press(it) }
                GamepadAction.B -> onBack()
                else -> shortcut(action)
            }
        }
    }
    val pressHint = remember { { action: GamepadAction -> currentHintAction(action) } }
    SideEffect { publishHints(hints, pressHint) }
    val focusedDetail = remember(pageTabs.selected) { mutableStateOf<Pair<Any, String>?>(null) }
    Column(
        modifier.fillMaxSize().onPad(preview = true) { press ->
            val handled = shortcutsEnabled && shortcut(press.action)
            if (handled) PadModality.padDriving()
            handled
        },
    ) {
        CompositionLocalProvider(LocalFocusedDetailText provides focusedDetail) {
            GamingGamePageLayout(
                pageState = pageState,
                pageTabs = pageTabs,
                modifier = Modifier.weight(1f),
                arrangement = Arrangement.spacedBy(12.dp),
                ready = actions != null,
                shoulderGlyphs = true,
                onSelectTab = onSelectTab,
                useComposeFocus = true,
                leadingControl = {
                    ShellChip(backLabel, modifier = focus.backModifier, onClick = onBack)
                },
                hero = hero,
                actions = {
                    GamingPageActionBand(
                        primaryAction = primary,
                        favourite = favourite,
                        buttons = buttons,
                        selectedButton = focusedAction,
                        useComposeFocus = true,
                        strip = strip,
                        portrait = LocalShellWindow.current.portrait,
                        secondaryEnabled = actions?.secondaryAvailable == true,
                        primaryModifier = focus.primaryModifier,
                        runWithModifier = focus.runWithModifier,
                        optionsModifier = focus.optionsModifier,
                        favouriteModifier = focus.favouriteModifier,
                        onPlayPlaced = focus::placePrimary,
                        onPress = { actions?.press(it) },
                    )
                    launchStatus()
                },
                actionStatus = actionStatus,
                unavailable = unavailable,
                tabContent = tabContent,
            )
        }
        focusedDetail.value?.second?.takeIf(String::isNotBlank)?.let { CatalogDetailStrip(it) }
    }
}

/** Standard fact-only tab body for a page with native focus traversal. */
fun LazyListScope.gamingFocusedDetailFacts(
    tab: PageTab,
    facts: List<GamingPageFact<*>>,
    showFullDescription: Boolean = false,
    rowModifier: (Int) -> Modifier = { Modifier },
) {
    if (facts.isEmpty()) {
        item(key = "empty:${tab.name}") { GamingEmptyPageTab(tab) }
    } else {
        val keys = gamingFactRowKeys(tab.name, facts)
        itemsIndexed(facts, key = { index, _ -> keys[index] }) { index, fact ->
            GamingDetailFactRow(
                fact,
                onSelect = fact.onActivate,
                showFullDescription = showFullDescription,
                modifier = rowModifier(index),
                useComposeFocus = true,
            )
        }
    }
}

/** The detail shell stays open while an adapter loads or recovers the selected game. */
@Composable
fun GamingGamePageUnavailable(
    title: String?,
    loading: Boolean,
    removed: Boolean,
    onRetry: () -> Unit,
    errorMessage: @Composable () -> Unit,
) {
    title?.let { Text(it, style = MaterialTheme.typography.headlineMedium) }
    when {
        loading -> GamingLoadingStatus("Loading game details…")
        removed -> Text("This game is no longer in your library.")
        else -> {
            errorMessage()
            ShellChip("Try again", onClick = onRetry)
        }
    }
}
