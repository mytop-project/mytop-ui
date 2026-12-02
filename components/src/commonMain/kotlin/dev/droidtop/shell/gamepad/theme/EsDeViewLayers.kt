package dev.droidtop.shell.gamepad.theme

import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import dev.droidtop.library.theme.EsDeThemeView
import dev.droidtop.library.theme.esDeScopeAllows

/** The three element types that can be a view's primary component (PrimaryComponent.h). */
private val ES_DE_PRIMARY_TYPES = setOf("carousel", "grid", "textlist")

/**
 * The passes ES-DE's system view draws in, for a caller that has to move
 * them independently. Every other view draws in one pass, [ALL].
 *
 *  * [BELOW_PRIMARY] and [ABOVE_PRIMARY] are the element layer, split on
 *    the primary component's own zIndex (SystemView.cpp:196-208, the two
 *    `renderElements` calls around `mPrimary->render`, and the two
 *    branches at :1695 and :1720). These are the parts that travel with
 *    their system.
 *  * [PRIMARY] is the primary component itself, which never moves with
 *    them (SystemView.cpp:204).
 *  * [WINDOW] is the clock, the status bar and the help bar. ES-DE parses
 *    those per system like everything else but does NOT put them in
 *    `elements.children` (SystemView.cpp:758-774): it hands the CURSOR's
 *    copies to the Window (:255, :958), which draws them over the whole
 *    screen. So they are drawn once, from the focused system, and no
 *    slide touches them.
 */
enum class EsDeViewLayer { ALL, BELOW_PRIMARY, PRIMARY, ABOVE_PRIMARY, WINDOW }

/** The three element types ES-DE hands to the Window rather than rendering in the view. */
private val ES_DE_WINDOW_TYPES = setOf("clock", "systemstatus", "helpsystem")

/**
 * Real per-element-type DEFAULT zIndex. ES-DE does not default every
 * element to zero: each view builds its components and calls
 * `setDefaultZIndex` with a value that depends on the element TYPE, then
 * `zIndex` in the theme overrides it (GuiComponent.h:153,
 * CarouselComponent.h:1337 `mZIndex = mDefaultZIndex`). The values are
 * ES-DE's own, identical in both views:
 * image/video 30 (GamelistView.cpp:220, :232, :244; SystemView.cpp:632,
 * :640), animation 35 (GamelistView.cpp:257, :265; SystemView.cpp:653,
 * :661), badges 35 (GamelistView.cpp:286), text/datetime 40
 * (GamelistView.cpp:330, :346; SystemView.cpp:697, :708, :711, :731,
 * :741), gamelistinfo/rating 45 (GamelistView.cpp:355, :362;
 * SystemView.cpp:750) and the primary component -- carousel, grid or
 * textlist -- 50 (GamelistView.cpp:176, :193, :209, :403;
 * SystemView.cpp:596, :819).
 *
 * These defaults matter: decaffe's gamelist metadata labels (`playtime2`,
 * `publisher2`, `developer2`, `genre2`, `players2`, `release2`, `rating`)
 * declare no `zIndex`, and at 40/45 they land above the same view's
 * `back`/`back2` (1), `backart3` (2) and `gamedisplay` (3) art, which do
 * declare one. A default of 0 would hide them all behind that art.
 */
internal fun defaultZIndexOf(type: String): Float = when (type) {
    "image", "video" -> 30f
    "animation", "badges" -> 35f
    "text", "datetime" -> 40f
    "gamelistinfo", "rating" -> 45f
    "carousel", "grid", "textlist" -> 50f
    else -> 0f
}

fun zIndexOf(element: EsDeThemeElement): Float =
    element.valueOrNull<EsDeThemeValue.FloatValue>("zIndex")?.value ?: defaultZIndexOf(element.type)

/** Plans the visible draw passes and the primary layer's fade behavior. */
class EsDeViewLayers(view: EsDeThemeView) {
    val primary = view.elements.values.firstOrNull { it.type in ES_DE_PRIMARY_TYPES }
    val primaryZIndex = primary?.let(::zIndexOf) ?: defaultZIndexOf("carousel")
    val fadeAbovePrimary = primary?.valueOrNull<EsDeThemeValue.Bool>("fadeAbovePrimary")?.value ?: false

    private val ordered = view.elements.values
        .filter { it.valueOrNull<EsDeThemeValue.Bool>("visible")?.value != false }
        .sortedBy(::zIndexOf)

    fun windowElements(menuOpen: Boolean): List<EsDeThemeElement> =
        elements(EsDeViewLayer.WINDOW).filter { esDeScopeAllows(it, menuOpen) }

    fun elements(layer: EsDeViewLayer): List<EsDeThemeElement> {
        if (layer == EsDeViewLayer.ALL) return ordered
        return ordered.filter { element ->
            val windowLevel = element.type in ES_DE_WINDOW_TYPES
            when (layer) {
                EsDeViewLayer.ALL -> true
                EsDeViewLayer.WINDOW -> windowLevel
                EsDeViewLayer.PRIMARY -> element === primary
                EsDeViewLayer.BELOW_PRIMARY -> !windowLevel && element !== primary && zIndexOf(element) <= primaryZIndex
                EsDeViewLayer.ABOVE_PRIMARY -> !windowLevel && element !== primary && zIndexOf(element) > primaryZIndex
            }
        }
    }
}
