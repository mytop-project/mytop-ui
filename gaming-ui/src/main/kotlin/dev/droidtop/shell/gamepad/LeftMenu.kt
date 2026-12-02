package dev.droidtop.shell.gamepad

import dev.droidtop.shell.gamepad.theme.UiSound
import dev.droidtop.shell.gamepad.theme.EsDeNavigationSounds
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.droidtop.pluginhost.PluginJobsCenter
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.HintBinding
import dev.droidtop.shell.gamepad.input.HintRow
import dev.droidtop.shell.gamepad.input.onPad

/**
 * One place the left menu can take the user: a section, Home included, which is a section of its own since
 * 2026-10-23 (mytop-project/tracker#611; it was PC Games in another view).
 */
internal data class LeftMenuEntry(val section: GamingSection, val label: String) {
    val key: String get() = section.name

    /** Whether this row is where the user is: Updates also while its Get new games page is up. */
    fun isAt(current: GamingSection): Boolean = section == current.menuSection
}

/** The left menu's rows for the sections this UI mode allows (Kiosk and Kid hide Settings), Home first. */
internal fun leftMenuEntries(sections: List<GamingSection>): List<LeftMenuEntry> =
    sections.map { LeftMenuEntry(it, it.displayName()) }

/**
 * The row the cursor starts on: where the user is now (focus memory). A
 * destination the mode hides falls to the top rather than to nothing.
 * [rowsAbove] is how many rows sit above the destinations (the Resume row).
 */
internal fun leftMenuStartIndex(entries: List<LeftMenuEntry>, current: GamingSection, rowsAbove: Int = 0): Int =
    rowsAbove + entries.indexOfFirst { it.isAt(current) }.coerceAtLeast(0)

/**
 * What a row of the left menu is, by its place in the list: the running game's Resume, then the destinations. Search
 * is not a row (mytop-project/tracker#621 M4): it is not a destination, and Y and the Quick Menu's Search tile open it.
 */
internal sealed interface LeftMenuRow {
    object Resume : LeftMenuRow
    class Destination(val index: Int) : LeftMenuRow
}

/** How many rows sit above the destinations: Resume while a game runs. */
internal fun leftMenuRowsAbove(running: Boolean): Int = if (running) 1 else 0

/** The row at [index] of the whole list (Resume, then the destinations). */
internal fun leftMenuRowAt(index: Int, running: Boolean): LeftMenuRow =
    if (running && index == 0) LeftMenuRow.Resume else LeftMenuRow.Destination(index - leftMenuRowsAbove(running))

/** What a destination row shows beside its name: a dot when something needs the person, a ring while jobs run. */
internal sealed interface Attention {
    data object Dot : Attention

    /** How far the running jobs have got together, 0 to 1; negative while none of them knows. */
    data class Ring(val fraction: Float) : Attention
}

/**
 * What each destination has waiting (DroidDeck's rail badge, ui/FrontEndRail.kt at 9310d19; mytop-project/tracker#643: "a
 * filling ring while active, a dot when something needs the person"): Downloads a dot while a job has failed or waits
 * for the person's pick ([needYou]), else a ring filling as its running jobs ([running], each one's fraction or
 * negative when it does not know) get on together. Social's unread dot is on the Quick Menu's rail, where Social is.
 * Read while the menu is open, never polled. Pure.
 */
internal fun leftMenuAttention(running: List<Float>, needYou: Int): Map<GamingSection, Attention> = buildMap {
    when {
        needYou > 0 -> put(GamingSection.DOWNLOADS, Attention.Dot)
        running.isNotEmpty() -> {
            val known = running.filter { it >= 0f }
            put(GamingSection.DOWNLOADS, Attention.Ring(if (known.isEmpty()) -1f else known.average().toFloat()))
        }
    }
}

/**
 * The left menu: press Start anywhere in the Gaming shell (docs/SPEC.md
 * 7j, "Gaming controls", mytop-project/tracker#258). It is where things LIVE
 * and how you get to them -- the destinations -- while the Quick Menu on
 * the right (R2) is quick management only.
 *
 * Steam's main menu, measured (docs/SPEC.md 7k, [SideMenu]): a 240dp panel
 * flush with the left edge, starting below the top and ending at the menu's
 * own hint row, over the page dimmed by the scrim role's own strength. When
 * a game is running, its Resume row leads (DroidDeck's Resume item,
 * ui/FrontEndRail.kt at 9310d19, with a live dot that pulses while motion
 * is on); the destinations follow, the one the person is on marked by a
 * short accent pill at the panel's edge and the ones with something waiting
 * by an accent dot.
 *
 * Its own layout, not the ES-DE theme's (no theme draws a menu), but
 * every colour and type style comes from the same tokens the theme feeds
 * the rest of the shell, so it follows a theme switch.
 *
 * Controller: Up/Down move, A goes there (or resumes), B or Start closes,
 * R2 swaps to the Quick Menu. Touch: tap a row, tap the dimmed page to
 * close. A Compose [Dialog] on purpose, like the Quick Menu: its window owns
 * input while it is open, so the shell underneath needs no fencing.
 */
