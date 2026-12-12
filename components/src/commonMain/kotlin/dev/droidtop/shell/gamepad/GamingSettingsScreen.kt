package dev.droidtop.shell.gamepad

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import dev.droidtop.shell.gamepad.host.GamingChoice
import dev.droidtop.shell.gamepad.host.GamingSettingAction
import dev.droidtop.shell.gamepad.host.GamingSettingNote
import dev.droidtop.shell.gamepad.host.GamingSettingPageLink
import dev.droidtop.shell.gamepad.host.GamingSettingItem
import dev.droidtop.shell.gamepad.host.GamingSettings
import dev.droidtop.shell.gamepad.host.GamingSettingsPage
import dev.droidtop.shell.gamepad.host.GamingSlider
import dev.droidtop.shell.gamepad.host.GamingToggle
import dev.droidtop.shell.gamepad.input.GamepadAction
import dev.droidtop.shell.gamepad.input.onPad
import kotlinx.coroutines.launch

private class Level(val load: suspend () -> GamingSettingsPage) {
    var page by mutableStateOf<GamingSettingsPage?>(null)
    var selected by mutableStateOf(0)
}

private fun firstRow(level: Level, page: GamingSettingsPage) {
    if (page.items.getOrNull(level.selected)?.isRow() != true) {
        level.selected = page.items.indexOfFirst { it.isRow() }.coerceAtLeast(0)
    }
}

private fun GamingSettingItem.isRow() = this !is GamingSettingNote

private fun valueOf(item: GamingSettingItem): String? = when (item) {
    is GamingToggle -> if (item.on) "On" else "Off"
    is GamingChoice -> item.options.firstOrNull { it.first == item.current }?.second ?: item.current
    is GamingSlider -> item.current.toString()
    is GamingSettingAction -> item.value
    is GamingSettingPageLink -> item.value
    is GamingSettingNote -> null
}

/**
 * The shell's Settings: the host's pages one under another. Up and down move, A changes or opens, left and right step
 * a choice or a slider, B goes up a page and, at the first page, hands B back to the shell.
 */
@Composable
fun GamingSettingsScreen(settings: GamingSettings, modifier: Modifier = Modifier, refreshMs: Long? = null) {
    val scope = rememberCoroutineScope()
    val levels = remember { mutableStateListOf<Level>() }
    val focus = remember { FocusRequester() }
    var armed by remember { mutableStateOf<String?>(null) }
    var said by remember { mutableStateOf<String?>(null) }

    fun reload(level: Level) {
        scope.launch { level.page = level.load().also { firstRow(level, it) } }
    }
    LaunchedEffect(settings) {
        levels.clear()
        val root = Level { settings.root() }
        levels.add(root)
        root.page = root.load().also { firstRow(root, it) }
        focus.requestFocus()
    }
    val level = levels.lastOrNull()
    val page = level?.page
    val rows = page?.items.orEmpty()

    fun step(direction: Int) {
        val at = level ?: return
        var next = at.selected + direction
        while (next in rows.indices && !rows[next].isRow()) next += direction
        if (next in rows.indices) at.selected = next
        armed = null
    }

    fun adjust(direction: Int) {
        val at = level ?: return
        when (val item = rows.getOrNull(at.selected)) {
            is GamingChoice -> if (item.options.isNotEmpty()) {
                val index = item.options.indexOfFirst { it.first == item.current }
                val to = (index + direction).mod(item.options.size)
                scope.launch {
                    item.onSelect(item.options[to].first)
                    reload(at)
                }
            }
            is GamingSlider -> scope.launch {
                item.onChange((item.current + direction).coerceIn(item.min, item.max))
                reload(at)
            }
            else -> Unit
        }
    }

    fun activate() {
        val at = level ?: return
        when (val item = rows.getOrNull(at.selected)) {
            is GamingToggle -> scope.launch {
                item.onChange(!item.on)
                reload(at)
            }
            is GamingChoice -> adjust(1)
            is GamingSettingPageLink -> {
                val next = Level(item.page)
                levels.add(next)
                scope.launch { next.page = next.load().also { firstRow(next, it) } }
            }
            is GamingSettingAction -> {
                if (item.confirm != null && armed != item.id) {
                    armed = item.id
                } else {
                    armed = null
                    scope.launch {
                        said = item.run()
                        reload(at)
                    }
                }
            }
            else -> Unit
        }
    }

    if (refreshMs != null) {
        LaunchedEffect(settings) {
            while (true) {
                kotlinx.coroutines.delay(refreshMs)
                levels.lastOrNull()?.let { reload(it) }
            }
        }
    }
    val list = rememberLazyListState()
    LaunchedEffect(level?.selected, levels.size) {
        level?.selected?.let { list.animateScrollToItem((it - 2).coerceAtLeast(0)) }
    }

    Column(
        modifier.fillMaxSize().focusRequester(focus).onPad { press ->
            when (press.action) {
                GamepadAction.UP -> step(-1)
                GamepadAction.DOWN -> step(1)
                GamepadAction.LEFT -> adjust(-1)
                GamepadAction.RIGHT -> adjust(1)
                GamepadAction.A -> activate()
                GamepadAction.B, GamepadAction.BACK -> {
                    if (levels.size > 1) {
                        levels.removeAt(levels.lastIndex)
                        armed = null
                        said = null
                    } else {
                        return@onPad false
                    }
                }
                else -> return@onPad false
            }
            true
        }.focusable().padding(horizontal = Space.Lg),
        verticalArrangement = Arrangement.spacedBy(Space.Sm),
    ) {
        Text(page?.title ?: "Settings", style = TypeRole.screenTitle, color = MenuTokens.OnSurface)
        said?.let { Text(it, style = TypeRole.supporting, color = MenuTokens.OnSurfaceMuted) }
        LazyColumn(Modifier.fillMaxSize(), state = list, verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
            itemsIndexed(rows, key = { _, item -> item.id }) { index, item ->
                val selected = index == level?.selected
                if (item is GamingSettingNote) {
                    Text(item.title, style = TypeRole.supporting, color = MenuTokens.OnSurfaceMuted, modifier = Modifier.padding(Space.Sm))
                } else {
                    Row(
                        Modifier.gamingMenuRowFrame(selected).padding(horizontal = Space.Md, vertical = Space.Sm),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.title, style = TypeRole.rowTitle, color = MenuTokens.OnSurface)
                            val sub = if (armed == item.id) "Press A again to confirm" else item.subtitle
                            if (sub != null) Text(sub, style = TypeRole.supporting, color = MenuTokens.OnSurfaceMuted)
                        }
                        valueOf(item)?.let { Text(it, style = TypeRole.body, color = MenuTokens.OnSurfaceMuted) }
                        if (item is GamingSettingPageLink) Text("  ›", color = MenuTokens.OnSurfaceMuted)
                    }
                }
            }
        }
    }
}
