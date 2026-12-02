package dev.droidtop.library.settings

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
