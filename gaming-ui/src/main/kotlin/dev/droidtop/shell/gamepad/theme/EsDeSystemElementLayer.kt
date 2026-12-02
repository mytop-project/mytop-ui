package dev.droidtop.shell.gamepad.theme

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.Modifier
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.theme.EsDeThemeView

/**
 * Everything one system contributes to the system view's element layer:
 * its own parsed theme (a theme is parsed per system, with that system's
 * `${system.*}` variables substituted -- see `ThemeAssets.loadActiveTheme`)
 * and the two pieces of state its elements bind to.
 */
data class EsDeSystemSlot(
    val view: EsDeThemeView,
    val entries: List<LibraryEntry>,
    val systemContext: EsDeSystemContext,
)

@Composable
fun EsDeSystemElementLayer(
    layer: EsDeViewLayer,
    camOffset: State<Float>,
    systemCount: Int,
    slideHorizontal: Boolean,
    backgroundDimmed: Boolean,
    transition: EsDeTransitionContext?,
    slot: @Composable (Int) -> EsDeSystemSlot?,
) {
    EsDeSystemLayer(camOffset, systemCount) { index, displacement ->
        val system = slot(index)
        if (system != null) {
            EsDeThemedView(
                view = system.view,
                items = emptyList(),
                firstItemFocus = null,
                modifier = Modifier.fillMaxSize(),
                focusedSystemEntries = system.entries,
                systemContext = system.systemContext,
                backgroundDimmed = backgroundDimmed,
                transition = transition,
                layer = layer,
                slide = displacement,
                slideHorizontal = slideHorizontal,
            )
        }
    }
}
