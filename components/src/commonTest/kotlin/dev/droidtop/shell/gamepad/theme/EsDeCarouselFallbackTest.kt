package dev.droidtop.shell.gamepad.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import dev.droidtop.notices.ColorMath
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class EsDeCarouselFallbackTest {
    @Test
    fun fallbackInkReadsOnBothShellAppearances() {
        for ((ground, ink) in listOf(
            Color(0xFF181D26) to Color(0xFFF2F5F9),
            Color(0xFFF2F5F9) to Color(0xFF181D26),
            Color(0xFF181D26) to Color.Black,
        )) {
            val colors = esDeCarouselBaseColors(null, ground, ink)
            assertEquals(ground, colors.plate)
            assertTrue(ColorMath.ratio(colors.ink.toArgb(), colors.plate.toArgb()) >= ColorMath.TEXT_FLOOR)
        }
    }

    @Test
    fun realThemeDefaultsAndExplicitColorsAreUntouched() {
        val element = EsDeThemeElement("carousel", "carousel_system", emptyMap())
        val result = esDeCarouselBaseColors(element, Color(0xFF181D26), Color.White)
        assertEquals(Color.Black, result.ink)
        assertEquals(Color(0xFF, 0xFF, 0xFF, 0xD8), result.plate)
        val declared = element.copy(properties = mapOf(
            "textColor" to EsDeThemeValue.Color(0x102030FF),
            "color" to EsDeThemeValue.Color(0x40506080),
        ))
        val explicit = esDeCarouselBaseColors(declared, Color.White, Color.Black)
        assertEquals(Color(0xFF102030), explicit.ink)
        assertEquals(Color(0x80405060), explicit.plate)
    }
}
