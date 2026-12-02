package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.saveable.SaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.input.GamepadAction

const val QuickRailWidthDp = 64

fun quickPanelWidth(screen: Dp): Dp = sidePanelWidth(screen, 0.34f, 300.dp, 440.dp)

fun quickPaneWidth(sheet: Dp, portrait: Boolean): Int =
    sheet.value.toInt() - if (portrait) 0 else QuickRailWidthDp

/** The title and saved content of the selected section, with a fresh focus subtree on each switch. */
@Composable
fun GamingQuickPane(
    widthDp: Int,
    title: String,
    sectionKey: String,
    states: SaveableStateHolder,
    modifier: Modifier = Modifier,
    previousLabel: String = "L1",
    nextLabel: String = "R1",
    content: @Composable ColumnScope.() -> Unit,
) {
    NarrowPane(widthDp) {
        Column(modifier.padding(vertical = 16.dp)) {
            GamingQuickHeading(title, previous = previousLabel, next = nextLabel)
            key(sectionKey) {
                states.SaveableStateProvider(sectionKey) { content() }
            }
        }
    }
}

/** Steps the Quick Menu rail, wrapping at the ends and recovering when a section disappears. */
fun <Section> stepQuickSection(visible: List<Section>, current: Section, step: Int): Section {
    if (visible.isEmpty()) return current
    val index = visible.indexOf(current)
    if (index < 0) return visible.first()
    return visible[(index + step + visible.size) % visible.size]
}

/** The global shortcuts of the Quick Menu. The host owns back dismissal when available. */
fun handleGamingQuickShortcut(
    action: GamepadAction,
    onClose: () -> Unit,
    onOpenMainMenu: () -> Unit,
    onStepSection: (Int) -> Unit,
    onBack: (() -> Unit)? = null,
): Boolean {
    when (action) {
        GamepadAction.R2 -> onClose()
        GamepadAction.START -> onOpenMainMenu()
        GamepadAction.L -> onStepSection(-1)
        GamepadAction.R -> onStepSection(1)
        GamepadAction.B, GamepadAction.BACK -> (onBack ?: return false)()
        else -> return false
    }
    return true
}

@Composable
fun GamingQuickRail(
    tabs: List<RailTab>,
    selected: Any,
    vertical: Boolean,
    target: Dp,
    onPreview: (RailTab?) -> Unit,
    onSelect: (RailTab) -> Unit,
) {
    TabRail(
        tabs = tabs,
        selected = selected,
        vertical = vertical,
        labelled = false,
        colors = RailColors(
            selected = MenuTokens.SurfaceSelected,
            ink = MenuTokens.OnSurface,
            muted = MenuTokens.OnSurfaceMuted,
            accent = MenuTokens.Accent,
            onAccent = MenuTokens.OnSurface,
        ),
        onSelect = onSelect,
        modifier = if (vertical) Modifier.width(QuickRailWidthDp.dp) else Modifier,
        target = target,
        onPreview = onPreview,
    )
}

@Composable
fun GamingQuickHeading(title: String, previous: String = "L1", next: String = "R1") {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
        ShoulderGlyph(previous, modifier = Modifier.padding(end = 8.dp))
        Text(
            title,
            style = TypeRole.screenTitle,
            color = MenuTokens.OnSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        ShoulderGlyph(next, modifier = Modifier.padding(start = 8.dp))
    }
}


/** Lays out the same rail beside the pane in landscape and above it in portrait. */
@Composable
fun GamingQuickLayout(
    portrait: Boolean,
    modifier: Modifier,
    rail: @Composable () -> Unit,
    pane: @Composable (Modifier) -> Unit,
) {
    if (portrait) {
        Column(Modifier.fillMaxWidth().then(modifier)) {
            rail()
            pane(Modifier.weight(1f, fill = false).fillMaxWidth())
        }
    } else {
        Row(Modifier.fillMaxSize().then(modifier)) {
            rail()
            pane(Modifier.weight(1f).fillMaxHeight())
        }
    }
}


/** Renders the same ordered section rail in both hosts. */
@Composable
fun GamingQuickSectionRail(
    sections: List<QuickSection>,
    selected: QuickSection,
    window: ShellWindow,
    onPreview: (QuickSection?) -> Unit,
    onSelect: (QuickSection) -> Unit,
    unread: Set<QuickSection> = emptySet(),
) {
    GamingQuickRail(
        tabs = sections.map { RailTab(it, it.label, it.glyph, dot = it in unread) },
        selected = selected,
        vertical = !window.portrait,
        target = window.pressTarget,
        onPreview = { onPreview(it?.key as? QuickSection) },
        onSelect = { onSelect(it.key as QuickSection) },
    )
}


/** Pairs the section rail with the selected pane and its saved content. */
@Composable
fun GamingQuickSections(
    window: ShellWindow,
    panelWidth: Dp,
    sections: List<QuickSection>,
    selected: QuickSection,
    preview: QuickSection?,
    states: SaveableStateHolder,
    onPreview: (QuickSection?) -> Unit,
    onSelect: (QuickSection) -> Unit,
    input: Modifier = Modifier,
    unread: Set<QuickSection> = emptySet(),
    previousLabel: String = "L1",
    nextLabel: String = "R1",
    content: @Composable ColumnScope.(paneWidthDp: Int) -> Unit,
) {
    val width = quickPaneWidth(panelWidth, window.portrait)
    GamingQuickLayout(
        window.portrait,
        input,
        rail = { GamingQuickSectionRail(sections, selected, window, onPreview, onSelect, unread) },
        pane = { modifier ->
            GamingQuickPane(width, (preview ?: selected).label, selected.name, states, modifier, previousLabel, nextLabel) {
                content(width)
            }
        },
    )
}
