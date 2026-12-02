package dev.droidtop.shell.gamepad.pc

import dev.droidtop.shell.gamepad.labelCase

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOff
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.Upgrade
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import dev.droidtop.library.GameNaming
import dev.droidtop.library.GameUpdates
import dev.droidtop.library.LibraryEntry
import dev.droidtop.pluginhost.PluginJobsCenter
import dev.droidtop.library.kindLine
import dev.droidtop.shell.gamepad.Corners
import dev.droidtop.shell.gamepad.FloodOrigin
import dev.droidtop.shell.gamepad.MenuTokens
import dev.droidtop.shell.gamepad.ShellProgressBar
import dev.droidtop.shell.gamepad.Space
import dev.droidtop.shell.gamepad.StatusChip
import dev.droidtop.shell.gamepad.TypeRole
import dev.droidtop.shell.gamepad.input.PadModality

/**
 * The one fact a capsule's top-left corner carries, from state already on
 * the entry and the live download map (no per-card lookup): a download
 * running or stopped, an update, a store game that is not installed, a
 * folder that went missing, or a store game that is installed. Null for the
 * rest (a folder game on this device needs no badge).
 */
internal enum class CapsuleStatus { DOWNLOADING, WAITING, PAUSED, FAILED, UPDATE, NOT_INSTALLED, MISSING, INSTALLED, WISHLIST }

/** The [CapsuleStatus] of [entry]; pure, and built on the same [storeStageOf] the primary button reads. */
internal fun capsuleStatusOf(entry: LibraryEntry, download: PluginJobsCenter.Entry?): CapsuleStatus? {
    if (entry.missing) return CapsuleStatus.MISSING
    return when (storeStageOf(entry, download)) {
        StoreStage.DOWNLOADING -> CapsuleStatus.DOWNLOADING
        StoreStage.WAITING -> CapsuleStatus.WAITING
        StoreStage.PAUSED -> CapsuleStatus.PAUSED
        StoreStage.FAILED -> CapsuleStatus.FAILED
        StoreStage.UPDATE -> CapsuleStatus.UPDATE
        StoreStage.INSTALL -> CapsuleStatus.NOT_INSTALLED
        StoreStage.WISHLIST -> CapsuleStatus.WISHLIST
        // A folder game whose update source names a newer version.
        null -> when {
            entry.availableUpdate != null -> CapsuleStatus.UPDATE
            entry.isStoreRow() -> CapsuleStatus.INSTALLED
            else -> null
        }
    }
}

/**
 * One game as the PC Games tab draws it: its box art, or the same plate
 * with its name when it has none. Nothing is drawn over the art but the
 * corner badges (owner, 2026-10-01: "I don't like the grid and weird
 * backing"): the art is the name, and the focused game's name and facts
 * are said once, in the tab's one line ([focusLine]), not on every card.
 * The corners: top-left the game's state ([CapsuleStatus]), top-right a
 * favourite, bottom-left the store it is from, bottom-right how many
 * folders or copies it stands for; a running download also draws a thin
 * progress bar along the bottom edge.
 *
 * The capsule is not a focus target. The tab moves ONE selection through
 * its one `onPad` handler (docs/SPEC.md 6e) and tells each capsule whether
 * it is the selected one; a finger moves that same selection by tapping,
 * and a second tap on the selected capsule is the pad's A. Long-press is
 * the touch route to Y (the game's page), the convention every card in
 * this shell follows.
 *
 * The focus look is Steam's (docs/SPEC.md "Gaming motion and focus"): the
 * capsule lifts ([focusRise]; its art grows inside its edge, [focusZoom]) and a sheen crosses it once as the cursor
 * arrives. No ring: the growth is the cursor (the owner, 2026-10-31).
 *
 * [badge], set on the shelves, says what the game is (PC, Retro, App,
 * Engine) and its store or system in words at the bottom-left (it replaces
 * the store letter).
 *
 * [hero] draws the game as a landscape card (docs/SPEC.md 7i, "Home art"):
 * its hero art, or, when only portrait art exists, that art whole beside
 * the title over a soft, darkened copy of itself, and under it the name
 * and one small label of when it was last played ([heroCaption]). The
 * caller gives it a [heroWidth].
 */
