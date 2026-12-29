package dev.droidtop.shell.gamepad.pc

import dev.droidtop.library.LibraryEntry
import dev.droidtop.library.LibraryEntryKind
import dev.droidtop.library.PcInfo
import dev.droidtop.library.stores.StoreHolding
import dev.droidtop.shell.gamepad.query.OwnershipOptions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class HomeGameShelvesTest {
    private fun game(
        id: String,
        lastPlayed: Long? = null,
        plays: Int = 0,
        added: Long = 0,
        hidden: Boolean = false,
        title: String = id,
        favorite: Boolean = false,
        holding: StoreHolding? = null,
    ) = LibraryEntry(
        id = id, title = title, kind = LibraryEntryKind.WINE_PROFILE, lastPlayedEpochMs = lastPlayed,
        playCount = plays, firstSeenEpochMs = added, hidden = hidden, favorite = favorite,
        pcInfo = holding?.let { PcInfo(storeId = "steam:$id", installed = true, holding = it) },
    )

    private fun numbered(count: Int): List<LibraryEntry> =
        (1..count).map { game("g" + it.toString().padStart(2, '0')) }

    @Test
    fun playedGamesLeadAndMostPlayedNeedsTwo() {
        val shelves = gamingHomeShelves(
            listOf(game("old", lastPlayed = 10, plays = 5), game("new", lastPlayed = 20, plays = 3), game("never", added = 30)),
            emptyList(),
            now = 100,
        )
        assertEquals(listOf("Recent games", "Most played"), shelves.map { it.title })
        assertEquals(listOf("new", "old"), shelves[0].games.map { it.id })
        assertEquals(listOf("old", "new"), shelves[1].games.map { it.id })
    }

    @Test
    fun withNothingPlayedTheNewestAdditionsShowAndHiddenGamesNever() {
        val shelves = gamingHomeShelves(
            listOf(game("a", added = 1), game("b", added = 2), game("secret", added = 3, hidden = true)),
            emptyList(),
            now = 100,
        )
        assertEquals(listOf("b", "a"), shelves.single().games.map { it.id })
    }

    @Test
    fun aPopulatedHomeWithNoRankedShelfFallsBackToYourLibraryByName() {
        val library = listOf(game("b"), game("A"), game("c"))
        val shelf = gamingHomeShelves(library, emptyList(), now = 100).single()
        assertEquals(SHELF_LIBRARY, shelf.id)
        assertEquals("Your library", shelf.title)
        assertEquals(listOf("A", "b", "c"), shelf.games.map { it.id })
        assertEquals(3, shelf.total)
        assertEquals(shelf, gamingHomeShelves(library.reversed(), emptyList(), now = 100).single())
    }

    @Test
    fun homeFallbackBreaksEqualNamesByIdWhateverTheInputOrder() {
        val library = listOf(game("z1", title = "Same"), game("a1", title = "same"), game("m1", title = "Same"))
        assertEquals(listOf("a1", "m1", "z1"), gamingHomeShelves(library, emptyList(), now = 100).single().games.map { it.id })
        assertEquals(listOf("a1", "m1", "z1"), gamingHomeShelves(library.reversed(), emptyList(), now = 100).single().games.map { it.id })
    }

    @Test
    fun homeFallbackIsDedupedByIdCappedAndCountsTheDedupedGames() {
        val library = numbered(30) + game("g05") + game("g30")
        val shelf = gamingHomeShelves(library.reversed(), emptyList(), now = 100).single()
        assertEquals(numbered(SHELF_LIMIT).map { it.id }, shelf.games.map { it.id })
        assertEquals(30, shelf.total)
    }

    @Test
    fun homeFallbackKeepsHiddenAndOwnershipExclusionsAndOthersWithoutOwnershipRules() {
        val shelf = gamingHomeShelves(
            games = listOf(
                game("shown"),
                game("secret", hidden = true),
                game("wish", holding = StoreHolding.WISHLIST),
                game("fam", holding = StoreHolding.FAMILY),
            ),
            others = listOf(
                game("retro"),
                game("hiddenRetro", hidden = true),
                game("famOther", holding = StoreHolding.FAMILY),
            ),
            now = 100,
            options = OwnershipOptions(showShared = false),
        ).single()
        assertEquals(listOf("famOther", "retro", "shown"), shelf.games.map { it.id })
        assertEquals(3, shelf.total)
    }

    @Test
    fun aGenuinelyEmptyHomeStaysEmpty() {
        assertTrue(gamingHomeShelves(emptyList(), emptyList(), now = 100).isEmpty())
        val none = gamingHomeShelves(
            listOf(game("secret", hidden = true), game("wish", holding = StoreHolding.WISHLIST)),
            listOf(game("hiddenRetro", hidden = true)),
            now = 100,
        )
        assertTrue(none.isEmpty())
    }

    @Test
    fun homeKeepsItsRankedShelfAndAddsNoFallbackBesideIt() {
        val shelves = gamingHomeShelves(listOf(game("a", lastPlayed = 10), game("b")), emptyList(), now = 100)
        assertEquals(listOf(SHELF_RECENT_GAMES), shelves.map { it.id })
        assertEquals(listOf("a"), shelves.single().games.map { it.id })
    }

    @Test
    fun aPopulatedPcOverviewWithNoRankedShelfFallsBackToYourLibraryByName() {
        val library = listOf(game("b"), game("A"), game("c"))
        val shelf = gamingPcOverviewShelves(library, now = 100).single()
        assertEquals(SHELF_LIBRARY, shelf.id)
        assertEquals("Your library", shelf.title)
        assertEquals(listOf("A", "b", "c"), shelf.games.map { it.id })
        assertEquals(3, shelf.total)
        assertEquals(shelf, gamingPcOverviewShelves(library.reversed(), now = 100).single())
    }

    @Test
    fun pcFallbackIsDedupedByIdCappedAndBreaksEqualNamesById() {
        val library = numbered(30) + game("g05") + game("g30")
        val shelf = gamingPcOverviewShelves(library.reversed(), now = 100).single()
        assertEquals(numbered(SHELF_LIMIT).map { it.id }, shelf.games.map { it.id })
        assertEquals(30, shelf.total)
        val same = listOf(game("z1", title = "Same"), game("a1", title = "same"))
        assertEquals(listOf("a1", "z1"), gamingPcOverviewShelves(same, now = 100).single().games.map { it.id })
        assertEquals(listOf("a1", "z1"), gamingPcOverviewShelves(same.reversed(), now = 100).single().games.map { it.id })
    }

    @Test
    fun pcFallbackKeepsHiddenAndOwnershipExclusions() {
        val shelf = gamingPcOverviewShelves(
            listOf(
                game("shown"),
                game("secret", hidden = true),
                game("wish", holding = StoreHolding.WISHLIST),
                game("fam", holding = StoreHolding.FAMILY),
                game("mine", holding = StoreHolding.OWNED),
            ),
            now = 100,
            options = OwnershipOptions(showShared = false),
        ).single()
        assertEquals(listOf("mine", "shown"), shelf.games.map { it.id })
        assertEquals(2, shelf.total)
    }

    @Test
    fun aGenuinelyEmptyPcOverviewStaysEmpty() {
        assertTrue(gamingPcOverviewShelves(emptyList(), now = 100).isEmpty())
        val none = gamingPcOverviewShelves(
            listOf(game("secret", hidden = true), game("wish", holding = StoreHolding.WISHLIST)),
            now = 100,
        )
        assertTrue(none.isEmpty())
    }

    @Test
    fun fallbackCursorKeepsItsGameWhenRefreshCreatesRankedShelf() {
        val initial = gamingHomeShelves(listOf(game("a"), game("b")), emptyList(), now = 100).single()
        val refreshed = gamingHomeShelves(listOf(game("a"), game("b", lastPlayed = 20)), emptyList(), now = 100)
        assertEquals(SHELF_LIBRARY, initial.id)
        assertEquals(SHELF_RECENT_GAMES, refreshed.single().id)
        assertEquals(
            0 to 0,
            shelfFocusAfter(
                refreshed, initial.id, "b", 0, 1,
                GamingHomeShelf<LibraryEntry>::id, GamingHomeShelf<LibraryEntry>::games, LibraryEntry::id,
            ),
        )
        assertEquals("b", refreshed.single().games.single().id)
    }

    @Test
    fun pcOverviewKeepsItsRankedShelvesAndAddsNoFallbackBesideThem() {
        val shelves = gamingPcOverviewShelves(listOf(game("a", favorite = true), game("b")), now = 100)
        assertEquals(listOf("favourites"), shelves.map { it.id })
        assertEquals(listOf("a"), shelves.single().games.map { it.id })
    }
}
