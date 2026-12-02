package dev.droidtop.lib.ui.format

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class GamingLibraryQueryTest {
    @Test
    fun foldsPunctuationAndCombiningMarksForSearch() {
        val search = GamingSearch("cafe & director", normalize = { it })
        assertTrue(search.matches("Café and Director’s Cut™"))
        assertFalse(search.matches("Café and the Publisher"))
    }

    @Test
    fun keepsMissingFactsLastInBothDirections() {
        data class Game(val title: String, val plays: Int?)
        val games = listOf(Game("Z", null), Game("C", 1), Game("B", 2), Game("A", 2), Game("Y", null))
        val title = compareBy<Game> { it.title }
        val plays = compareByDescending<Game> { it.plays }
        assertEquals(listOf("A", "B", "C", "Y", "Z"),
            games.sortedWith(gamingLibrarySort(title, plays) { it.plays != null }).map(Game::title))
        assertEquals(listOf("C", "A", "B", "Y", "Z"),
            games.sortedWith(gamingLibrarySort(title, plays.reversed()) { it.plays != null }).map(Game::title))
    }
}