@Composable
internal fun PcCapsule(
    entry: LibraryEntry,
    selected: Boolean,
    width: Dp,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
    download: PluginJobsCenter.Entry? = null,
    parts: Int = 1,
    hero: Boolean = false,
    // The art's shape; a hero card widening or narrowing passes its width over the capsules' height on the way.
    aspect: Float = if (hero) HERO_ASPECT else CAPSULE_ASPECT,
    badge: KindBadge? = null,
    // The name under the art (PC Games' "Show names under images", docs/SPEC.md 7i, mytop-project/tracker#578). A card
    // with no art carries its name on its plate whatever this says; a hero card has its own name under it.
    nameUnder: Boolean = false,
) {
    val heroArt = if (hero) entry.heroArt() else null
    val view = androidx.compose.ui.platform.LocalView.current
    GamingPcCapsule(
        id = entry.id,
        title = GameNaming.displayName(entry.title),
        kindLabel = entry.kindLine(),
        favorite = entry.favorite,
        art = if (heroArt != null) heroArt.landscape else entry.artworkUri,
        boxOverBlur = heroArt?.boxOverBlur,
        caption = if (hero) heroCaption(entry, System.currentTimeMillis()) else "",
        selected = selected,
        ring = selected && PadModality.showsFocus,
        width = width,
        onTap = onTap,
        onLongPress = onLongPress,
        modifier = modifier,
        hero = hero,
        aspect = aspect,
        nameUnder = nameUnder,
        onSelectedBounds = { FloodOrigin.trackCapsule(entry.id, it, view) },
        capsuleArt = { art, title, wholeIfWide, onError -> CapsuleArt(art, title, wholeIfWide, onError) },
        softArt = { SoftArt(it) },
        portraitArt = { uri, imageModifier ->
            AsyncImage(model = uri, contentDescription = null, contentScale = ContentScale.Fit, modifier = imageModifier)
        },
        badges = {
            CapsuleStatusBadge(entry, download)
            CapsuleCorners(entry, download, parts, badge)
        },
    )
}

/**
 * A capsule's art. Box art fills the capsule. Wide art in a portrait
 * capsule ([wholeIfWide]) -- a Retro game's screenshot, a header image -- is
 * shown whole over a soft, darkened copy of itself instead of losing its
 * sides to the crop (DroidDeck's CoverImage, ui/FrontEndArt.kt at 9310d19).
 * The soft copy is a small decode scaled up, not a blur (docs/SPEC.md 7i,
 * "no live blur"), and is only requested once the art has turned out wide.
 */
@Composable
private fun BoxScope.CapsuleArt(art: String, title: String, wholeIfWide: Boolean, onError: () -> Unit) {
    var wide by remember(art) { mutableStateOf(false) }
    GamingCapsuleArtwork(wide, backgroundArt = { SoftArt(art) }) { scale ->
        AsyncImage(
            model = art,
            contentDescription = title,
            contentScale = scale,
            modifier = Modifier.fillMaxSize(),
            onError = { onError() },
            onSuccess = { state ->
                val size = state.painter.intrinsicSize
                if (wholeIfWide && isWideArt(size.width, size.height)) wide = true
            },
        )
    }
}

/** A soft copy of [art] filling its box: a tiny decode scaled up, so it is soft by construction. */
@Composable
private fun SoftArt(art: String) {
    val context = LocalContext.current
    AsyncImage(
        model = remember(art) {
            ImageRequest.Builder(context).data(art).size(coil3.size.Size(SOFT_ART_WIDTH_PX, SOFT_ART_HEIGHT_PX)).build()
        },
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
    )
}

/** The soft copy's decode size. */
private const val SOFT_ART_WIDTH_PX = 24
private const val SOFT_ART_HEIGHT_PX = 36

