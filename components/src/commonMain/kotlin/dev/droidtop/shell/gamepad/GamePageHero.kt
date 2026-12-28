package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.TypeRole

/** Draws the game page title and artwork using the host image loader. */
@Composable
fun <Art : Any> GamingPageHero(
    title: String,
    heroCandidates: List<Art> = emptyList(),
    cover: Art? = null,
    logo: Art? = null,
    statuses: List<GamingPageStatus> = emptyList(),
    artLed: Boolean = false,
    artwork: @Composable (Art, String?, ContentScale, Alignment, Modifier, ((Float) -> Unit)?, () -> Unit) -> Unit,
) {
    val window = LocalShellWindow.current
    val spaciousTitle = artLed && !window.compact
    var unavailable by remember(title, heroCandidates, cover, logo) { mutableStateOf(emptySet<Art>()) }
    val hero = heroCandidates.firstOrNull { it !in unavailable }
    val usableLogo = logo?.takeUnless { it in unavailable }
    // Hero art too small to fill the band without being blown up is drawn whole on the right instead (#254).
    var heroNarrow by remember(hero) { mutableStateOf(false) }
    // Only portrait art, or hero art too narrow for the band: it takes its own shape at the right and the name keeps
    // to the width left of it, wrapping, rather than running under the art with only the gradient between
    // (mytop-project/tracker#666).
    val coverArt = cover?.takeIf { hero == null && it !in unavailable }
    val sideHero = hero.takeIf { heroNarrow }
    val visual = hero != null || coverArt != null
    val height = gamingGameHeroHeight(window.heightDp, window.portrait, visual, artLed)
    // With no art at all the band keeps its full height on a plain plate and the name stands where the logo goes, as
    // Steam's page does (owner, 2026-11-05, mytop-project/tracker#666).
    Box(modifier = Modifier.fillMaxWidth().height(height.dp).background(MenuTokens.Card)) {
        if (hero != null && !heroNarrow) {
            artwork(
                hero,
                null,
                ContentScale.Crop,
                Alignment.Center,
                Modifier.fillMaxSize(),
                { width -> if (isNarrowHeroArt(width)) heroNarrow = true },
                { unavailable = unavailable + hero },
            )
        }
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, MenuTokens.Ground))),
        )
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = window.edgePadding),
            horizontalArrangement = Arrangement.spacedBy(Space.Lg),
        ) {
            val titleContent: @Composable () -> Unit = {
                if (usableLogo != null) {
                    artwork(
                        usableLogo,
                        title,
                        ContentScale.Fit,
                        Alignment.CenterStart,
                        Modifier.height(gamingGameLogoHeight(height, artLed).dp).widthIn(max = 360.dp).semantics { heading() },
                        null,
                        { unavailable = unavailable + usableLogo },
                    )
                } else {
                    Text(
                        title,
                        modifier = Modifier.semantics { heading() },
                        color = MenuTokens.OnSurface,
                        // The full hero title role crowds out words in the narrow content beside artwork.
                        // Use the existing screen-title role there and let the title wrap one more line.
                        style = if (spaciousTitle) TypeRole.heroTitle else TypeRole.screenTitle,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = if (spaciousTitle) 2 else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (statuses.isNotEmpty()) GamingPageStatusRow(statuses, Modifier.padding(top = Space.Sm), showReadiness = artLed)
            }
            if (artLed) {
                Box(Modifier.weight(1f).align(Alignment.Bottom)) {
                    // A title-width palette plate, not a full-width slab over the hero's art.
                    Column(
                        Modifier.widthIn(max = (window.widthDp * 0.65f).dp)
                            .background(
                                Brush.horizontalGradient(listOf(MenuTokens.Ground, MenuTokens.Card)),
                                dev.droidtop.shell.gamepad.Corners.Tile,
                            ).padding(Space.Sm),
                    ) { titleContent() }
                }
            } else {
                Column(Modifier.weight(1f).align(Alignment.Bottom).padding(vertical = Space.Md)) { titleContent() }
            }
            if (coverArt != null) {
                artwork(
                    coverArt,
                    null,
                    ContentScale.Fit,
                    Alignment.CenterEnd,
                    Modifier.fillMaxHeight()
                        .padding(vertical = Space.Sm)
                        .aspectRatio(COVER_ASPECT, matchHeightConstraintsFirst = true),
                    null,
                    { unavailable = unavailable + coverArt },
                )
            } else if (sideHero != null) {
                artwork(
                    sideHero,
                    null,
                    ContentScale.Fit,
                    Alignment.CenterEnd,
                    Modifier.fillMaxHeight()
                        .then(
                            // Art-led only: the non-weighted side art is measured before the weighted title, so an
                            // unbounded wide request would take the whole row and leave the title and readiness 0x0.
                            // Cap it to a fraction of the content width; ContentScale.Fit still draws it whole.
                            if (artLed) {
                                val available = (window.widthDp.toFloat() - 2 * window.edgePadding.value - Space.Lg.value)
                                     .coerceAtLeast(0f)
                                Modifier.widthIn(max = (available * 0.4f).dp)
                            } else {
                                Modifier
                            },
                        )
                        .padding(vertical = Space.Sm),
                    null,
                    { unavailable = unavailable + sideHero },
                )
            }
        }
    }
}

/** A cover's shape, width over height: the 2:3 of a box cover and of Steam's library capsule. */
private const val COVER_ASPECT = 2f / 3f

/** The narrowest hero art the page's band crops to fill, in pixels; narrower art is drawn whole (#254). */
private const val HERO_MIN_WIDTH_PX = 320

/** Whether hero art this many pixels wide would be blown up to fill the band. Pure. */
fun isNarrowHeroArt(widthPx: Float): Boolean = widthPx > 0f && widthPx < HERO_MIN_WIDTH_PX
