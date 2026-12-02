package dev.droidtop.shell.gamepad.theme

import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import kotlin.test.Test
import kotlin.test.assertEquals

class EsDeSystemContextTest {
    @Test
    fun formatsSystemCountsAndCollectionCounts() {
        val system = EsDeSystemContext("PC", gameCount = 2, favoriteCount = 1, countsOnly = false)
        assertEquals("PC", system.text("fullname"))
        assertEquals("2 games (1 favorite)", system.text("gamecount"))
        assertEquals("2 games", system.copy(countsOnly = true).text("gamecount"))
        assertEquals("", system.copy(countsOnly = true).text("gamecountFavorites"))
    }

    @Test
    fun systemDataTakesPrecedenceOverGameMetadata() {
        val element = EsDeThemeElement(
            type = "text",
            key = "title",
            properties = mapOf(
                "systemdata" to EsDeThemeValue.Str("name"),
                "metadata" to EsDeThemeValue.Str("name"),
                "defaultValue" to EsDeThemeValue.Str("No game"),
            ),
        )
        val system = EsDeSystemContext("PC", gameCount = 1, favoriteCount = 0, countsOnly = false)
        assertEquals("PC", element.resolveThemeText("Doom", system))
        assertEquals("Doom", element.resolveThemeText("Doom", null))
        assertEquals("No game", element.resolveThemeText(null, null))
    }
}
