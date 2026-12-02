package dev.droidtop.shell.gamepad.theme

import dev.droidtop.library.theme.EsDeThemeElement
import dev.droidtop.library.theme.EsDeThemeValue
import kotlin.random.Random
import kotlin.test.assertEquals
import kotlin.test.Test

/**
 * Checks for the real `<gameselector>` `selection` port. Expected values
 * are derived by hand from `GameSelectorComponent::refreshGames()`
 * (GameSelectorComponent.h:51-129), its `applyTheme` value mapping
 * (:144-165) and the two ordered lists it reads
 * (`FileData::updateLastPlayedList`/`updateMostPlayedList`,
 * FileData.cpp:906-940) -- not from recorded output.
 */
class GameSelectorTest {

    private data class PreviewGame(val id: String, val lastPlayed: Long?, val playCount: Long)

    private fun select(
        entries: List<PreviewGame>,
        gameCount: Int,
        allowDuplicates: Boolean,
        selection: EsDeGameSelection = EsDeGameSelection.RANDOM,
        random: Random = Random.Default,
    ) = GameSelector.select(
        entries, gameCount, allowDuplicates, selection, random,
        lastPlayed = PreviewGame::lastPlayed,
        playCount = PreviewGame::playCount,
    )

    private val games = listOf(
        PreviewGame("never", lastPlayed = null, playCount = 0),
        PreviewGame("old", lastPlayed = 100L, playCount = 3),
        PreviewGame("recent", lastPlayed = 900L, playCount = 1),
        PreviewGame("middle", lastPlayed = 500L, playCount = 7),
    )

    /** GameSelectorComponent.h:144-165 -- three real values, everything else is random. */
    @Test
    fun selectionParsingCoversExactlyTheThreeRealValues() {
        assertEquals(EsDeGameSelection.RANDOM, EsDeGameSelection.parse("random"))
        assertEquals(EsDeGameSelection.LAST_PLAYED, EsDeGameSelection.parse("lastplayed"))
        assertEquals(EsDeGameSelection.MOST_PLAYED, EsDeGameSelection.parse("mostplayed"))
        assertEquals(EsDeGameSelection.RANDOM, EsDeGameSelection.parse(null))
        // ES-DE logs a warning and keeps RANDOM rather than failing.
        assertEquals(EsDeGameSelection.RANDOM, EsDeGameSelection.parse("similar"))
    }

    /**
     * GameSelectorComponent.h:99-113 -- descending by last-played time,
     * and a game with `lastplayed == "0"` (never played) is skipped
     * entirely rather than sorted to the bottom.
     */
    @Test
    fun lastplayedOrdersByRecencyAndDropsNeverPlayedGames() {
        val selected = select(games, gameCount = 4, allowDuplicates = false, selection = EsDeGameSelection.LAST_PLAYED)
        assertEquals(listOf("recent", "middle", "old"), selected.map { it.id })
    }

    /** GameSelectorComponent.h:114-128 -- descending by play count, zero-count games skipped. */
    @Test
    fun mostplayedOrdersByPlayCountAndDropsUnplayedGames() {
        val selected = select(games, gameCount = 4, allowDuplicates = false, selection = EsDeGameSelection.MOST_PLAYED)
        assertEquals(listOf("middle", "old", "recent"), selected.map { it.id })
    }

    /** GameSelectorComponent.h:110-111 -- the list is cut at gameCount. */
    @Test
    fun orderedSelectionsRespectGamecount() {
        val selected = select(games, gameCount = 2, allowDuplicates = false, selection = EsDeGameSelection.MOST_PLAYED)
        assertEquals(listOf("middle", "old"), selected.map { it.id })
    }

    /**
     * GameSelectorComponent.h:72-74 -- without allowDuplicates the loop
     * breaks out once every game has been drawn, so the result is capped
     * at the library size instead of being padded with repeats. droidtop
     * used to pad here.
     */
    @Test
    fun randomWithoutDuplicatesNeverRepeatsAndNeverPads() {
        val selected = select(games, gameCount = 10, allowDuplicates = false, random = Random(1))
        assertEquals(4, selected.size)
        assertEquals(4, selected.map { it.id }.toSet().size)
    }

    /** GameSelectorComponent.h:88-90 -- allowDuplicates lets the same game fill several slots. */
    @Test
    fun randomWithDuplicatesFillsEveryRequestedSlot() {
        val selected = select(games, gameCount = 10, allowDuplicates = true, random = Random(1))
        assertEquals(10, selected.size)
    }

    /** An empty system yields nothing at all, in every mode. */
    @Test
    fun anEmptyLibrarySelectsNothing() {
        for (mode in EsDeGameSelection.entries) {
            assertEquals(emptyList<PreviewGame>(), select(emptyList(), 5, false, mode))
        }
        assertEquals(emptyList<PreviewGame>(), select(games, 0, false))
    }

    @Test
    fun namedElementsUseTheirOwnSelection() {
        val selections = GameSelector.selectForView(
            games,
            linkedMapOf(
                "recent" to EsDeGameSelectorSpec(EsDeGameSelection.LAST_PLAYED),
                "frequent" to EsDeGameSelectorSpec(EsDeGameSelection.MOST_PLAYED, gameCount = 2),
            ),
            lastPlayed = PreviewGame::lastPlayed,
            playCount = PreviewGame::playCount,
        )
        fun image(selector: String?) = EsDeThemeElement(
            "image", "image_preview",
            selector?.let { mapOf("gameselector" to EsDeThemeValue.Str(it)) }.orEmpty(),
        )
        assertEquals(listOf("recent"), selections.forElement(image(null)).map { it.id })
        assertEquals(listOf("middle", "old"), selections.forElement(image("frequent")).map { it.id })
        assertEquals(emptyList(), selections.forElement(image("missing")))
    }
}
