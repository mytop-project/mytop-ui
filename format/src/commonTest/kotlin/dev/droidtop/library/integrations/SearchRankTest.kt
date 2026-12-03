package dev.droidtop.library.integrations

import kotlin.test.Test
import kotlin.test.assertEquals

class SearchRankTest {
    @Test
    fun ranksExactPrefixWordAndSubstringMatches() {
        assertEquals(SearchRank.EXACT, SearchRank.score("Sonic", "sonic"))
        assertEquals(SearchRank.PREFIX, SearchRank.score("Sonic Mania", "sonic"))
        assertEquals(SearchRank.WORD, SearchRank.score("Super Sonic Racing", "sonic"))
        assertEquals(SearchRank.WORD, SearchRank.score("Mega Man X", "man x"))
        assertEquals(SearchRank.CONTAINS, SearchRank.score("Ultrasonic", "sonic"))
        assertEquals(SearchRank.OTHER, SearchRank.score("Tetris", "sonic"))
    }
}