/** What [status] is called: the badge's words for TalkBack and the focus line. Pure. */
internal fun capsuleStatusWord(status: CapsuleStatus): String = when (status) {
    CapsuleStatus.UPDATE -> "Update"
    CapsuleStatus.DOWNLOADING -> "Downloading"
    CapsuleStatus.WAITING -> "Waiting"
    CapsuleStatus.PAUSED -> "Paused"
    CapsuleStatus.FAILED -> "Failed"
    CapsuleStatus.NOT_INSTALLED -> "Not installed"
    CapsuleStatus.WISHLIST -> "Wishlist"
    CapsuleStatus.MISSING -> "Missing"
    CapsuleStatus.INSTALLED -> "Installed"
}

/**
 * The top-left badge: the game's [CapsuleStatus] as a glyph on a chip that stays legible over any art (show, then say:
 * mytop-project/tracker#738; the owner: "visual indicators instead of words whenever possible"). Each state has its own
 * shape, so its tone is never the only signal, and its word ([capsuleStatusWord]) is the badge's accessible label. How
 * far a download is, is the bar along the capsule's foot; the badge names the state and never counts (#643).
 */
@Composable
internal fun BoxScope.CapsuleStatusBadge(entry: LibraryEntry, download: PluginJobsCenter.Entry? = null) {
    val status = capsuleStatusOf(entry, download) ?: return
    val (glyph, fill, ink) = when (status) {
        CapsuleStatus.UPDATE -> Triple(Icons.Outlined.Upgrade, MenuTokens.Affirmative, MenuTokens.OnSelected)
        CapsuleStatus.DOWNLOADING -> Triple(Icons.Outlined.Download, MenuTokens.Selected, MenuTokens.OnSelected)
        CapsuleStatus.WAITING -> Triple(Icons.Outlined.HourglassTop, MenuTokens.Scrim, MenuTokens.OnSurface)
        CapsuleStatus.PAUSED -> Triple(Icons.Outlined.Pause, MenuTokens.Scrim, MenuTokens.OnSurface)
        CapsuleStatus.FAILED -> Triple(Icons.Outlined.ErrorOutline, MenuTokens.Scrim, MenuTokens.NoticeDanger)
        CapsuleStatus.NOT_INSTALLED -> Triple(Icons.Outlined.CloudDownload, MenuTokens.Scrim, MenuTokens.OnSurface)
        CapsuleStatus.WISHLIST -> Triple(Icons.Outlined.BookmarkBorder, MenuTokens.Scrim, MenuTokens.OnSurface)
        CapsuleStatus.MISSING -> Triple(Icons.Outlined.FolderOff, MenuTokens.Scrim, MenuTokens.NoticeDanger)
        CapsuleStatus.INSTALLED -> Triple(Icons.Outlined.Check, MenuTokens.Scrim, MenuTokens.Affirmative)
    }
    GamingCapsuleStatusBadge(capsuleStatusWord(status), fill, ink) { modifier ->
        androidx.compose.material3.Icon(glyph, contentDescription = null, tint = ink, modifier = modifier)
    }
}

/**
 * The bottom corners and the progress bar: what the game is and where it is
 * from ([badge], [kindBadgeOf]; no store's artwork, no letter), a small
 * generic glyph when it is shared with you or left your library
 * ([ownershipGlyph]; never words, docs/SPEC.md 7i "Badges"), how many copies
 * it stands for when more than one, and a thin bar while a download runs.
 */
@Composable
private fun BoxScope.CapsuleCorners(entry: LibraryEntry, download: PluginJobsCenter.Entry?, parts: Int, badge: KindBadge?) {
    if (badge != null) KindMark(badge, Modifier.align(Alignment.BottomStart))
    val glyph = ownershipGlyph(entry)
    val copies = if (parts > 1) "\u00d7$parts" else null
    listOfNotNull(glyph, copies).joinToString(" ").takeIf { it.isNotEmpty() }?.let {
        CapsuleChip(it, MenuTokens.OnSurface, MenuTokens.Scrim, Modifier.align(Alignment.BottomEnd))
    }
    // The shell's one progress bar, the same a download's row in the Downloads place draws, moving as the job stands.
    download?.takeIf { !it.done }?.let {
        ShellProgressBar(
            it.fraction() ?: -1f,
            Modifier.align(Alignment.BottomStart).fillMaxWidth(),
            dev.droidtop.library.integrations.PluginJobsScreen.lookOf(it),
        )
    }
}

