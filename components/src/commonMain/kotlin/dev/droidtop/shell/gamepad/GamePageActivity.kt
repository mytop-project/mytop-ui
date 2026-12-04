package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import dev.droidtop.lib.ui.format.ValueFormat
import dev.droidtop.shell.gamepad.GamingDetailFactRow
import kotlin.math.roundToLong

fun gamingActivityFact(title: String, value: String? = null, subtitle: String? = null) =
    GamingPageFact<Nothing>(title, value, subtitle, tab = PageTab.ACTIVITY, plainRow = true)

/** Standard Activity facts, with the duration and any device breakdown supplied by the library adapter. */
fun gamingPlayHistoryFacts(
    nowMillis: Long,
    lastPlayedMillis: Long?,
    playTime: String?,
    playCount: Long,
    playTimeNote: String? = null,
    pastVerb: String = "played",
    timeLabel: String = "Play time",
): List<GamingPageFact<Nothing>> = listOfNotNull(
    lastPlayedMillis?.let { played ->
        gamingActivityFact("Last $pastVerb", ValueFormat.daysAgo(nowMillis, played).replaceFirstChar { it.uppercase() })
    },
    playTime?.let { gamingActivityFact(timeLabel, it, subtitle = playTimeNote) },
    playCount.takeIf { it > 0 }?.let { gamingActivityFact("Times $pastVerb", ValueFormat.count(it)) },
)

fun gamingPlayTime(hours: Double): String? {
    if (!hours.isFinite() || hours <= 0) return null
    return ValueFormat.duration((hours * 3600).roundToLong().coerceAtLeast(1L))
}

fun LazyListScope.gamingPageActivity(
    facts: List<GamingPageFact<*>>,
    history: List<GamingPageFact<*>>,
    showHistory: Boolean,
    onToggleHistory: () -> Unit,
    onFindBackups: () -> Unit,
) {
    if (facts.isEmpty()) item(key = "activity:empty") { GamingEmptyPageTab(PageTab.ACTIVITY) }
    items(facts) { GamingDetailFactRow(it, useComposeFocus = true) }
    if (history.isNotEmpty()) {
        item(key = "activity:history") {
            val title = if (showHistory) "Hide recent history" else "Show recent history (${history.size})"
            GamingDetailFactRow(gamingActivityFact(title), onSelect = onToggleHistory, useComposeFocus = true)
        }
        if (showHistory) items(history) { GamingDetailFactRow(it, useComposeFocus = true) }
    }
    item(key = "activity:backups") {
        GamingDetailFactRow(gamingActivityFact("Find save backups"), onSelect = onFindBackups, useComposeFocus = true)
    }
}
