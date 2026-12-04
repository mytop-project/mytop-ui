package dev.droidtop.shell.gamepad.theme

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.KeyframesSpec
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import dev.droidtop.library.theme.EsDeStationaryMode
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeTransitionBehaviour
import dev.droidtop.library.theme.boolOrNull
import dev.droidtop.library.theme.strOrNull
import dev.droidtop.library.theme.EsDeTransitionAnimation
import dev.droidtop.library.theme.EsDeViewTransition

/**
 * ES-DE's own view-transition timings, from ViewController.cpp.
 *
 *  * FADE is NOT a cross-fade. ViewController.cpp:951-992 fades the whole
 *    screen out over `FADE_DURATION` (120 ms), waits `FADE_WAIT` (200 ms)
 *    with the screen black and the view swapped underneath, then fades
 *    back in over another 120 ms. Reproduced as an exit, a gap and a
 *    delayed enter rather than two overlapping fades, because the black
 *    in the middle is the effect.
 *  * SLIDE is a camera move of 400 ms on an ease-out cubic
 *    (MoveCameraAnimation.h:25-33 -- duration 400, `t*t*t + 1` after
 *    `t -= 1`, which is exactly ease-out cubic).
 *  * INSTANT is a cut, and it is what every transition is before a theme
 *    profile says otherwise (ThemeData.cpp:1053-1054).
 */
private const val FADE_DURATION_MS = 120
private const val FADE_WAIT_MS = 200
internal const val SLIDE_DURATION_MS = 400

/** Fade a single mounted view through black before the host switches its active route. */
class EsDeViewFade {
    private val shade = Animatable(0f)
    val opacity: Float get() = shade.value
    var running by mutableStateOf(false)
        private set

    suspend fun swap(changeView: () -> Unit) {
        if (running) return
        running = true
        try {
            shade.snapTo(0f)
            shade.animateTo(1f, tween(FADE_DURATION_MS))
            changeView()
            delay(FADE_WAIT_MS.toLong())
            shade.animateTo(0f, tween(FADE_DURATION_MS))
        } finally {
            running = false
        }
    }
}

/**
 * One transition as a Compose [ContentTransform].
 *
 * [towardsGamelist] carries ES-DE's own screen layout, which decides
 * which way a slide goes: the system-select view sits one screen height
 * BELOW the gamelists (ViewController.cpp:1229 positions it at
 * `0, getScreenHeight()`), so entering a gamelist moves the camera up and
 * the gamelist arrives from the top edge, and leaving one reverses that.
 */
fun AnimatedContentTransitionScope<*>.esDeViewTransition(
    animation: EsDeTransitionAnimation,
    towardsGamelist: Boolean,
): ContentTransform = when (animation) {
    EsDeTransitionAnimation.INSTANT ->
        (EnterTransition.None togetherWith ExitTransition.None).withoutSizeAnimation()
    EsDeTransitionAnimation.FADE ->
        (
            fadeIn(tween(FADE_DURATION_MS, delayMillis = FADE_DURATION_MS + FADE_WAIT_MS)) togetherWith
                fadeOut(tween(FADE_DURATION_MS))
            ).withoutSizeAnimation()
    EsDeTransitionAnimation.SLIDE -> {
        val towards =
            if (towardsGamelist) AnimatedContentTransitionScope.SlideDirection.Down
            else AnimatedContentTransitionScope.SlideDirection.Up
        (
            slideIntoContainer(towards, tween(SLIDE_DURATION_MS, easing = EaseOutCubic)) togetherWith
                slideOutOfContainer(towards, tween(SLIDE_DURATION_MS, easing = EaseOutCubic))
            ).withoutSizeAnimation()
    }
}

/**
 * Both views fill the same screen, so there is no size change to animate
 * -- but the container must still CLIP, or a sliding view would be drawn
 * outside it. Snapping the size keeps the clip without inventing a resize
 * ES-DE has no equivalent of.
 *
 * Built through the public constructor: the property setter is internal and
 * the `using` infix is not importable in this Compose version.
 */
private fun ContentTransform.withoutSizeAnimation(): ContentTransform = ContentTransform(
    targetContentEnter,
    initialContentExit,
    targetContentZIndex,
    SizeTransform(clip = true) { _, _ -> snap() },
)

