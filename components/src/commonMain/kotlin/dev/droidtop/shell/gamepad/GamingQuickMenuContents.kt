package dev.droidtop.shell.gamepad

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.unit.Dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.defaultPadAction
import dev.droidtop.shell.gamepad.input.onPad

/** Owns the Quick Menu rail, section state, and shortcuts while the host panel is open. */
@Composable
fun GamingQuickMenuContents(
    window: ShellWindow,
    panelWidth: Dp,
    sections: List<QuickSection>,
    preferredSection: QuickSection,
    close: () -> Unit,
    openMainMenu: () -> Unit,
    startSection: QuickSection? = null,
    unread: Set<QuickSection> = emptySet(),
    mapAction: (KeyEvent) -> GamepadAction? = ::defaultPadAction,
    onStep: (changed: Boolean) -> Unit = {},
    onShortcutHandled: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    capturePanelFocus: Boolean = false,
    useHostHintLabels: Boolean = false,
    content: @Composable ColumnScope.(section: QuickSection, paneWidthDp: Int) -> Unit,
) {
    val selection = remember {
        GamingQuickSectionState(startSection?.takeIf { it in sections } ?: preferredSection)
    }
    val section = selection.selected
    val states = rememberSaveableStateHolder()
    LaunchedEffect(sections, section, preferredSection) { selection.reconcile(sections, preferredSection) }

    val input = Modifier.onPad(preview = true, mapAction = mapAction) { press ->
        val handled = handleGamingQuickShortcut(
            action = press.action,
            onClose = close,
            onOpenMainMenu = openMainMenu,
            onStepSection = { direction -> onStep(selection.step(sections, direction)) },
            onBack = onBack,
        )
        if (handled) onShortcutHandled()
        handled
    }
    val panelInput = if (capturePanelFocus) {
        val focus = remember { FocusRequester() }
        LaunchedEffect(section) { requestFocusWhenAttached(focus, "Quick Menu") }
        input.focusRequester(focus).focusable()
    } else input
    val labels: ((GamepadAction) -> String)? = if (useHostHintLabels) LocalGamingHintLabels.current ?: { action -> action.name } else null

    GamingQuickSections(
        window = window,
        panelWidth = panelWidth,
        sections = sections,
        selected = section,
        preview = selection.preview,
        states = states,
        onPreview = selection::preview,
        onSelect = selection::select,
        input = panelInput,
        unread = unread,
        previousLabel = labels?.invoke(GamepadAction.L) ?: "L1",
        nextLabel = labels?.invoke(GamepadAction.R) ?: "R1",
    ) { width ->
        content(section, width)
    }
}