/**
 * The kind badge as a capsule chip (the look of [CapsuleChip]): the kind in
 * bold, then its store or system quieter, in small capitals. It draws the
 * longest of the badge's [KindBadge.forms] that fits the card, measured, so
 * a long engine or system name drops the kind word, then the name, rather
 * than being cut mid-word.
 */
@Composable
private fun KindMark(badge: KindBadge, modifier: Modifier) {
    val muted = MenuTokens.OnSurfaceMuted
    val style = TypeRole.eyebrow
    val measurer = rememberTextMeasurer()
    val lines = remember(badge, muted) {
        badge.forms.map { (kind, detail) ->
            buildAnnotatedString {
                kind?.let { withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(it.labelCase()) } }
                if (kind != null && detail != null) withStyle(SpanStyle(color = muted)) { append(" · ") }
                detail?.let { withStyle(SpanStyle(color = if (kind != null) muted else Color.Unspecified)) { append(it.labelCase()) } }
            }
        }
    }
    BoxWithConstraints(modifier) {
        // The chip's own room: the card's width less its margin, its border and its inner padding on both sides.
        val chrome = with(LocalDensity.current) { (Space.Sm * 4 + 2.dp).roundToPx() }
        val room = if (constraints.hasBoundedWidth) constraints.maxWidth - chrome else Int.MAX_VALUE
        val text = remember(lines, room, style) {
            lines.firstOrNull { measurer.measure(it, style, maxLines = 1, softWrap = false).size.width <= room } ?: lines.last()
        }
        Text(
            text,
            color = MenuTokens.OnSurface,
            style = style,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .padding(Space.Sm)
                .background(MenuTokens.Scrim, Corners.Pill)
                .border(1.dp, MenuTokens.OnSurface.copy(alpha = 0.3f), Corners.Pill)
                .padding(horizontal = Space.Sm, vertical = Space.Hair),
        )
    }
}

/**
 * The generic glyph a capsule carries for a store row that is not simply the
 * person's: shared with them by another account, or gone from their library.
 * Null for the rest. Pure, one look at the row's holding.
 */
internal fun ownershipGlyph(entry: LibraryEntry): String? = when (dev.droidtop.library.originLabel(entry, 1).mark) {
    dev.droidtop.library.OwnershipMark.SHARED -> SHARED_GLYPH
    dev.droidtop.library.OwnershipMark.LEFT -> LEFT_GLYPH
    null -> null
}

internal const val SHARED_GLYPH = "\u21c4"
internal const val LEFT_GLYPH = "\u2298"

/** A chip in a capsule's corner: the shell's one [StatusChip], kept clear of the corner. */
@Composable
private fun CapsuleChip(text: String, ink: Color, fill: Color, modifier: Modifier) {
    StatusChip(text, ink, fill, modifier.padding(Space.Sm))
}

/**
 * The one line that names the focused game and its facts, drawn once under
 * the capsules instead of on every card (docs/SPEC.md 7i): title, where it
 * came from in full ("Steam · Shared with you", "GOG · via Heroic", "Folder:
 * Games", [originLabel]), state, version, size. Pure, for the tests.
 */
internal fun focusLine(
    entry: LibraryEntry,
    play: PcPlayState?,
    parts: Int,
    roots: List<String> = emptyList(),
    via: String? = null,
): String = buildList {
    add(GameNaming.displayName(entry.title))
    add(dev.droidtop.library.originLabel(entry, 1, roots = roots, via = via).full)
    play?.takeIf { it.store != null }?.let { add(if (it.progress != null) "${it.verb} ${(it.progress * 100).toInt()}%" else it.verb) }
    entry.pcInfo?.installedVersion?.let { add(it) }
    // The version-management fact a shelf or the grid owes the focused game:
    // a version a source knows of that this device does not have (docs/SPEC.md 7g).
    entry.availableUpdate?.let { add(GameUpdates.line(it)) }
    entry.pcInfo?.sizeBytes?.takeIf { it > 0 }?.let { add(dev.droidtop.lib.ui.format.ValueFormat.size(it)) }
    if (parts > 1) add("$parts copies")
}.joinToString(" · ")
