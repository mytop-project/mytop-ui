package dev.droidtop.shell.gamepad.pc

/** Sizes the visual header so the first screen leaves room for the real primary action. */
fun gamingGameHeroHeight(windowHeight: Int, portrait: Boolean, hasArt: Boolean, artLed: Boolean): Float {
    val h = windowHeight.coerceAtLeast(1).toFloat()
    if (!artLed) return h * if (portrait) 0.30f else 0.46f
    val fraction = if (!hasArt) 0.22f else if (portrait) 0.28f else 0.36f
    // Keep enough height for a title and status, without consuming small split-screen viewports.
    return (h * fraction).coerceAtLeast(minOf(124f, h * 0.46f))
}

fun gamingGameLogoHeight(heroHeight: Float, artLed: Boolean): Float =
    if (!artLed) 96f else (heroHeight * 0.40f).coerceIn(32f, 92f)

/** True only for a real finite byte-progress fraction; indeterminate work has no percentage. */
fun gamingGameProgress(progress: Float?): Float? = progress?.takeIf { it.isFinite() && it in 0f..1f }
