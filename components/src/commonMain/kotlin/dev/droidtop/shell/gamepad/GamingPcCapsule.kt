package dev.droidtop.shell.gamepad.pc

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.droidtop.lib.ui.format.ValueFormat
import dev.droidtop.shell.gamepad.Corners
import dev.droidtop.shell.gamepad.LocalShellWindow
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.focusRise
import dev.droidtop.shell.gamepad.focusZoom
import dev.droidtop.shell.gamepad.labelCase
import dev.droidtop.shell.gamepad.rememberFocusLift
import dev.droidtop.shell.gamepad.selectionFrame
import dev.droidtop.shell.gamepad.shine

/**
 * Steam's library capsule is 600x900, a 2:3 portrait, and every shelf and
 * grid in Steam Big Picture and on the Deck is built from it; box art
 * scraped for a PC game is the same shape. One shape for every capsule the
 * PC Games tab draws (docs/SPEC.md 7i).
 */
const val CAPSULE_ASPECT = 2f / 3f

/**
 * How many capsules wide the hero card is: Steam's featured card on Home is
 * about 3.2 portrait capsules wide at the same height, so the game you most
 * likely want is the biggest thing on the screen and the row keeps one
 * baseline.
 */
const val HERO_CAPSULES_WIDE = 3.2f

/**
 * The hero card's shape: [HERO_CAPSULES_WIDE] capsules at a capsule's
 * height, a little wider than 2:1. Landscape art (16:9) fills it with a
 * thin band cropped top and bottom, as Steam's featured card does.
 */
const val HERO_ASPECT = CAPSULE_ASPECT * HERO_CAPSULES_WIDE

/** A hero card as wide as [HERO_CAPSULES_WIDE] capsules. */
fun heroWidth(capsuleWidth: Dp): Dp = capsuleWidth * (HERO_ASPECT / CAPSULE_ASPECT)

/**
 * How wide a capsule is, on every shelf and in every grid: Steam's three
 * window tiers (measured, docs/SPEC.md 7i), so a window up to 853dp wide
 * shows 110dp capsules (about six across on the console's 768dp window, a
 * phone held upright three), a mid window 134dp and a wide one 172dp. The
 * grid packs whole capsules of this width with the shelf's own gap; it never
 * stretches them.
 */
@Composable
fun capsuleWidth(size: CardSize = CardSize.STANDARD): Dp = capsuleWidthFor(LocalShellWindow.current.widthDp.toFloat(), size)

/** [capsuleWidth] for a window [widthDp] wide, at the person's [size]. Pure. */
fun capsuleWidthFor(widthDp: Float, size: CardSize = CardSize.STANDARD): Dp {
    val tier = when {
        widthDp <= CAPSULE_TIER_NARROW_MAX_DP -> 110f
        widthDp < CAPSULE_TIER_WIDE_MIN_DP -> 134f
        else -> 172f
    }
    return kotlin.math.round(tier * size.scale).dp
}

/**
 * How big the games' capsules are (List options > Card size, docs/SPEC.md 7i; DroidDeck's library Display menu,
 * mytop-project/tracker#363): a step on the window's tier width, so smaller fits more games on a screen and larger shows
 * more of each one's art.
 */
enum class CardSize(val label: String, val scale: Float) {
    SMALLEST("Smallest", 0.75f),
    SMALL("Small", 0.875f),
    STANDARD("Standard", 1f),
    LARGE("Large", 1.2f),
    LARGEST("Largest", 1.45f),
    ;

    fun next(): CardSize = entries[(ordinal + 1) % entries.size]
}

/** The window widths where Steam's capsule tiers change. */
const val CAPSULE_TIER_NARROW_MAX_DP = 853f
const val CAPSULE_TIER_WIDE_MIN_DP = 1280f

