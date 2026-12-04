package dev.droidtop.shell.gamepad.theme

/** Format of animation declared by an ES-DE theme. Decoding is supplied by each host. */
enum class EsDeAnimationKind { GIF, APNG, LOTTIE, UNSUPPORTED }

fun esDeAnimationKind(path: String): EsDeAnimationKind {
    // Extension of the FILENAME, not of the whole path -- a dot in a
    // parent directory name must not read as an extension.
    val extension = path.substringAfterLast('/').substringAfterLast('\\').substringAfterLast('.', missingDelimiterValue = "").lowercase()
    return when (extension) {
        "gif" -> EsDeAnimationKind.GIF
        "png", "apng" -> EsDeAnimationKind.APNG
        "json" -> EsDeAnimationKind.LOTTIE
        else -> EsDeAnimationKind.UNSUPPORTED
    }
}
