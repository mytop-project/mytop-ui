package dev.droidtop.shell.gamepad

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.droidtop.ui.shared.Motion

data class GamingLaunchPresentation(
    val id: String,
    val title: String,
    val via: String?,
    val origin: Rect?,
)

/** Tracks launch feedback independently of the host's pending launch request. */
class GamingLaunchFeedbackState<Feedback : Any> {
    var current by mutableStateOf<Feedback?>(null)
        private set
    var attempt by mutableIntStateOf(0)
        private set

    fun show(feedback: Feedback): Int {
        attempt++
        current = feedback
        return attempt
    }

    /** A late completion must not dismiss feedback for a newer attempt. */
    fun dismiss(expectedAttempt: Int = attempt) {
        if (expectedAttempt == attempt) current = null
    }
}

/** Wide game art has priority on the full-screen launch surface, with cover art as the fallback. */
fun <Art : Any> gamingLaunchArtwork(wide: List<Art>, cover: Art?): List<Art> =
    (wide + listOfNotNull(cover)).distinct()

/** Covers the current Gaming Mode page with launch feedback and blocks pointer input behind it. */
@Composable
fun <Art : Any> GamingLaunchFeedback(
    presentation: GamingLaunchPresentation,
    screenOrigin: (LayoutCoordinates) -> Offset,
    background: Modifier = Modifier.gamingThemeGround(),
    artworkCandidates: List<Art>,
    attempt: Int = 0,
    artwork: @Composable (Art, Modifier, ContentScale, () -> Unit) -> Unit,
) {
    var unavailable by remember(presentation.id, artworkCandidates, attempt) { mutableStateOf(emptySet<Art>()) }
    val candidate = artworkCandidates.firstOrNull { it !in unavailable }
    GamingLaunchOverlay {
        key(attempt) {
            GamingLaunchScreen(presentation, screenOrigin, background) { modifier, scale ->
                if (candidate != null) {
                    artwork(candidate, modifier, scale) { unavailable = unavailable + candidate }
                }
            }
        }
    }
}

/**
 * The screen shown while a game is starting (real ES-DE has one too --
 * GuiLaunchScreen). Without it, launching freezes the shell mid-frame
 * for however long the emulator takes to appear, which reads as a hang
 * rather than as work happening: on this hardware a cold PS2 or Switch
 * emulator start is comfortably several seconds.
 *
 * The game's own art carries it, dimmed so the text stays legible over
 * anything, with the launch target named because "which emulator is
 * this even using" is the first question when a launch goes wrong.
 *
 * Started from a game page's Play, the screen grows out of that button in
 * the launch colour and appears as the colour fades ([LaunchFlood], behind
 * the Animations switch); started any other way it simply appears. With
 * motion off the waiting line holds still instead of pulsing.
 */
@Composable
private fun GamingLaunchScreen(
    presentation: GamingLaunchPresentation,
    screenOrigin: (LayoutCoordinates) -> Offset,
    background: Modifier,
    artwork: @Composable (Modifier, ContentScale) -> Unit,
) {
    val (id, title, via, origin) = presentation
    val from = remember(id) { origin?.takeIf { Motion.enabled } }
    var covered by remember(id) { mutableStateOf(from == null) }
    val reveal = remember(id) { Animatable(if (from == null) 1f else 0f) }
    LaunchedEffect(covered) { if (covered) reveal.animateTo(1f, Motion.tw(LAUNCH_FLOOD_FADE_MS)) }
    val pulse = rememberLaunchPulse()
    // The launch screen covers the shell, so the shell's focus ring (drawn over everything in its
    // window) must not show through it: with motion off it stayed on the capsule the page was opened
    // from, a bare outline over the launch art (rig, build 1535).
    val glide = LocalFocusGlide.current
    DisposableEffect(glide) {
        glide?.hidden = true
        onDispose { glide?.hidden = false }
    }

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = reveal.value }.then(background),
            contentAlignment = Alignment.Center,
        ) {
            // Dimming preserves the original layout without another render pass.
            artwork(Modifier.fillMaxSize().alpha(0.35f), ContentScale.Crop)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 64.dp)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(
                    title,
                    color = MenuTokens.OnSurface,
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    if (via != null) "Starting with $via" else "Starting",
                    color = MenuTokens.Value,
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.graphicsLayer { alpha = pulse.value },
                )
            }
            // A quiet progress rail rather than a spinner: a spinner over
            // artwork reads as a loading failure, a rail reads as work.
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(3.dp)
                    .graphicsLayer { alpha = pulse.value * 0.7f }
                    .background(MenuTokens.Accent),
            )
        }
        if (from != null) {
            LaunchFlood(from = from, fill = MenuTokens.Launch, cornerAtRest = Corners.CrispRadius, screenOrigin = screenOrigin, onCovered = { covered = true })
        }
    }
}

/** The waiting line's pulse, read in the layer phase; held at full with motion off. */
@Composable
private fun rememberLaunchPulse(): State<Float> {
    if (!Motion.enabled) return remember { mutableStateOf(1f) }
    val transition = rememberInfiniteTransition(label = "launch-pulse")
    return transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        // An ambient role (Motion.AmbientPulseMs); a repeating spec has no snap to fall back to, so motion off
        // does not build it at all (above).
        animationSpec = infiniteRepeatable(tween(Motion.AmbientPulseMs), RepeatMode.Reverse),
        label = "launch-pulse-alpha",
    )
}
