package dev.droidtop.shell.gamepad

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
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
import dev.droidtop.shell.gamepad.pc.*
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class, androidx.compose.ui.InternalComposeUiApi::class)
class GamePageEmptyCursorRenderTest {
    @Test fun disappearingLastFactReturnsCursorToTabs() {
        val available = mutableStateOf(true)
        val primaryFocus = mutableListOf<Boolean>()
        val scene = ImageComposeScene(960,720,Density(1f)) {
            CompositionLocalProvider(LocalShellWindow provides ShellWindow(960,720,padPresent = true)) {
                MaterialTheme(colorScheme=darkColorScheme(primary=MenuTokens.Accent,onPrimary=MenuTokens.OnAccent,
                    background=MenuTokens.Ground,onBackground=MenuTokens.OnSurface,surface=MenuTokens.Card,
                    onSurface=MenuTokens.OnSurface,onSurfaceVariant=MenuTokens.OnSurfaceMuted),typography=DroidtopTypography) {
                    Surface(modifier=Modifier.fillMaxSize(), color=MenuTokens.Ground) {
                        GamingGamePageFrame<Unit>(pageId="synthetic", primaryAction=GamingPrimaryAction("Play", "Ready to start", true),
                            primaryShortcutAvailable=false, favourite=false, strip=emptyList(),
                            rowsByTab=mapOf(PageTab.OVERVIEW to if(available.value) listOf(GamingPageFact<Unit>("Remove the last fact",
                                tab=PageTab.OVERVIEW, stableId="last", onActivate={available.value=false})) else emptyList()),
                            doneLabel="game", optionsHint="Game options", hero={}, editMetadataRows=null, optionsRows={emptyList()},
                            runWithRows=null,onPrimary={},onToggleFavorite={},onGameMenu=null,onBack={},focusLabel="Fixture game",
                            declareHints={},anchorFor={Modifier},transientMenu={_,_,_,_->},editField={_,_,_,_->},
                            onPrimaryFocus={primaryFocus.add(it)})
                    }
                }
            }
        }
        fun flatten(n:SemanticsNode):List<SemanticsNode> = listOf(n)+n.children.flatMap(::flatten)
        fun render() { repeat(65){scene.render(System.nanoTime()).close();Thread.sleep(12)} }
        try {
            render()
            assertEquals(true,primaryFocus.last())
            val node=scene.semanticsOwners.flatMap{flatten(it.unmergedRootSemanticsNode)}.first{
                it.config.getOrNull(SemanticsProperties.Text)?.any{t->t.text=="Remove the last fact"}==true}
            val click=generateSequence(node){it.parent}.firstNotNullOfOrNull{it.config.getOrNull(SemanticsActions.OnClick)?.action}
            assertTrue(click!=null&&click())
            render()
            assertEquals(false,available.value)
            assertEquals(false,primaryFocus.last())
            val handled=scene.sendKeyEvent(KeyEvent(Key.DirectionUp, KeyEventType.KeyDown))
            scene.sendKeyEvent(KeyEvent(Key.DirectionUp, KeyEventType.KeyUp))
            assertTrue(handled,"Actual controller Up reaches the game-page owner")
            render()
            assertEquals(true,primaryFocus.last(),"After the last content row disappears, one Up returns from tabs to Play, not from a phantom row")
        } finally {scene.close()}
    }
}
