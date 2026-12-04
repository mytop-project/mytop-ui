package dev.droidtop.lib.ui.tokens

import dev.droidtop.notices.ColorMath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame
import kotlin.test.assertTrue

class GamingThemePaletteTest {
    @Test
    fun builtInPalettesFollowTheRequestedAppearance() {
        assertSame(ThemePalette.DEFAULT, defaultGamingPalette(light = false))
        val light = defaultGamingPalette(light = true)
        assertTrue(light.isLight)
        assertFalse(light.declared)
        assertReadable(light, ColorMath.TEXT_FLOOR)
    }

    @Test
    fun declaredPaletteKeepsResolvedAssetPathsAndFlattensTheOverlay() {
        val palette = buildGamingThemePalette(
            DeclaredGamingTheme(
                ground = ColorMath.BLACK,
                surface = 0x80202020.toInt(),
                texturePath = "tiles.png",
                bodyFont = "body.ttf",
                displayFont = "display.ttf",
            ),
        )
        assertEquals(0xFF101010.toInt(), palette.overlaySurface)
        assertEquals("tiles.png", palette.textureImagePath)
        assertEquals("body.ttf", palette.bodyFontPath)
        assertEquals("display.ttf", palette.displayFontPath)
        assertTrue(palette.declared)
        assertReadable(palette, ColorMath.TEXT_FLOOR)
    }

    @Test
    fun highContrastRaisesTextContrastOnTheBuiltInDarkPalette() {
        assertReadable(highContrastGamingPalette(ThemePalette.DEFAULT), HIGH_CONTRAST_FLOOR)
    }

    private fun assertReadable(palette: ThemePalette, floor: Double) {
        val surfaces = with(palette) { listOf(ground, overlaySurface, card, cardFocused, cardInset, hintBar) }
        val inks = with(palette) { listOf(onSurface, onSurfaceMuted, value, placeholder, sectionLabel, accent) }
        for (surface in surfaces) {
            for (ink in inks) {
                val ratio = ColorMath.ratio(ink, surface)
                assertTrue(ratio >= floor - 0.01, "Contrast ratio $ratio is below $floor")
            }
        }
    }
}
