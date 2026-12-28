package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import dev.droidtop.library.settings.DesktopCatalogContext
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals

@OptIn(ExperimentalComposeUiApi::class)
class GameCompatibilityRenderTest {
    @Test fun handheldCatalogOpensEvidenceWithoutChangingRunner() = render(768, 432)
    @Test fun portraitCatalogOpensEvidenceWithoutChangingRunner() = render(360, 780)

    private fun render(width: Int, height: Int) {
        var loads = 0
        var lookups = 0
        val screen = gamingCompatibilityMenu("Synthetic game", {
            loads++
            listOf(GamingCompatibilityChoice("runner", "Synthetic player", GamingCompatibilityAvailability.INSTALLED,
                selected = true, platformEvidence = GamingCompatibilityEvidence("Supports this console system.", "https://source.example.invalid/")))
        }, "How it runs", lookupTitle = { lookups++; GamingTitleCompatibility("Synthetic title rating") })
        val host = BasicCatalogRendererHost(DesktopCatalogContext(System.getProperty("java.io.tmpdir")))
        val scene = ImageComposeScene(width, height, Density(1f, 1.1f)) {
            CompositionLocalProvider(LocalShellWindow provides ShellWindow(width,height,padPresent = true)) {
                MaterialTheme(colorScheme = darkColorScheme(primary=MenuTokens.Accent,onPrimary=MenuTokens.OnAccent,
                    background=MenuTokens.Ground,onBackground=MenuTokens.OnSurface,surface=MenuTokens.Card,
                    onSurface=MenuTokens.OnSurface,onSurfaceVariant=MenuTokens.OnSurfaceMuted),typography=DroidtopTypography) {
                    Surface(modifier=Modifier.fillMaxSize(),color=MenuTokens.Ground) {
                        CatalogNavigator(root=screen,onExit={},host=host)
                    }
                }
            }
        }
        fun flatten(n:SemanticsNode):List<SemanticsNode> = listOf(n) + n.children.flatMap(::flatten)
        fun render() {
            repeat(80) { scene.render(System.nanoTime()).close(); Thread.sleep(15) }
        }
        fun nodes() = scene.semanticsOwners.flatMap { flatten(it.unmergedRootSemanticsNode) }
        fun texts() = nodes().flatMap { it.config.getOrNull(SemanticsProperties.Text).orEmpty().map { t -> t.text } }
        try {
            render()
            assertTrue(loads > 0)
            assertEquals(0, lookups)
            assertTrue(texts().contains("Compatibility"))
            val runner = nodes().first { it.config.getOrNull(SemanticsProperties.Text)?.any { t -> t.text == "Synthetic player" } == true }
            assertTrue(runner.boundsInRoot.width > 0f)
            assertTrue(texts().any { "Installed" in it && "Selected" in it }, "Actual semantics: ${texts()}")
            val action = generateSequence(runner) { it.parent }.firstNotNullOfOrNull { it.config.getOrNull(SemanticsActions.OnClick)?.action }
            assertTrue(action != null && action())
            render()
            assertTrue(texts().any { "Supports this console system" in it })
            assertTrue(texts().any { "not this individual game" in it })
            assertEquals(0, lookups)
        } finally { scene.close() }
    }
}
