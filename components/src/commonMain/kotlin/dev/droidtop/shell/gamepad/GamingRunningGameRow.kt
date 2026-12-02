package dev.droidtop.shell.gamepad

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import dev.droidtop.ui.shared.Motion

/** A live game at the top of the main menu. */
@Composable
fun GamingRunningGameRow(label: String, title: String, selected: Boolean, onClick: () -> Unit, onHover: () -> Unit) {
    Column {
        Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.sideMenuFocus(selected, onClick, onHover)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = SideMenu.RowPaddingStart, end = SideMenu.RowPaddingEnd, top = Space.Xs, bottom = Space.Xs),
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.size(SideMenu.IconSize)) {
                    LiveDot()
                }
                Spacer(Modifier.width(SideMenu.IconGap))
                Column(verticalArrangement = Arrangement.spacedBy(Space.Hair)) {
                    Text(label, color = MenuTokens.OnSurface, style = TypeRole.rowTitle, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    Text(title, color = MenuTokens.OnSurfaceMuted, style = TypeRole.supporting, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(Space.Sm))
    }
}

/** The live dot, and while motion is on a ring that grows out of it and fades, once per [Motion.LivePulseMs]. */
@Composable
private fun LiveDot() {
    val colour = MenuTokens.Affirmative
    Box(contentAlignment = Alignment.Center, modifier = Modifier.size(SideMenu.LiveRing)) {
        if (Motion.enabled) {
            val pulse by rememberInfiniteTransition(label = "live").animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(Motion.LivePulseMs, easing = Motion.Glide), RepeatMode.Restart),
                label = "live ring",
            )
            Box(
                Modifier
                    .size(SideMenu.LiveRing)
                    .drawBehind {
                        val p = pulse
                        val radius = size.minDimension / 2f * (SideMenu.LiveDot / SideMenu.LiveRing + (SideMenu.LiveRingGrowth - SideMenu.LiveDot / SideMenu.LiveRing) * p)
                        drawCircle(colour.copy(alpha = colour.alpha * (1f - p)), radius = radius, style = Stroke(MenuTokens.FocusRingWidth.toPx()))
                    },
            )
        }
        Box(Modifier.size(SideMenu.LiveDot).background(colour, Corners.Pill))
    }
}