@Composable
internal fun LeftMenu(
    entries: List<LeftMenuEntry>,
    // Where the person is; null over a game (the in-game overlay, mytop-project/tracker#740), where no row is "here" and
    // the cursor starts on Resume.
    current: GamingSection?,
    runningTitle: String?,
    onResume: () -> Unit,
    onSelect: (LeftMenuEntry) -> Unit,
    onOpenQuickMenu: () -> Unit,
    onDismiss: () -> Unit,
) {
    val window = currentShellWindow()
    val resumeRows = if (runningTitle != null) 1 else 0
    val running = runningTitle != null
    val rowsAbove = leftMenuRowsAbove(running)
    val rowCount = rowsAbove + entries.size
    // What is waiting, for the dots: read while the menu is open, never polled.
    val jobs by PluginJobsCenter.entries().collectAsState()
    val attention = leftMenuAttention(
        running = jobs.filter { !it.done && !it.paused }.map { it.fraction },
        needYou = jobs.count { job ->
            job.state == dev.droidtop.pluginhost.JobState.FAILED ||
                job.report?.let { it.count(dev.droidtop.pluginhost.Outcome.NEEDS_PICK) > 0 } == true
        },
    )
    // The frame's close slides the panel out first; every way out here goes through it.
    GamingLeftMenuFrame(
        window = window,
        onDismiss = onDismiss,
        dialog = { close, panel -> AndroidSidePanelDialog(close, panel) },
        onPanelOpened = { EsDeNavigationSounds.play(UiSound.PANEL_OPEN) },
        onPanelClosed = { EsDeNavigationSounds.play(UiSound.PANEL_CLOSE) },
        // Steam draws the main menu's legend where the footer is, not inside the panel.
        footer = {
            HintRow(
                bindings = gamingMainMenuHints(hasResume = resumeRows > 0, hasQuickMenu = true)
                    .map { (action, label) -> HintBinding(action, label) },
                background = Color.Transparent,
                modifier = Modifier.fillMaxWidth(),
            )
        },
    ) { _, close ->
        val press = rememberGamepadTouch()
        val cursor = remember(current, rowsAbove) {
            GamingLeftMenuCursor(current?.let { leftMenuStartIndex(entries, it, rowsAbove) } ?: 0)
        }
        fun activate(index: Int) {
            when (val row = leftMenuRowAt(index, running)) {
                LeftMenuRow.Resume -> onResume()
                is LeftMenuRow.Destination -> entries.getOrNull(row.index)?.let(onSelect)
            }
        }
        GamingLeftMenuList(
            cursor = cursor,
            rowCount = rowCount,
            rowKey = { if (running && it == 0) "resume" else entries[it - rowsAbove].key },
            bindInput = { modifier ->
                modifier.onPad(preview = true) { p ->
                    cursor.handle(p.action, p.repeat, rowCount, running, ::activate, close, onOpenQuickMenu, ::moveCue)
                }
            },
        ) { index ->
            val selected = index == cursor.index
            val click = { cursor.pressRow(index, press) }
            val hover = { cursor.index = index }
            if (runningTitle != null && index == 0) {
                GamingRunningGameRow(stringResource(R.string.resume), runningTitle, selected, click, hover)
            } else {
                val entry = entries[index - rowsAbove]
                SideMenuRow(entry, current != null && entry.isAt(current), attention[entry.section], selected, click, hover)
            }
        }
    }
}

@Composable
private fun SideMenuRow(entry: LeftMenuEntry, isCurrent: Boolean, waiting: Attention?, selected: Boolean, onClick: () -> Unit, onHover: () -> Unit) {
    GamingLeftMenuRow(
        label = entry.label,
        isCurrent = isCurrent,
        selected = selected,
        onClick = onClick,
        onHover = onHover,
        icon = { tint, modifier -> Icon(entry.glyph(), contentDescription = null, tint = tint, modifier = modifier) },
    ) {
        when (waiting) {
            null -> Unit
            Attention.Dot -> {
                Spacer(Modifier.width(Space.Sm))
                Box(Modifier.size(SideMenu.AttentionDot).background(MenuTokens.Accent, Corners.Pill))
            }
            is Attention.Ring -> {
                Spacer(Modifier.width(Space.Sm))
                dev.droidtop.ui.shared.JobRing(
                    waiting.fraction,
                    dev.droidtop.library.settings.JobLook.of(waiting.fraction)!!,
                    shellJobColors(),
                )
            }
        }
    }
}
