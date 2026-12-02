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
