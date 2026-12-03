package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Dp
import dev.droidtop.library.theme.EsDeSystemSlide
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeTransitionAnimation
import dev.droidtop.library.theme.EsDeViewTransition
import dev.droidtop.library.theme.boolOrNull
import dev.droidtop.shell.gamepad.requestFocusWhenAttached

/** The system browser's layer order. Window-owned elements are always drawn last. */
@Composable
fun EsDeSystemViewPasses(
    underPrimary: @Composable () -> Unit = {},
    draw: @Composable (EsDeViewLayer) -> Unit,
) {
    draw(EsDeViewLayer.BELOW_PRIMARY)
    underPrimary()
    draw(EsDeViewLayer.PRIMARY)
    draw(EsDeViewLayer.ABOVE_PRIMARY)
    draw(EsDeViewLayer.WINDOW)
}

/** Draws the ES-DE system browser. Hosts provide data and decoded artwork for each layer. */
@Composable
fun <Layer> EsDeSystemBrowser(
    primary: EsDeThemeElement,
    items: List<EsDePrimaryEntry>,
    focusedIndex: Int,
    animation: EsDeTransitionAnimation,
    fontFamily: FontFamily?,
    onFocus: (Int) -> Unit,
    image: @Composable (EsDePrimaryImage) -> Unit,
    layers: (Int, EsDeViewLayer) -> List<Layer>,
    element: (Layer) -> EsDeThemeElement,
    drawLayers: @Composable (Int, List<Layer>, Dp, Dp, Modifier) -> Unit,
    drawWindow: @Composable (List<Layer>, Dp, Dp) -> Unit,
    canPlaceInitialFocus: Boolean = true,
    onInitialFocus: (Int) -> Unit = {},
) {
    if (items.isEmpty()) return
    val focus = remember { FocusRequester() }
    var initialFocusPlaced by remember { mutableStateOf(false) }
    val selected = focusedIndex.coerceIn(items.indices)
    val motion = rememberEsDeSystemBrowserMotion(selected, selected, animation, items.size)
    val fade = motion.fade
    val camera = motion.camera
    val cameraMoving by remember(camera) { derivedStateOf { EsDeSystemSlide.animating(camera.floatValue) } }
    val slide = motion.sliding
    val splitStationary = slide && cameraMoving
    val horizontal = esDeSystemSlideHorizontal(primary)
    val fadeAbovePrimary = primary.boolOrNull("fadeAbovePrimary") == true
    val slideContext = EsDeTransitionContext(
        EsDeViewTransition.SYSTEM_TO_SYSTEM, animation,
        running = splitStationary, outgoing = false, displacement = 0f,
    )
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds()) {
        val width = maxWidth
        val height = maxHeight
        val drawPass: @Composable (EsDeViewLayer) -> Unit = { pass ->
            val drawSystem: @Composable (Int, Boolean, () -> Float) -> Unit = { index, stationaryPass, displacement ->
                val source = layers(index, pass)
                val visible = if (splitStationary) remember(source, stationaryPass) {
                    source.filter { (element(it).motionIn(slideContext) == EsDeLayerMotion.STATIONARY) == stationaryPass }
                } else source
                if (visible.isNotEmpty()) {
                    val movement = if (slide && !stationaryPass) {
                        Modifier.esDeSystemSlideSlot(horizontal, displacement)
                    } else Modifier
                    val modifier = if (pass == EsDeViewLayer.ABOVE_PRIMARY && fadeAbovePrimary) {
                        movement.graphicsLayer { alpha = 1f - fade.opacity.value }
                    } else movement
                    drawLayers(index, visible, width, height, modifier)
                }
            }
            if (slide) {
                EsDeSystemLayer(camera, items.size) { index, displacement -> drawSystem(index, false, displacement) }
                if (splitStationary) drawSystem(selected, true) { 0f }
            } else {
                drawSystem(fade.elementIndex.coerceIn(items.indices), false) { 0f }
            }
        }
        EsDeSystemViewPasses(underPrimary = {
            if (animation == EsDeTransitionAnimation.FADE) {
                Box(Modifier.fillMaxSize().graphicsLayer { alpha = fade.opacity.value }.background(Color.Black))
            }
        }) { pass ->
            when (pass) {
                EsDeViewLayer.PRIMARY -> EsDePrimaryList(
                    element = primary,
                    items = items,
                    firstItemFocus = focus,
                    modifier = Modifier.esDePrimaryBounds(primary, width, height),
                    screenWidth = width,
                    screenHeight = height,
                    initialFocusIndex = selected,
                    fontFamily = fontFamily,
                    onFocusedIndexChanged = { index ->
                        camera.onEsDeSystemFocused(primary.type, index)
                        onFocus(index)
                    },
                    onCamOffsetChanged = { camera.floatValue = it },
                    image = image,
                )
                EsDeViewLayer.WINDOW ->
                    drawWindow(layers(fade.elementIndex.coerceIn(items.indices), pass), width, height)
                else -> drawPass(pass)
            }
        }
        LaunchedEffect(canPlaceInitialFocus) {
            if (canPlaceInitialFocus && !initialFocusPlaced &&
                requestFocusWhenAttached(focus, "Themed system list")
            ) {
                initialFocusPlaced = true
                onInitialFocus(selected)
            }
        }
    }
}
