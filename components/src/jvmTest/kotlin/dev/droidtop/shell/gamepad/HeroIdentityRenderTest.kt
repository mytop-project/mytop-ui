package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.pc.GamingPcCapsule
import dev.droidtop.shell.gamepad.pc.HERO_ASPECT
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class HeroIdentityRenderTest {
    @Test fun noArt()=render("no-art",null,null,false)
    @Test fun portraitFallback()=render("portrait",null,"synthetic-portrait",false)
    @Test fun wideArt()=render("wide","synthetic-wide","synthetic-portrait",false)
    @Test fun failedWideArt()=render("failed-wide","synthetic-wide","synthetic-portrait",true)

    private fun render(case:String,wide:String?,portrait:String?,fail:Boolean) {
        val title="Synthetic Atlas"
        val scene=ImageComposeScene(960,540,Density(1f)) {
            CompositionLocalProvider(LocalShellWindow provides ShellWindow(960,540,padPresent=true)) {
                MaterialTheme(colorScheme=darkColorScheme(primary=MenuTokens.Accent,onPrimary=MenuTokens.OnAccent,
                    background=MenuTokens.Ground,onBackground=MenuTokens.OnSurface,surface=MenuTokens.Card,
                    onSurface=MenuTokens.OnSurface,onSurfaceVariant=MenuTokens.OnSurfaceMuted),typography=DroidtopTypography) {
                    Surface(modifier=Modifier.fillMaxSize(),color=MenuTokens.Ground) {
                        Box {
                            GamingPcCapsule(id="synthetic",title=title,kindLabel="PC game",favorite=false,
                                art=wide,boxOverBlur=portrait,caption="Not played yet",selected=true,ring=true,
                                width=428.dp,onTap={},onLongPress={},modifier=Modifier,hero=true,aspect=HERO_ASPECT,
                                nameUnder=false,onSelectedBounds=null,
                                capsuleArt={_,_,_,failed->
                                    if(fail) LaunchedEffect(Unit){failed()}
                                    Box(Modifier.fillMaxSize().background(MenuTokens.Accent))
                                },softArt={Box(Modifier.fillMaxSize().background(MenuTokens.CardFocused))},
                                portraitArt={_,m->Box(m.background(MenuTokens.Accent))},badges={},heroFacts="Installed")
                        }
                    }
                }
            }
        }
        fun flatten(n:SemanticsNode):List<SemanticsNode> = listOf(n)+n.children.flatMap(::flatten)
        try {
            repeat(45){scene.render(System.nanoTime()).close();Thread.sleep(15)}
            scene.render(System.nanoTime()).close()
            val nodes=scene.semanticsOwners.flatMap{flatten(it.unmergedRootSemanticsNode)}
            val titleNodes=nodes.filter{n->n.config.getOrNull(SemanticsProperties.Text)?.any{it.text==title}==true}
            val facts=nodes.flatMap{it.config.getOrNull(SemanticsProperties.Text).orEmpty().map{it.text}}
            assertEquals(1,titleNodes.size,"$case visible title appears once")
            assertEquals(1,titleNodes.count{it.config.contains(SemanticsProperties.Heading)},"$case title is accessible as one heading")
            assertTrue(facts.any{it.contains("Not played yet")&&it.contains("Installed")})
            assertTrue(nodes.any{it.config.getOrNull(SemanticsProperties.Selected)==true})
        } finally {scene.close()}
    }
}
