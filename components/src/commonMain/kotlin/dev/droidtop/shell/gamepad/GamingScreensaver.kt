package dev.droidtop.shell.gamepad

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.droidtop.library.settings.ScreensaverContent
import dev.droidtop.library.settings.ScreensaverLook
import dev.droidtop.library.settings.ScreensaverMode
import dev.droidtop.ui.shared.Motion
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update

/** Restarts the idle delay on input without recomposing the shell on every event. */
class GamingIdleTimer {
    private val input = MutableStateFlow(0L)

    fun noteInput() {
        input.update { it + 1 }
    }

    suspend fun collectIdle(idleSeconds: Int, onIdle: () -> Unit) {
        input.collectLatest {
            delay(idleSeconds * 1000L)
            onIdle()
        }
    }
}

/** The host supplies eligibility. The common effect handles mode changes and idle collection. */
@Composable
fun GamingIdleScreensaver(
    timer: GamingIdleTimer,
    mode: ScreensaverMode,
    allowed: Boolean,
    onIdle: () -> Unit,
    onUnavailable: () -> Unit,
) {
    val show by rememberUpdatedState(onIdle)
    val hide by rememberUpdatedState(onUnavailable)
    LaunchedEffect(timer, mode, allowed) {
        if (!allowed || mode == ScreensaverMode.OFF) hide()
        else timer.collectIdle(mode.idleSeconds) { show() }
    }
}

/** Observe pointer activity before child controls consume it. */
fun Modifier.observeGamingIdlePointer(
    timer: GamingIdleTimer,
    enabled: Boolean = true,
    onPointer: (PointerEvent) -> Unit = {},
): Modifier = composed {
    val trackIdle by rememberUpdatedState(enabled)
    val handlePointer by rememberUpdatedState(onPointer)
    pointerInput(timer) {
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                if (trackIdle) timer.noteInput()
                handlePointer(event)
            }
        }
    }
}

data class GamingScreensaverSlide(val title: String, val media: String)

private const val SLIDE_SECONDS = 12L

/** Holds a wake key through its release, even before the screensaver's focus target attaches. */
fun Modifier.gamingScreensaverInput(showing: Boolean, onDismiss: () -> Unit): Modifier =
    if (showing) onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyUp) onDismiss()
        true
    } else this

/** The shared idle screen. The host supplies artwork loading and its preferred clock format. */
@Composable
fun GamingScreensaver(
    look: ScreensaverLook,
    slides: List<GamingScreensaverSlide>?,
    nowMillis: () -> Long,
    formatClock: (Long) -> String,
    onDismiss: () -> Unit,
    ground: Modifier = Modifier,
    artwork: @Composable (String, Modifier, onUnavailable: () -> Unit) -> Unit,
) {
    // Owns focus and input: any key or tap dismisses it. Without this
    // the shell's own key handler never runs, because entering this
    // branch leaves nothing in the tree focused and an unfocused
    // Compose tree receives no key events (confirmed on device: the
    // screensaver appeared and could not be dismissed).
    val focus = remember { FocusRequester() }
    var unavailable by remember(slides) { mutableStateOf(emptySet<String>()) }
    val available = remember(slides, unavailable) { slides?.filterNot { it.media in unavailable } }
    LaunchedEffect(look.content, available?.isNotEmpty()) {
        requestFocusWhenAttached(focus, "Screensaver")
    }
    val dismiss by rememberUpdatedState(onDismiss)
    val dismissModifier = Modifier
        .focusRequester(focus)
        .gamingScreensaverInput(showing = true) { dismiss() }
        .focusable()
        .pointerInput(Unit) { detectTapGestures { dismiss() } }
    // Dim: the whole screensaver drawn darker over black (a dark room, and less burn-in on an OLED panel).
    val shade = if (look.dim) DIM_ALPHA else 1f

    when (look.content) {
        ScreensaverContent.BLACK -> {
            Box(Modifier.fillMaxSize().background(Color.Black).then(dismissModifier))
            return
        }
        ScreensaverContent.CLOCK -> {
            Box(Modifier.fillMaxSize().background(Color.Black).then(dismissModifier)) {
                ScreensaverClock(nowMillis, formatClock, Modifier.alpha(shade))
            }
            return
        }
        else -> Unit
    }

    val screenshots = look.content == ScreensaverContent.SCREENSHOTS
    val withArt = available ?: run {
        // Still being looked up: a black screen, so the menu is gone at once.
        Box(Modifier.fillMaxSize().background(Color.Black).then(dismissModifier))
        return
    }
    if (withArt.isEmpty()) {
        // Nothing scraped yet: still dim the shell rather than leaving a
        // menu burning in, but say why it is empty instead of showing a
        // black rectangle that looks like a crash.
        Box(
            Modifier.fillMaxSize().then(ground).then(dismissModifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                when {
                    !slides.isNullOrEmpty() -> "Artwork couldn’t be loaded"
                    screenshots -> "No screenshots scraped yet"
                    else -> "Nothing scraped yet"
                },
                color = MenuTokens.Placeholder,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.alpha(shade),
            )
        }
        return
    }
    var index by remember(withArt) { mutableStateOf(withArt.indices.random()) }
    LaunchedEffect(withArt) {
        if (withArt.size < 2) return@LaunchedEffect
        while (true) {
            delay(SLIDE_SECONDS * 1000)
            // Random rather than sequential: a library browsed in order
            // would show the same opening run every single idle period.
            index = (index + (1 until withArt.size).random()) % withArt.size
        }
    }
    val slide = withArt[index.coerceIn(withArt.indices)]

    Box(Modifier.fillMaxSize().background(Color.Black).then(dismissModifier)) {
        Box(Modifier.fillMaxSize().alpha(shade).then(ground)) {
            Crossfade(targetState = slide, animationSpec = Motion.ambientFade(), label = "screensaver-slide") { shown ->
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    artwork(shown.media, Modifier.fillMaxSize().padding(32.dp).alpha(0.9f)) {
                        unavailable = unavailable + shown.media
                    }
                }
            }
            if (look.showName) {
                Column(
                    modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        slide.title,
                        color = MenuTokens.Value,
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = LocalShellWindow.current.edgePadding),
                    )
                }
            }
        }
    }
}

/**
 * The clock screensaver: the time, large, moved to a new spot each minute so no pixel holds the same light for long.
 */
@Composable
private fun ScreensaverClock(nowMillis: () -> Long, formatClock: (Long) -> String, modifier: Modifier) {
    var now by remember { mutableStateOf(nowMillis()) }
    var spot by remember { mutableStateOf(Alignment.Center) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(CLOCK_STEP_MS - nowMillis() % CLOCK_STEP_MS)
            now = nowMillis()
            spot = CLOCK_SPOTS.random()
        }
    }
    val time = remember(now) { formatClock(now) }
    Box(Modifier.fillMaxSize().padding(48.dp), contentAlignment = spot) {
        Text(time, color = MenuTokens.Value, style = MaterialTheme.typography.displayLarge, modifier = modifier)
    }
}

/** How dark Dim draws the screensaver. */
private const val DIM_ALPHA = 0.35f

private const val CLOCK_STEP_MS = 60_000L
private val CLOCK_SPOTS = listOf(
    Alignment.TopStart, Alignment.TopCenter, Alignment.TopEnd,
    Alignment.CenterStart, Alignment.Center, Alignment.CenterEnd,
    Alignment.BottomStart, Alignment.BottomCenter, Alignment.BottomEnd,
)
