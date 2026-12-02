package dev.droidtop.shell.gamepad.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import dev.droidtop.library.theme.esDeCarouselAnimMs

/** Animates and reports the continuous camera position shared by the primary and its element layers. */
@Composable
fun rememberEsDeCarouselCamera(
    startIndex: Int,
    focusedIndex: Int,
    entryCount: Int,
    stoppedTick: Int,
    scrollVelocity: Int,
    instantItemTransitions: Boolean,
    onCamOffsetChanged: ((Float) -> Unit)? = null,
): State<Float> {
    val camOffset = remember { Animatable(startIndex.toFloat()) }

    // ES-DE's `mCamOffset`, published for whoever composes this carousel
    // (the system view's element layer follows it). Collected from a snapshot
    // flow so the value leaves this widget without any of its own
    // recomposition depending on it.
    val reportCamOffset = rememberUpdatedState(onCamOffsetChanged)
    LaunchedEffect(Unit) {
        snapshotFlow { camOffset.value }.collect { offset ->
            reportCamOffset.value?.invoke(offset)
        }
    }

    // CarouselComponent::onCursorChanged: each cursor move, and the release after a held run, restarts the camera
    // from where it is towards the cursor, eased out, for as long as esDeCarouselAnimMs says (mytop-project/tracker#782).
    // A move made while the camera is still sliding (a quick tap, a held run) retargets it in a short slide, so the
    // camera keeps pace with the cursor; that is droidtop's one deviation from ES-DE, see esDeCarouselAnimMs.
    // Whether the camera is sliding is kept here rather than read from the Animatable: a new move cancels the old
    // slide before the next one starts.
    val camSliding = remember { booleanArrayOf(false) }
    LaunchedEffect(focusedIndex, stoppedTick, instantItemTransitions, entryCount) {
        val startPos = camOffset.value
        val target = shortestCamOffsetStep(startPos, focusedIndex, entryCount)
        if (instantItemTransitions) {
            camOffset.snapTo(target)
            return@LaunchedEffect
        }
        if (target == startPos) return@LaunchedEffect
        val retarget = camSliding[0]
        camSliding[0] = true
        camOffset.animateTo(
            targetValue = target,
            animationSpec = tween(
                durationMillis = esDeCarouselAnimMs(startPos, target, scrollVelocity, retarget),
                easing = Easing { t -> 1f - (1f - t) * (1f - t) },
            ),
        )
        camSliding[0] = false
    }

    return camOffset.asState()
}

/**
 * ES-DE's own wraparound "shortest path" logic
 * (`CarouselComponent::onCursorChanged`'s `posMax` handling): the signed
 * step from [from] that lands on the entry at [toIndex], choosing
 * whichever direction crosses fewer entries -- so a step off either end
 * of a looping list continues one step further in the same direction
 * ([from] plus or minus 1) instead of reversing across the whole list to
 * reach the wrapped index directly. The result is not reduced modulo
 * [entryCount]: [from] (`camOffset`) is meant to grow or shrink without
 * bound as the cursor keeps moving one way, and it is the RENDERED index
 * that wraps (`EsDeSystemSlide.wrap`, [layoutEsDeCarousel]), not this
 * animated position. Zero or one entries never move.
 *
 * On an exact tie (halfway around an even-length list) this picks the
 * forward direction; real ES-DE's own tie-break is not observable
 * without a device at that exact state, and either choice reduces to the
 * same on-screen index.
 */
internal fun shortestCamOffsetStep(from: Float, toIndex: Int, entryCount: Int): Float {
    if (entryCount <= 1) return from
    val raw = toIndex - from
    var wrapped = raw % entryCount
    if (wrapped > entryCount / 2f) wrapped -= entryCount
    if (wrapped <= -entryCount / 2f) wrapped += entryCount
    return from + wrapped
}
