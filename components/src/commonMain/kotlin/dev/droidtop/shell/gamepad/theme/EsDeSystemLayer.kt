package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import dev.droidtop.library.theme.EsDeSystemSlide
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeTransitionAnimation
import dev.droidtop.library.theme.strOrNull

/** One motion state for the primary cursor and the layers around it. */
data class EsDeSystemBrowserMotion(
    val camera: MutableFloatState,
    val fade: EsDeSystemFade,
    val sliding: Boolean,
)

@Composable
fun rememberEsDeSystemBrowserMotion(
    initialIndex: Int,
    focusedIndex: Int,
    animation: EsDeTransitionAnimation,
    systemCount: Int,
): EsDeSystemBrowserMotion = EsDeSystemBrowserMotion(
    camera = rememberEsDeSystemCamera(initialIndex),
    fade = rememberEsDeSystemFade(focusedIndex, animation),
    sliding = slidesBetweenEsDeSystems(animation, systemCount),
)

/** Start the backdrop camera on the same system as the restored primary focus. */
@Composable
fun rememberEsDeSystemCamera(initialIndex: Int): MutableFloatState =
    remember { mutableFloatStateOf(initialIndex.toFloat()) }

/** Grid and text-list themes report focus without a continuous carousel camera. */
fun MutableFloatState.onEsDeSystemFocused(primaryType: String?, index: Int) {
    if (primaryType != "carousel") floatValue = index.toFloat()
}

fun slidesBetweenEsDeSystems(animation: EsDeTransitionAnimation, systemCount: Int): Boolean =
    animation == EsDeTransitionAnimation.SLIDE && systemCount > 1

/** The same primary orientation drives both the carousel and its traveling backdrops. */
fun esDeSystemSlideHorizontal(primary: EsDeThemeElement?): Boolean =
    EsDeSystemSlide.slidesHorizontally(primary?.type, primary.strOrNull("type"))

/** Clip a traveling system's artwork to its viewport before it passes its neighbors. */
fun Modifier.esDeSystemSlideSlot(horizontal: Boolean, displacement: () -> Float): Modifier =
    fillMaxSize().graphicsLayer {
        val offset = displacement()
        if (horizontal) translationX = offset * size.width else translationY = offset * size.height
        clip = true
    }

/**
 * One half of the system view's element layer -- the elements below the
 * primary component, or the ones above it -- drawn for every system near
 * the camera and translated by its distance from it.
 *
 * This is `SystemView::renderElements` (SystemView.cpp:1565-1745) with
 * the arithmetic in [EsDeSystemSlide]. ES-DE does not cross-fade or swap
 * these: the primary component owns a continuous camera offset and each
 * system's elements are drawn at `(i - mCamOffset) * mSize` from rest, so
 * the neighbours slide in from the sides exactly as fast as the carousel
 * scrolls (:1624-1637), each clipped to its own slot (:1639-1646). At
 * rest only the system under the camera is drawn (:1572-1580).
 *
 * [camOffset] is read in the draw phase and in a derived state, never
 * during composition: the offset changes every frame, and only the set of
 * systems being drawn -- which changes once per entry -- is worth
 * recomposing for.
 */
@Composable
fun EsDeSystemLayer(
    camOffset: State<Float>,
    systemCount: Int,
    render: @Composable (systemIndex: Int, displacement: () -> Float) -> Unit,
) {
    val rendered by remember(camOffset, systemCount) {
        derivedStateOf {
            EsDeSystemSlide.renderedIndices(
                camOffset = camOffset.value,
                systemCount = systemCount,
                animating = EsDeSystemSlide.animating(camOffset.value),
            )
        }
    }
    rendered.forEach { position ->
        // Keyed by the SLOT, not by the system in it: a slot keeps its
        // place on screen while the system inside it changes as the
        // camera moves past, which is what keeps a video or an animation
        // from restarting on every step.
        key(position) {
            render(EsDeSystemSlide.wrap(position, systemCount)) {
                EsDeSystemSlide.displacement(position, camOffset.value)
            }
        }
    }
}
