package dev.droidtop.library

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class LibraryEntryTest {
    private val entry = LibraryEntry(id = "a", title = "A", kind = LibraryEntryKind.WINE_PROFILE)

    @Test
    fun anEntryWithoutAMediaLayoutAnswersFromItsScrapedArt() {
        val scraped = entry.copy(heroUri = "hero.png", logoUri = "logo.png")
        val unused: (GameMediaLocator, List<String>) -> String? = { _, _ -> error("no layout to search") }
        assertEquals("logo.png", scraped.mediaForImageTypes(listOf("marquee", "fanart"), unused))
        assertNull(scraped.mediaForImageTypes(listOf("cover"), unused))
    }

    @Test
    fun anEntryWithAMediaLayoutAsksTheHost() {
        val locator = GameMediaLocator("/games", "pc", "a")
        val found = entry.copy(mediaLocator = locator).mediaForImageTypes(listOf("cover")) { asked, types ->
            "${asked.baseName}:${types.single()}"
        }
        assertEquals("a:cover", found)
    }

    @Test
    fun compatibilityRatingHasOneDecimal() {
        val reports = PcCompatibility(3.96f, 2, 0, hasBeenTried = true, reportedNotWorking = false)
        assertEquals("2 playable reports - 4.0/5", reports.summary())
    }
}
