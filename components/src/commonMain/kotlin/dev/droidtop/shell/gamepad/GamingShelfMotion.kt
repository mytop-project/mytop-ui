package dev.droidtop.shell.gamepad

// Rise is ported from DroidDeck (ui/FrontEndScreen.kt at 9310d19, `Rise` and `staggerIn`, GPL-3.0, see
// NOTICE.md), reworked onto droidtop's Motion roles: it runs in the layer phase instead of an
// AnimatedVisibility. The sheen ported with it is in :ui-shared's Shine.kt.

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import dev.droidtop.ui.shared.Motion

/**
 * Block [index] of a page fading in when it first composes (docs/SPEC.md
 * "Gaming motion and focus", Rise): it fades up from [Motion.RiseDp] below,
 * one stagger step after the block before it. Layer phase only, so the
 * block lays out once and nothing recomposes while it rises; with motion
 * off it is simply there.
 */
fun Modifier.rise(index: Int): Modifier = composed {
    val t = remember { Animatable(if (Motion.enabled) 0f else 1f) }
    LaunchedEffect(Unit) { t.animateTo(1f, Motion.rise(index)) }
    graphicsLayer {
        val p = t.value
        alpha = p
        translationY = (1f - p) * Motion.RiseDp * density
    }
}
