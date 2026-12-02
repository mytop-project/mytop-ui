package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import dev.droidtop.shell.gamepad.Space

enum class PageStatusTone { GOOD, PLAIN, WAITING }

data class GamingPageStatus(
    val label: String,
    val tone: PageStatusTone,
    val glyph: @Composable (Color, Dp) -> Unit,
)

@Composable
fun GamingPageStatusRow(statuses: List<GamingPageStatus>, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(Space.Sm), verticalAlignment = Alignment.CenterVertically) {
        statuses.forEach { status ->
            val tint = when (status.tone) {
                PageStatusTone.GOOD -> MenuTokens.Accent
                PageStatusTone.PLAIN -> MenuTokens.OnSurface
                PageStatusTone.WAITING -> MenuTokens.OnSurfaceMuted
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(18.dp).clearAndSetSemantics { contentDescription = status.label },
            ) {
                status.glyph(tint, 18.dp)
            }
        }
    }
}