/**
 * What the view around an element is doing right now, so the element can
 * apply ES-DE's two transition-time behaviours: `stationary` and
 * `renderDuringTransitions` (both decided per rendered child in
 * GamelistView.cpp:484-548 and SystemView.cpp:1583-1610, ported in
 * [dev.droidtop.library.theme.EsDeTransitionBehaviour]).
 *
 * [displacement] is how far this copy of the view is currently pushed
 * away from its resting place, as a fraction of the container's height
 * and signed the way the slide moves it. ES-DE gets the same number for
 * free -- a stationary child is simply rendered with the identity matrix
 * instead of the camera's (GamelistView.cpp:552-556), because the camera
 * IS the displacement -- so here a stationary element is translated back
 * by exactly that fraction and ends up pinned to the screen.
 */
data class EsDeTransitionContext(
    val kind: EsDeViewTransition,
    val animation: EsDeTransitionAnimation,
    /** True while the transition is actually moving. */
    val running: Boolean,
    /** True for the copy of the view that is being left behind. */
    val outgoing: Boolean,
    val displacement: Float,
)

enum class EsDeLayerMotion { MOVING, STATIONARY, HIDDEN }

/** Cancels the camera displacement for a layer pinned to the window. */
fun Modifier.esDeStationaryLayer(motion: EsDeLayerMotion, transition: EsDeTransitionContext?): Modifier =
    if (motion == EsDeLayerMotion.STATIONARY && transition != null) {
        fillMaxSize().graphicsLayer { translationY = -transition.displacement * size.height }
    } else this

/** Resolve how one themed layer participates in the current transition. */
fun EsDeThemeElement.motionIn(transition: EsDeTransitionContext?): EsDeLayerMotion {
    if (transition?.running != true) return EsDeLayerMotion.MOVING
    val (kind, animation) = transition
    if (!EsDeTransitionBehaviour.rendersDuringTransition(
            boolOrNull("renderDuringTransitions") ?: true, kind, animation,
        )
    ) return EsDeLayerMotion.HIDDEN
    val stationary = EsDeTransitionBehaviour.isStationary(
        EsDeStationaryMode.parse(strOrNull("stationary")), kind, animation,
    )
    if (!stationary) return EsDeLayerMotion.MOVING
    return if (transition.outgoing) EsDeLayerMotion.HIDDEN else EsDeLayerMotion.STATIONARY
}

/**
 * The transition context for the content currently being composed inside
 * an [androidx.compose.animation.AnimatedContent].
 *
 * The displacement is animated with the SAME duration and easing the
 * slide itself uses, over the same three [EnterExitState] values, so it
 * tracks the container's real offset rather than estimating it.
 */
@Composable
fun AnimatedVisibilityScope.esDeTransitionContext(
    kind: EsDeViewTransition,
    animation: EsDeTransitionAnimation,
    towardsGamelist: Boolean,
    outgoing: Boolean,
): EsDeTransitionContext {
    val displacement = if (animation != EsDeTransitionAnimation.SLIDE) {
        0f
    } else {
        // slideIntoContainer(Down) brings the new view in from the top
        // edge and slideOutOfContainer(Down) pushes the old one off the
        // bottom; Up is the mirror of that.
        transition.animateFloat(
            transitionSpec = { tween(SLIDE_DURATION_MS, easing = EaseOutCubic) },
            label = "ES-DE slide displacement",
        ) { state ->
            when (state) {
                EnterExitState.PreEnter -> if (towardsGamelist) -1f else 1f
                EnterExitState.Visible -> 0f
                EnterExitState.PostExit -> if (towardsGamelist) 1f else -1f
            }
        }.value
    }
    return EsDeTransitionContext(
        kind = kind,
        animation = animation,
        running = transition.currentState != transition.targetState,
        outgoing = outgoing,
        displacement = displacement,
    )
}

