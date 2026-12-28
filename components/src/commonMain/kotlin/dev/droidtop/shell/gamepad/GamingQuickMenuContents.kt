package dev.droidtop.shell.gamepad

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Dp
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad

data class GamingQuickMenuSections(
    val sections: List<QuickSection>,
    val preferred: QuickSection,
    val unread: Set<QuickSection> = emptySet(),
)

/** The Quick Menu shell. Hosts supply the visible sections, their content, and the panel window. */
@Composable
fun GamingQuickMenu(
    window: ShellWindow,
    onDismiss: () -> Unit,
    openMainMenu: () -> Unit,
    startSection: QuickSection?,
    startRequestId: Int = 0,
    dialog: @Composable (() -> Unit, @Composable () -> Unit) -> Unit,
    sectionState: @Composable () -> GamingQuickMenuSections,
    footer: (@Composable (close: () -> Unit) -> Unit)? = { close ->
        GamingHintBar(
            hints = listOf(GamepadAction.START to "Menu", GamepadAction.B to "Close"),
            press = { action ->
                when (action) {
                    GamepadAction.START -> openMainMenu()
                    GamepadAction.B -> close()
                    else -> Unit
                }
            },
        )
    },
    onPanelOpened: () -> Unit = {},
    onPanelClosed: () -> Unit = {},
    onStep: (Boolean) -> Unit = {},
    onShortcutHandled: () -> Unit = {},
    capturePanelFocus: Boolean = false,
    panelOwnsBack: (QuickSection) -> Boolean = { false },
    content: @Composable ColumnScope.(section: QuickSection, close: () -> Unit) -> Unit,
) {
    GamingQuickMenuFrame(window, onDismiss, dialog, footer, onPanelOpened, onPanelClosed) { width, close ->
        val state = sectionState()
        GamingQuickMenuContents(
            window = window,
            panelWidth = width,
            sections = state.sections,
            preferredSection = state.preferred,
            close = close,
            openMainMenu = openMainMenu,
            startSection = startSection,
            startRequestId = startRequestId,
            unread = state.unread,
            onStep = onStep,
            onShortcutHandled = onShortcutHandled,
            onBack = close.takeIf { capturePanelFocus },
            capturePanelFocus = capturePanelFocus,
            panelOwnsBack = panelOwnsBack,
        ) { section ->
            content(section, close)
        }
    }
}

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
    startRequestId: Int = 0,
    unread: Set<QuickSection> = emptySet(),
    onStep: (changed: Boolean) -> Unit = {},
    onShortcutHandled: () -> Unit = {},
    onBack: (() -> Unit)? = null,
    capturePanelFocus: Boolean = false,
    panelOwnsBack: (QuickSection) -> Boolean = { false },
    content: @Composable ColumnScope.(section: QuickSection) -> Unit,
) {
    val selection = remember {
        GamingQuickSectionState(startSection?.takeIf { it in sections } ?: preferredSection)
    }
    val section = selection.selected
    val states = rememberSaveableStateHolder()
    LaunchedEffect(sections, preferredSection, startSection, startRequestId) {
        selection.reconcile(sections, preferredSection, startSection, startRequestId)
    }

    val focusManager = LocalFocusManager.current
    var panelFocused by remember { mutableStateOf(false) }
    val input = Modifier.onPad(preview = true) { press ->
        if (capturePanelFocus && panelFocused && press.action == GamepadAction.DOWN) {
            if (focusManager.moveFocus(FocusDirection.Enter)) onShortcutHandled()
            return@onPad true
        }
        val handled = handleGamingQuickShortcut(
            action = press.action,
            onClose = close,
            onOpenMainMenu = openMainMenu,
            onStepSection = { direction -> onStep(selection.step(sections, direction)) },
            onBack = onBack.takeUnless { panelOwnsBack(section) && !panelFocused },
        )
        if (handled) onShortcutHandled()
        handled
    }
    val panelInput = if (capturePanelFocus) {
        val focus = remember { FocusRequester() }
        var hasPanelFocus by remember { mutableStateOf(false) }
        var hadPanelFocus by remember { mutableStateOf(false) }
        LaunchedEffect(section, panelOwnsBack(section)) {
            if (!panelOwnsBack(section)) requestFocusWhenAttached(focus, "Quick Menu")
        }
        LaunchedEffect(hasPanelFocus) {
            if (!hasPanelFocus && hadPanelFocus) {
                withFrameNanos { }
                if (!hasPanelFocus) requestFocusWhenAttached(focus, "Quick Menu after row removal")
            }
        }
        input
            .focusRequester(focus)
            .onFocusChanged {
                panelFocused = it.isFocused
                hasPanelFocus = it.hasFocus
                hadPanelFocus = hadPanelFocus || it.hasFocus
            }
            // A panel hosted in the current window must not send focus to the page behind it.
            .focusProperties { onExit = { cancelFocusChange() } }
            .focusable()
    } else input
    val labels = LocalGamingHintLabels.current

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
        CompositionLocalProvider(LocalShellWindow provides window.pane(width)) {
            content(section)
        }
    }
}
