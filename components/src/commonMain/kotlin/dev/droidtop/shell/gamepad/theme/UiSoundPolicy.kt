package dev.droidtop.shell.gamepad.theme

import dev.droidtop.library.theme.EsDeTheme
import dev.droidtop.library.theme.EsDeThemeValue

/**
 * Real ES-DE navigation-sound names, transcribed verbatim from
 * `NavigationSounds::loadThemeNavigationSounds` (Sound.cpp:213-219, the
 * real local clone at /root/es-de-reference): systembrowse /
 * quicksysselect / select / back / scroll / favorite / launch -- exactly
 * seven, in this order (the C++ enum NavigationSoundsID indexes into a
 * vector filled in this exact sequence). A theme declares them as
 * `<sound name="systembrowse"><path>...</path></sound>` under the special
 * `all` view (THEMES.md "Navigation sounds" section -- the `all` view
 * exists ONLY for sounds, everything else uses system/gamelist), which
 * droidtop's parser already expands into both real views, so the same
 * `sound_<name>` element lands in "system" and "gamelist" alike.
 */
val ES_DE_NAVIGATION_SOUND_NAMES = listOf(
    "systembrowse", "quicksysselect", "select", "back", "scroll", "favorite", "launch",
)

/**
 * Pure, JVM-testable extraction of a parsed theme's navigation-sound
 * declarations: sound name -> resolved .wav path. Scans every view (the
 * parser has already expanded the theme's own `all` view into
 * system+gamelist, so either carries the full set; scanning all views is
 * the order-independent way to not care which). Unknown `<sound
 * name="...">` names are ignored -- real ES-DE only ever looks up the
 * seven real names above (Sound.cpp:213-219) and so does droidtop.
 * Playback adapters resolve file availability when they load the samples.
 */
fun navigationSoundPaths(theme: EsDeTheme?): Map<String, String> {
    if (theme == null) return emptyMap()
    val result = mutableMapOf<String, String>()
    for (view in theme.views.values) {
        for (element in view.elements.values) {
            if (element.type != "sound") continue
            val name = element.key.removePrefix("sound_")
            if (name !in ES_DE_NAVIGATION_SOUND_NAMES) continue
            val path = element.valueOrNull<EsDeThemeValue.Path>("path")?.resolved ?: continue
            result.putIfAbsent(name, path)
        }
    }
    return result
}

/**
 * The shell's interface-sound roles (docs/SPEC.md "Interface sounds", mytop-project/tracker#363 slice 10,
 * #211): Steam's cue vocabulary (a move, a press that went nowhere, a tab, a side menu opening and
 * closing, a modal showing and hiding, a toggle, a slider step, a page entered and left, a toast,
 * confirm, back, launch), restated as droidtop's own roles. Nothing of Valve's is used: each role
 * plays the active ES-DE theme's own sample where [themeName] names one of the seven navigation
 * sounds a theme can declare (ES-DE's NavigationSounds, Sound.cpp:213-219), else droidtop's bundled
 * set ([packFile], a CC0 pack once one is bundled), else nothing.
 *
 * [move] roles answer a direction: they are not played for a touch-driven move, as Steam plays no
 * sound for a pointer hover, and a held direction at an end does not bump again.
 */
enum class UiSound(val themeName: String?, val move: Boolean = false) {
    MOVE("scroll", move = true),
    BUMP(null, move = true),
    TAB("quicksysselect", move = true),
    SYSTEM("systembrowse", move = true),
    SLIDER("scroll", move = true),
    CONFIRM("select"),
    BACK("back"),
    LAUNCH("launch"),
    FAVORITE("favorite"),
    PANEL_OPEN("select"),
    PANEL_CLOSE("back"),
    PAGE_IN("select"),
    PAGE_OUT("back"),
    MODAL_SHOW(null),
    MODAL_HIDE(null),
    TOGGLE_ON("select"),
    TOGGLE_OFF("back"),
    TOAST(null),
    ;

    /** The bundled set's file stem for this role, under `assets/ui-sounds/` (`move.wav`, `panel_open.wav`). */
    val packFile: String get() = name.lowercase()
}

/** A fresh press at a menu edge bumps once; a held direction still cues each move. */
fun menuMoveSound(moved: Boolean, repeat: Boolean): UiSound? = when {
    moved -> UiSound.MOVE
    !repeat -> UiSound.BUMP
    else -> null
}

/** Where a role's sound comes from: the theme's sample, droidtop's bundled one, or nowhere. */
sealed interface UiSoundSource {
    data class Theme(val name: String) : UiSoundSource
    data class Pack(val file: String) : UiSoundSource
    data object None : UiSoundSource
}

/**
 * The theme overrides the bundled set, role by role (mytop-project/tracker#211): [themeSounds] are the
 * navigation sounds the active theme has bound, [packFiles] the bundled set's file stems. Pure.
 */
fun uiSoundSource(sound: UiSound, themeSounds: Set<String>, packFiles: Set<String>): UiSoundSource = when {
    sound.themeName != null && sound.themeName in themeSounds -> UiSoundSource.Theme(sound.themeName)
    sound.packFile in packFiles -> UiSoundSource.Pack(sound.packFile)
    else -> UiSoundSource.None
}

/**
 * At most one cue per [windowMs] (Steam's 50 ms): a burst of presses, or a move that also opens
 * something, makes one sound, not a clatter. The launch cue is never held back. Not thread-safe:
 * cues are played from the main thread.
 */
class CueThrottle(private val windowMs: Long = 50L) {
    private var lastMs = Long.MIN_VALUE / 2

    fun allow(sound: UiSound, nowMs: Long): Boolean {
        if (sound != UiSound.LAUNCH && nowMs - lastMs < windowMs) return false
        lastMs = nowMs
        return true
    }
}
