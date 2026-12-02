package dev.droidtop.shell.gamepad.theme

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOutCubic
import androidx.compose.animation.core.tween
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import dev.droidtop.library.theme.EsDeTransitionAnimation
import dev.droidtop.library.theme.EsDeViewTransition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.withTimeoutOrNull

/** Moves a retained frame and one live view together without mounting the old view again. */
class EsDeViewSlide {
    private val progress = Animatable(0f)
    private var outgoing by mutableStateOf<ImageBitmap?>(null)
    private var direction = 1f
    var running by mutableStateOf(false)
        private set

    suspend fun swap(towardsGamelist: Boolean, capture: suspend () -> ImageBitmap?, changeView: () -> Unit): Boolean {
        if (running) return false
        running = true
        try {
            val frame = capture()
            if (frame == null) {
                changeView()
                return false
            }
            progress.snapTo(0f)
            direction = if (towardsGamelist) 1f else -1f
            outgoing = frame
            changeView()
            withFrameNanos { }
            progress.animateTo(1f, tween(SLIDE_DURATION_MS, easing = EaseOutCubic))
            return true
        } finally {
            outgoing = null
            running = false
        }
    }

    fun Modifier.slideSurface(captureLayer: GraphicsLayer): Modifier = drawWithContent {
        captureLayer.record { this@drawWithContent.drawContent() }
        val frame = outgoing
        if (frame == null) {
            drawLayer(captureLayer)
        } else {
            val distance = direction * size.height
            val moved = progress.value * distance
            clipRect {
                translate(left = 0f, top = moved) { drawImage(frame) }
                translate(left = 0f, top = moved - distance) { drawLayer(captureLayer) }
            }
        }
    }
}

/** ES-DE route transitions for a host that keeps one live view mounted. */
class EsDeSingleViewTransition {
    val fade = EsDeViewFade()
    val slide = EsDeViewSlide()
    val running: Boolean get() = fade.running || slide.running

    suspend fun swap(
        animation: EsDeTransitionAnimation,
        transition: EsDeViewTransition,
        captureLayer: GraphicsLayer,
        changeView: () -> Unit,
        onFadedSwap: () -> Unit = {},
        onSlideComplete: () -> Unit = {},
        onCaptureError: (Exception) -> Unit = {},
    ) {
        if (running) return
        when (animation) {
            EsDeTransitionAnimation.INSTANT -> changeView()
            EsDeTransitionAnimation.FADE -> fade.swap {
                changeView()
                if (fade.opacity == 1f) onFadedSwap()
            }
            EsDeTransitionAnimation.SLIDE -> {
                val completed = slide.swap(
                    towardsGamelist = transition == EsDeViewTransition.SYSTEM_TO_GAMELIST,
                    capture = { captureFrame(captureLayer, onCaptureError) },
                    changeView = changeView,
                )
                if (completed) {
                    onSlideComplete()
                }
            }
        }
    }
}

private suspend fun captureFrame(layer: GraphicsLayer, onError: (Exception) -> Unit): ImageBitmap? {
    if (layer.size.width <= 0 || layer.size.height <= 0) return null
    return try {
        withTimeoutOrNull(500) { layer.toImageBitmap() }
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        onError(error)
        null
    }
}
