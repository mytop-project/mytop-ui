package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.Box
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import dev.droidtop.shell.gamepad.pc.GamingGamePageFrame
import dev.droidtop.shell.gamepad.pc.GamingPageFact
import dev.droidtop.shell.gamepad.pc.GamingPageHero
import dev.droidtop.shell.gamepad.pc.GamingPrimaryAction
import dev.droidtop.shell.gamepad.pc.PageTab
import dev.droidtop.shell.gamepad.pc.StripFact
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals

/** Runs the actual common frame with the same cursor and artwork as the native game page. */
@OptIn(ExperimentalComposeUiApi::class, androidx.compose.ui.InternalComposeUiApi::class)
class ArtLedGamePageViewportRenderTest {
    @Test fun handheldArtworkSurvivesTallFactsAndControllerReturn() {
        val w = 640
        val h = 360
        var calls = 0
        val scene = ImageComposeScene(w, h, Density(1f, 1.3f)) {
            CompositionLocalProvider(LocalShellWindow provides ShellWindow(w,h,padPresent = true)) {
                MaterialTheme(typography = DroidtopTypography) {
                    GamingGamePageFrame<Unit>(
                        pageId = "fixture",
                        primaryAction = GamingPrimaryAction("Play", "Ready to start", true),
                        primaryShortcutAvailable = false,
                        favourite = false,
                        strip = listOf(
                            StripFact("Source", "Local game collection on the external drive"),
                            StripFact("Version", "0.9.5, version 0.9.6 is available for this game"),
                            StripFact("Size on disk", "15.4 GB"),
                            StripFact("Runs with", "Native game engine compatibility runtime", "The selected game requires this engine and its configured runtime"),
                        ),
                        rowsByTab = mapOf(PageTab.OVERVIEW to listOf(GamingPageFact<Unit>("Game description", tab = PageTab.OVERVIEW))),
                        doneLabel = "played", optionsHint = "Game options",
                        hero = {
                            GamingPageHero(title = "Synthetic Star Orchard", heroCandidates = listOf("art"), artLed = true) {
                                    _, _, _, _, modifier, _, _ -> Box(modifier) { Text("Artwork top marker") }
                            }
                        },
                        editMetadataRows = { emptyList() }, optionsRows = { emptyList() },
                        runWithRows = { emptyList() }, onPrimary = { calls++ }, onToggleFavorite = {},
                        onGameMenu = null, onBack = {}, focusLabel = "Art-led test",
                        declareHints = {}, anchorFor = { Modifier }, transientMenu = { _, _, _, _ -> },
                        editField = { _, _, _, _ -> }, artLed = true,
                    )
                }
            }
        }
        fun flatten(n: SemanticsNode): List<SemanticsNode> = listOf(n) + n.children.flatMap(::flatten)
        fun node(label: String): SemanticsNode = scene.semanticsOwners.flatMap { flatten(it.unmergedRootSemanticsNode) }
            .first { n -> n.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true }
        fun render() { repeat(65) { scene.render(System.nanoTime()).close(); Thread.sleep(12) } }
        fun press(key: Key) {
            assertTrue(scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyDown)), "Controller $key reaches the frame")
            scene.sendKeyEvent(KeyEvent(key, KeyEventType.KeyUp))
            render()
        }
        fun assertArtworkAndPlay() {
            val artwork = node("Artwork top marker").boundsInRoot
            assertTrue(artwork.width > 0f && artwork.height > 0f && artwork.top >= 0f, "Art remains visible, not clipped by the facts panel")
            val play = node("Play").boundsInRoot
            assertTrue(play.width > 0f && play.height > 0f && play.bottom <= h, "The selected action remains visible")
        }
        try {
            render()
            assertArtworkAndPlay()
            press(Key.ButtonA)
            assertEquals(1, calls)
            val play = node("Play")
            val click = generateSequence(play) { it.parent }.firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.OnClick)?.action }
            assertTrue(click != null && click())
            assertEquals(2, calls)
            press(Key.DirectionDown)
            press(Key.DirectionUp)
            assertArtworkAndPlay()
        } finally { scene.close() }
    }
}