/** Draw the system view and game lists with the active ES-DE transition profile. */
@Composable
fun <Group : Any> EsDeAnimatedViews(
    group: Group?,
    animations: Map<EsDeViewTransition, EsDeTransitionAnimation>,
    modifier: Modifier = Modifier,
    content: @Composable (Group?, EsDeTransitionContext) -> Unit,
) {
    val history = remember { EsDeGroupHistory<Group>(null) }
    if (history.current != group) {
        history.previous = history.current
        history.current = group
    }
    val kind = esDeTransitionKind(history.previous, history.current)
    val animation = animations[kind] ?: EsDeTransitionAnimation.INSTANT
    val towardsGamelist = history.previous == null && history.current != null
    AnimatedContent(
        targetState = group,
        modifier = modifier,
        label = "ES-DE view transition",
        transitionSpec = {
            val targetKind = esDeTransitionKind(initialState, targetState)
            esDeViewTransition(
                animations[targetKind] ?: EsDeTransitionAnimation.INSTANT,
                towardsGamelist = initialState == null && targetState != null,
            )
        },
    ) { shownGroup ->
        content(shownGroup, esDeTransitionContext(kind, animation, towardsGamelist, outgoing = shownGroup != group))
    }
}

/** Keep the last committed inputs of a view while its outgoing copy is still rendered. */
@Composable
fun <T> rememberEsDeViewSnapshot(current: T, outgoing: Boolean): T {
    val retained = remember { EsDeViewSnapshot(current) }
    if (!outgoing) SideEffect { retained.value = current }
    return if (outgoing) retained.value else current
}

private class EsDeViewSnapshot<T>(var value: T)

private class EsDeGroupHistory<Group>(var current: Group?) {
    var previous: Group? = null
}

/**
 * Which transition ES-DE would call a move between these two views
 * (ViewController.cpp:1042-1120 names the six; droidtop's system view is
 * the `null` group and everything else is a gamelist).
 */
fun esDeTransitionKind(from: Any?, to: Any?): EsDeViewTransition = when {
    from == null && to == null -> EsDeViewTransition.SYSTEM_TO_SYSTEM
    from == null -> EsDeViewTransition.SYSTEM_TO_GAMELIST
    to == null -> EsDeViewTransition.GAMELIST_TO_SYSTEM
    else -> EsDeViewTransition.GAMELIST_TO_GAMELIST
}

/**
 * How long a system-to-system fade runs: ES-DE's own carousel animation
 * time of 400 ms multiplied by the 1.3 the fade animation is constructed
 * with (SystemView.cpp:427 and :474).
 */
const val ES_DE_SYSTEM_FADE_MS = 520L

/**
 * The fade curve itself, SystemView.cpp:447-458, as fractions of that
 * duration: up to full black over the first fifth, held to seven tenths,
 * then back down, reaching zero at nine tenths. The step at 0.7 is ES-DE's
 * own arithmetic -- its last segment mixes from `(t - 0.6) / 0.3`, which
 * is already two thirds of the way down the moment the segment begins --
 * and is reproduced rather than smoothed away.
 */
fun esDeSystemFadeSpec(startFade: Float = 0f): KeyframesSpec<Float> {
    val start = startFade.coerceIn(0f, 1f)
    // ES-DE's first segment is `mix(0, 1, clamp(t / 0.2 + startFade))`:
    // a fade that begins part-way to black reaches it sooner, which is
    // what keeps a fast scroll through the carousel from restarting the
    // fade from nothing every time.
    val black = (104f * (1f - start)).toInt().coerceIn(0, 363)
    return keyframes {
        durationMillis = ES_DE_SYSTEM_FADE_MS.toInt()
        start at 0
        1f at black
        1f at 364
        0.667f at 365
        0f at 468
    }
}

data class EsDeSystemFade(val elementIndex: Int, val opacity: State<Float>)

/** The carousel advances immediately, while a fade replaces the surrounding elements at black. */
@Composable
fun rememberEsDeSystemFade(focusedIndex: Int, animation: EsDeTransitionAnimation): EsDeSystemFade {
    var elementIndex by remember { mutableIntStateOf(focusedIndex) }
    val opacity = remember { Animatable(0f) }
    LaunchedEffect(focusedIndex, animation) {
        if (animation == EsDeTransitionAnimation.FADE && elementIndex != focusedIndex) {
            launch { opacity.animateTo(0f, esDeSystemFadeSpec(opacity.value)) }
            delay(ES_DE_SYSTEM_FADE_MS / 2)
            elementIndex = focusedIndex
        } else {
            elementIndex = focusedIndex
            opacity.snapTo(0f)
        }
    }
    return EsDeSystemFade(elementIndex, opacity.asState())
}