@Composable
fun GamingPcCapsule(
    id: String,
    title: String,
    kindLabel: String,
    favorite: Boolean,
    art: String?,
    boxOverBlur: String?,
    caption: String,
    selected: Boolean,
    ring: Boolean,
    width: Dp,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier,
    hero: Boolean,
    aspect: Float,
    nameUnder: Boolean,
    onSelectedBounds: ((LayoutCoordinates) -> Unit)?,
    capsuleArt: @Composable BoxScope.(String, String, Boolean, () -> Unit) -> Unit,
    softArt: @Composable (String) -> Unit,
    portraitArt: @Composable (String, Modifier) -> Unit,
    badges: @Composable BoxScope.() -> Unit,
    alternateArt: String? = null,
    heroFacts: String? = null,
) {
    val tap by rememberUpdatedState(onTap)
    val longPress by rememberUpdatedState(onLongPress)
    val shape = Corners.Tile
    val lift = rememberFocusLift(ring)
    var failedArt by remember(id, art, alternateArt) { mutableStateOf(emptySet<String>()) }
    val activeArt = art?.takeUnless { it in failedArt } ?: alternateArt?.takeUnless { it in failedArt }
    Column(
        modifier = modifier
            .width(width)
            // Expose the same selection as the art frame; no extra focus stop or click route.
            .semantics { this.selected = selected }
            .pointerInput(id) {
                detectTapGestures(onTap = { tap() }, onLongPress = { longPress() })
            },
        verticalArrangement = Arrangement.spacedBy(Space.Xs),
    ) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            // The capsule under the cursor says where it is, so its page can grow out of it
            // (PageFlood.kt); only that one, so a scroll costs the others nothing.
            .then(
                if (selected && onSelectedBounds != null) {
                    Modifier.onGloballyPositioned(onSelectedBounds)
                } else {
                    Modifier
                },
            )
            // The card rises and its art grows inside its edge (focusZoom): that growth is the cursor, with no ring
            // (the owner, 2026-10-31: "The game image grows a bit, which is enough of an indicator").
            .focusRise(lift, shape)
            .selectionFrame(
                selected,
                shape,
                rest = MenuTokens.Card,
                restOutline = MenuTokens.CardOutline,
                // Opaque, as at rest: the selection's translucent fill let the raised card's own shadow show through
                // a card with no art, as a dark band round a lighter box (UI review, mytop-project/tracker#954 item 2).
                selectedFill = MenuTokens.CardFocused,
                art = true,
            )
            .focusZoom(lift, shape, wide = hero)
            .shine(ring),
    ) {
        if (activeArt != null) {
            capsuleArt(activeArt, title, !hero) { failedArt = failedArt + activeArt }
        } else if (hero && boxOverBlur != null && boxOverBlur !in failedArt) {
            // Only portrait art: it is never stretched across a landscape
            // card. It sits whole at its own shape beside the title, over a
            // soft, darkened copy of itself that fills the card (DroidDeck's
            // GameHero, ui/FrontEndGames.kt at 9310d19), never a flat slab.
            softArt(boxOverBlur)
            Box(
                Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0f to MenuTokens.Ground.copy(alpha = 0.92f),
                            0.55f to MenuTokens.Ground.copy(alpha = 0.6f),
                            1f to Color.Transparent,
                        ),
                    ),
            )
            Row(
                modifier = Modifier.fillMaxSize().padding(Space.Sm),
                horizontalArrangement = Arrangement.spacedBy(Space.Lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                portraitArt(boxOverBlur, Modifier.fillMaxHeight().aspectRatio(CAPSULE_ASPECT).clip(Corners.Tile))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.Hair)) {
                    Text(
                        kindLabel.labelCase(),
                        color = MenuTokens.Accent,
                        style = TypeRole.eyebrow,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    // Breaks between run-together words, never inside one (mytop-project/tracker#942).
                    val heroName = rememberCardTitle(title, max = 3)
                    Text(
                        heroName.text,
                        modifier = Modifier.semantics { heading() },
                        color = MenuTokens.OnSurface,
                        style = TypeRole.heroTitle,
                        maxLines = heroName.lines,
                        softWrap = heroName.softWrap,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        } else {
            // No art: the plate carries the name, as the Deck does for
            // a non-Steam shortcut with no artwork. Never a made-up
            // cover (design language, 2026-09-17). Centred, not on the
            // bottom edge: a shelf low on the screen shows its cards cut
            // off by the footer until it is scrolled to, and a name on
            // the bottom edge left those plates looking empty; the bottom
            // corner marks (source, copies) also sat on its second line
            // (console, build 1397, mytop-project/tracker#273).
            Column(
                modifier = Modifier.fillMaxSize().padding(Space.Md),
                verticalArrangement = Arrangement.Center,
            ) {
                // The plate's name breaks between run-together words, never inside one: "RP BetaRunner" read "RP",
                // "BetaRunn", "er" on Home (rig, AVD dev.3365, mytop-project/tracker#942).
                val plateName = rememberCardTitle(title, max = 3)
                Text(
                    plateName.text,
                    modifier = if (hero) Modifier.semantics { heading() } else Modifier,
                    color = MenuTokens.OnSurface,
                    style = TypeRole.rowTitle,
                    maxLines = plateName.lines,
                    softWrap = plateName.softWrap,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    kindLabel,
                    color = MenuTokens.OnSurfaceMuted,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (favorite) {
            Text(
                "★",
                color = MenuTokens.Favourite,
                style = TypeRole.rowTitle,
                modifier = Modifier.align(Alignment.TopEnd).padding(Space.Sm),
            )
        }
        badges()
    }
    if (!hero && nameUnder && activeArt != null) {
        // The owner, 2026-10-17: "A toggle for 'show name under image'" for PC games, "which currently ONLY
        // display the icon". Two lines held for every card, so a row of capsules keeps one height.
        val name = rememberCardTitle(title)
        Text(
            // Breaks between run-together words, never inside one (mytop-project/tracker#942).
            name.text,
            color = if (selected) MenuTokens.OnSurface else MenuTokens.Value,
            // Body size, not the supporting role's: read from across the room on a handheld.
            style = MaterialTheme.typography.bodyMedium,
            minLines = 2,
            maxLines = 2,
            // One word with nowhere to break ends with an ellipsis on one line, the second line kept for the row's height.
            softWrap = name.softWrap,
            overflow = TextOverflow.Ellipsis,
        )
    }
    if (hero) {
        GamingGameContext(
            title = title,
            facts = listOfNotNull(caption.takeIf { it.isNotBlank() }, heroFacts?.takeIf { it.isNotBlank() })
                .distinct().joinToString(" · "),
            focused = selected,
            modifier = Modifier.fillMaxWidth(),
            compact = true,
            // Successful wide art carries no text, so the context line names the game. Both fallback plates
            // (portrait-only and no art) already show the title above, so the context shows facts only.
            showTitle = activeArt != null,
        )
    }
    }
}

/** The top-left status mark on a game capsule. */
@Composable
fun BoxScope.GamingCapsuleStatusBadge(
    label: String,
    fill: Color,
    ink: Color,
    glyph: @Composable (Modifier) -> Unit,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .align(Alignment.TopStart)
            .padding(Space.Sm)
            .background(fill, Corners.Pill)
            .border(1.dp, ink.copy(alpha = 0.3f), Corners.Pill)
            .padding(horizontal = Space.Sm, vertical = Space.Hair)
            .semantics { contentDescription = label },
    ) {
        glyph(Modifier.size(14.dp))
    }
}

fun isWideArt(width: Float, height: Float): Boolean =
    width > 0f && height > 0f && width > height * 1.1f

/** Fits wide artwork over a darkened background copy so the sides stay visible. */
@Composable
fun BoxScope.GamingCapsuleArtwork(
    wide: Boolean,
    backgroundArt: @Composable () -> Unit,
    foregroundArt: @Composable (ContentScale) -> Unit,
) {
    if (wide) {
        backgroundArt()
        Box(Modifier.matchParentSize().background(MenuTokens.Scrim.copy(alpha = 0.45f)))
    }
    foregroundArt(if (wide) ContentScale.Fit else ContentScale.Crop)
}

/** Play history shown below a Home hero capsule. */
fun gamingHeroCaption(now: Long, lastPlayed: Long?, playtimeSeconds: Long): String {
    val last = lastPlayed?.let { "Played ${ValueFormat.daysAgo(now, it)}" }
    val time = playtimeSeconds.takeIf { it > 0 }?.let { ValueFormat.duration(it) }
    return listOfNotNull(last, time).joinToString(" · ").ifEmpty { "Not played yet" }
}
