package dev.droidtop.shell.gamepad

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.pc.*
import kotlin.test.Test
import kotlin.test.assertTrue
import kotlin.test.assertEquals

@OptIn(ExperimentalComposeUiApi::class)
class DetailHeroBoundsRenderTest {
    @Test fun portraitNarrowArtwork()=render(360,780,1.3f,"narrow",null)
    @Test fun portraitCoverArtwork()=render(360,780,1.3f,null,"cover")
    @Test fun handheldNarrowArtwork()=render(768,432,1.3f,"narrow",null)
    @Test fun portraitNoArtwork()=render(360,780,1.3f,null,null)
    private fun render(w:Int,h:Int,font:Float,hero:String?,cover:String?) {
        val title="Synthetic Star Orchard"
        val status="Ready to play"
        val pressed=mutableListOf<PageButton>()
        val scene=ImageComposeScene(w,h,Density(1f,font)) {
            CompositionLocalProvider(LocalShellWindow provides ShellWindow(w,h,padPresent=true)) {
                MaterialTheme(colorScheme=darkColorScheme(primary=MenuTokens.Accent,onPrimary=MenuTokens.OnAccent,
                    background=MenuTokens.Ground,onBackground=MenuTokens.OnSurface,surface=MenuTokens.Card,
                    onSurface=MenuTokens.OnSurface,onSurfaceVariant=MenuTokens.OnSurfaceMuted),typography=DroidtopTypography) {
                    Surface(modifier=Modifier.fillMaxSize(),color=MenuTokens.Ground) {
                        Column {
                            GamingPageHero(title=title,heroCandidates=listOfNotNull(hero),cover=cover,artLed=true,
                                statuses=listOf(GamingPageStatus(status,PageStatusTone.GOOD) {_,_->})) {art,_,_,_,m,onWidth,_ ->
                                // Simulate a valid very small landscape image's measured decoder width, then an
                                // intrinsic wide art request. The actual shared layout owns the width constraint.
                                if(art=="narrow"&&onWidth!=null) LaunchedEffect(Unit){onWidth(200f)}
                                Box(m.width(400.dp).background(MenuTokens.Accent)
                                    .semantics {contentDescription="Synthetic side artwork"})
                            }
                            GamingPageActionBand(
                                primaryAction=GamingPrimaryAction("Play","Ready to start",true),
                                favourite=false,buttons=pageButtons(false,false),selectedButton=PageButton.PRIMARY,
                                strip=listOf(StripFact("Size","1 GB")),portrait=w<h,onPress={pressed.add(it)},artLed=true)
                        }
                    }
                }
            }
        }
        fun flatten(n:SemanticsNode):List<SemanticsNode> = listOf(n)+n.children.flatMap(::flatten)
        try {
            repeat(60){scene.render(System.nanoTime()).close();Thread.sleep(15)}
            scene.render(System.nanoTime()).close()
            val nodes=scene.semanticsOwners.flatMap{flatten(it.unmergedRootSemanticsNode)}
            val titles=nodes.filter{n->n.config.getOrNull(SemanticsProperties.Text)?.any{it.text==title}==true}
            val statuses=nodes.filter{n->n.config.getOrNull(SemanticsProperties.ContentDescription)?.contains(status)==true}
            val arts=nodes.filter{n->n.config.getOrNull(SemanticsProperties.ContentDescription)?.contains("Synthetic side artwork")==true}
            assertEquals(1,titles.size);assertEquals(1,statuses.size)
            assertTrue(titles.single().config.contains(SemanticsProperties.Heading))
            val titleRect=titles.single().boundsInRoot; val statusRect=statuses.single().boundsInRoot
            assertTrue(titleRect.width >= if(w<500) 130f else 220f,"title has useful width")
            assertTrue(statusRect.width>=100f,"readiness stays visible")
            if(artPresent(hero,cover)) {
                val artRect=arts.single().boundsInRoot
                assertTrue(titleRect.right<=artRect.left+1f,"title stays separate from the side art")
                assertTrue(artRect.width>0f,"side art remains visible")
            }
            val play=nodes.single{it.config.getOrNull(SemanticsProperties.Text)?.any{t->t.text=="Play"}==true}
            val invoke=play.config.getOrNull(SemanticsActions.OnClick)?.action
            assertTrue(invoke!=null && invoke())
            assertEquals(listOf(PageButton.PRIMARY),pressed)
        } finally {scene.close()}
    }
    private fun artPresent(hero:String?,cover:String?)=hero!=null||cover!=null
}
