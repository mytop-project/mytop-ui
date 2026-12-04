package dev.droidtop.library.settings

/**
 * How long the Gaming shell sits idle before its screensaver shows. The
 * one definition of the setting: the settings row writes it and the
 * shell's timer observes it.
 */
enum class ScreensaverMode(val label: String, val idleSeconds: Int) {
    OFF("Off", 0),
    AFTER_2("After 2 minutes", 120),
    AFTER_5("After 5 minutes", 300),
    AFTER_10("After 10 minutes", 600),
}

/** What the screensaver shows (mytop-project/tracker#726), as ES-DE offers a choice of slideshow. */
enum class ScreensaverContent(val label: String) {
    COVERS("Game covers"),
    SCREENSHOTS("Screenshots"),
    CLOCK("Clock"),
    BLACK("Black"),
}

/** The screensaver's whole look: what it shows, whether it is dimmed, and whether the game's name is under it. */
data class ScreensaverLook(
    val content: ScreensaverContent = ScreensaverContent.COVERS,
    val dim: Boolean = false,
    val showName: Boolean = true,
)
