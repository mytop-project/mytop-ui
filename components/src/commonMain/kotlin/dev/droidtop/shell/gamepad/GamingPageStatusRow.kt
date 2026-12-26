package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import dev.droidtop.shell.gamepad.TypeRole
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.QuickGlyph
import dev.droidtop.shell.gamepad.QuickGlyphIcon
import dev.droidtop.shell.gamepad.Space

enum class PageStatusTone { GOOD, PLAIN, WAITING }

data class GamingPageReadiness(val label: String, val tone: PageStatusTone)

fun gamingPageReadiness(
    ready: Boolean,
    verb: String = "play",
    runner: String? = null,
    reason: String? = null,
    running: Boolean = false,
): GamingPageReadiness = when {
    running -> GamingPageReadiness("Running", PageStatusTone.GOOD)
    ready -> {
        val withRunner = runner?.takeIf(String::isNotBlank)?.let { " with $it" }.orEmpty()
        GamingPageReadiness("Ready to $verb$withRunner", PageStatusTone.GOOD)
    }
    else -> {
        val detail = reason?.takeIf(String::isNotBlank)?.let { ": $it" }.orEmpty()
        GamingPageReadiness("Not ready to $verb$detail", PageStatusTone.WAITING)
    }
}

data class GamingPageStatus(
    val label: String,
    val tone: PageStatusTone,
    val visibleLabel: String? = null,
    val glyph: @Composable (Color, Dp) -> Unit,
)

fun gamingPageStatus(label: String, tone: PageStatusTone, glyph: QuickGlyph, visibleLabel: String? = null): GamingPageStatus =
    GamingPageStatus(label, tone, visibleLabel) { tint, size ->
        QuickGlyphIcon(glyph, tint, Modifier.size(size))
    }

/**
 * The first readiness statement is visible on the art-led page. Preserve the owner's compact status
 * icons for the remaining known states; their spoken labels are unchanged. The actual launcher
 * action and reason still live in the action band; this is not an alternate launch decision.
 */
@Composable
fun GamingPageStatusRow(statuses: List<GamingPageStatus>, modifier: Modifier = Modifier, showReadiness: Boolean = false) {
    if (statuses.isEmpty()) return
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.Xs)) {
        if (showReadiness) {
            Text(
                statuses.first().visibleLabel ?: statuses.first().label,
                modifier = Modifier.clearAndSetSemantics { contentDescription = statuses.first().label },
                color = MenuTokens.OnSurfaceMuted, style = TypeRole.supporting,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(Space.Sm), verticalAlignment = Alignment.CenterVertically) {
            statuses.forEachIndexed { index, status ->
                val tint = when (status.tone) {
                    PageStatusTone.GOOD -> MenuTokens.Accent
                    PageStatusTone.PLAIN -> MenuTokens.OnSurface
                    PageStatusTone.WAITING -> MenuTokens.OnSurfaceMuted
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(18.dp).clearAndSetSemantics {
                        if (!showReadiness || index != 0) contentDescription = status.label
                    },
                ) {
                    status.glyph(tint, 18.dp)
                }
            }
        }
    }
}
