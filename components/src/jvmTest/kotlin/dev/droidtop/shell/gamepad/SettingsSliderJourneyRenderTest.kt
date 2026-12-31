package dev.droidtop.shell.gamepad

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.InternalComposeUiApi
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import dev.droidtop.lib.ui.contract.Answer
import dev.droidtop.lib.ui.tokens.defaultGamingPalette
import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.settings.CatalogGroup
import dev.droidtop.library.settings.CatalogScreen
import dev.droidtop.library.settings.DesktopCatalogContext
import dev.droidtop.library.settings.SliderItem
import dev.droidtop.shell.gamepad.host.GamingHost
import dev.droidtop.shell.gamepad.host.GamingLauncher
import dev.droidtop.shell.gamepad.host.GamingLibrary
import dev.droidtop.shell.gamepad.host.GamingPlayAction
import dev.droidtop.shell.gamepad.host.GamingPlayState
import dev.droidtop.shell.gamepad.input.PadModality
import kotlinx.coroutines.flow.MutableStateFlow
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * A slider setting through the real Settings route of the shared Gaming shell: stepped by a tap on its arrows in a
 * phone-width window at large text, and by Left and Right on a controller in a wide window, once per press, with the
 * new value drawn. Synthetic settings only.
 */
@OptIn(ExperimentalComposeUiApi::class, InternalComposeUiApi::class)
class SettingsSliderJourneyRenderTest {
    @Test fun phoneWidthTouchDark() = journey(360, 780, 1.3f, pad = false, light = false)
    @Test fun wideControllerLight() = journey(1280, 720, 1f, pad = true, light = true)

    private fun journey(w: Int, h: Int, fontScale: Float, pad: Boolean, light: Boolean) {
        val label = "${w}x$h at ${fontScale}x, ${if (pad) "controller" else "touch"}, ${if (light) "light" else "dark"}"
        var brightness = 60
        val changes = mutableListOf<Int>()
        val screen = CatalogScreen("settings", "Settings", groups = {
            listOf(CatalogGroup("display", "Display", listOf(
                SliderItem("brightness", "Screen brightness", min = 0, max = 100, current = brightness,
                    onChange = { _, next -> changes += next; brightness = next }),
            )))
        })
        val host = GamingHost(
            library = object : GamingLibrary {
                override val games = MutableStateFlow<List<LibraryEntry>?>(emptyList())
                override suspend fun rescan() = Answer.Ok()
                override suspend fun setFavorite(id: String, favorite: Boolean) = Answer.Ok()
                override suspend fun rename(id: String, name: String?) = Answer.Ok()
                override suspend fun forget(id: String) = Answer.Ok()
            },
            launcher = object : GamingLauncher {
                override val running = MutableStateFlow(emptySet<String>())
                override suspend fun playState(id: String) = GamingPlayState(GamingPlayAction.PLAY, false)
                override suspend fun launch(id: String) = Answer.Unavailable("Fixture")
                override suspend fun quit(id: String) = Answer.Unavailable("Fixture")
            },
            sections = listOf(GamingSection.HOME, GamingSection.SETTINGS),
            settingsCatalog = screen,
        )
        val renderer = BasicCatalogRendererHost(DesktopCatalogContext(System.getProperty("java.io.tmpdir")))
        val window = ShellWindow(w, h, padPresent = pad)
        val previousPalette = ComponentTheme.palette
        val previousFocus = PadModality.showsFocus
        val previousKeyboard = PadModality.keyboardActive
        val scene = ImageComposeScene(w, h, Density(1f, fontScale)) {
            CompositionLocalProvider(LocalCatalogRendererHost provides renderer) {
                GamingModeShell(host, window, palette = defaultGamingPalette(light), sectionAtStart = GamingSection.SETTINGS)
            }
        }
        fun flatten(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::flatten)
        fun nodes() = scene.semanticsOwners.flatMap { flatten(it.unmergedRootSemanticsNode) }
        fun texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { t -> t.text } }
        fun shows(value: Int) = texts().any { it == "$value" || it == "‹ $value ›" }
        fun described(d: String) = nodes().firstOrNull { n -> n.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(d) == true }
        var frame = 0L
        fun render() { repeat(45) { frame += 16_000_000L; scene.render(frame).close() } }
        fun key(k: Key) {
            val handled = scene.sendKeyEvent(KeyEvent(k, KeyEventType.KeyDown))
            scene.sendKeyEvent(KeyEvent(k, KeyEventType.KeyUp))
            render()
            assertTrue(handled, "$label: $k reaches Settings")
        }
        try {
            render()
            assertTrue(texts().any { it == "Screen brightness" }, "$label: the slider row is drawn (${texts()})")
            if (!pad) {
                PadModality.touched()
                render()
                val increase = described("Increase Screen brightness")
                val decrease = described("Decrease Screen brightness")
                assertTrue(increase != null && decrease != null, "$label: both arrows are drawn")
                for (arrow in listOf(increase!!, decrease!!)) {
                    val b = arrow.boundsInRoot
                    assertTrue(b.width >= window.minTouchTarget.value - 0.5f && b.right <= w + 0.5f && b.left >= 0f,
                        "$label: an arrow is a whole touch target on screen ($b)")
                }
                assertTrue(increase.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true, "$label: increase is tappable")
                render()
                assertEquals(listOf(61), changes, "$label: one tap steps once")
                assertTrue(shows(61), "$label: the new value is drawn (${texts()})")
                val decreaseNow = described("Decrease Screen brightness")!!
                assertTrue(decreaseNow.config.getOrNull(SemanticsActions.OnClick)?.action?.invoke() == true, "$label: decrease is tappable")
                render()
                assertEquals(listOf(61, 60), changes, "$label: the other arrow steps back")
                assertTrue(shows(60), "$label: the value is drawn back at 60")
            } else {
                PadModality.controllerDriving()
                key(Key.DirectionDown) // search entry -> the slider row
                key(Key.DirectionRight)
                assertEquals(listOf(61), changes, "$label: one Right press steps once")
                assertTrue(shows(61), "$label: the new value is drawn (${texts()})")
                key(Key.DirectionLeft)
                assertEquals(listOf(61, 60), changes, "$label: Left steps back")
                assertTrue(described("Increase Screen brightness") == null, "$label: a controller window has no touch arrows")
            }
        } finally {
            scene.close()
            ComponentTheme.palette = previousPalette
            if (previousKeyboard) PadModality.keyboardDriving() else PadModality.controllerDriving()
            if (!previousFocus) PadModality.touched()
        }
    }
}
