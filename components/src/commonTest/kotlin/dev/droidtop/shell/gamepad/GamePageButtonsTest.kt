package dev.droidtop.shell.gamepad.pc

import kotlin.test.Test
import kotlin.test.assertEquals

class GamePageButtonsTest {
    @Test
    fun theActionHintNamesTheButtonUnderTheCursor() {
        assertEquals("Play", pageActionLabel(PageButton.PRIMARY, "Play"))
        assertEquals("Install", pageActionLabel(PageButton.PRIMARY, "Install"))
        assertEquals("Edit metadata", pageActionLabel(PageButton.EDIT_METADATA, "Play"))
        assertEquals("Options", pageActionLabel(PageButton.OPTIONS, "Play"))
        assertEquals("Favourite", pageActionLabel(PageButton.FAVOURITE, "Play"))
    }

    @Test
    fun theBandHasEditMetadataOnlyOnAPageWithMetadataToEdit() {
        assertEquals(
            listOf(PageButton.PRIMARY, PageButton.EDIT_METADATA, PageButton.OPTIONS, PageButton.FAVOURITE),
            pageButtons(hasEditMetadata = true),
        )
        // An app's page: Play, Options and the star, the cursor never stopping on a button that is not drawn.
        assertEquals(listOf(PageButton.PRIMARY, PageButton.OPTIONS, PageButton.FAVOURITE), pageButtons(hasEditMetadata = false))
    }

    @Test
    fun theDropdownSitsRightAfterPlayWhenTheGameHasAChoiceOfHowToRun() {
        assertEquals(
            listOf(PageButton.PRIMARY, PageButton.RUN_WITH, PageButton.EDIT_METADATA, PageButton.OPTIONS, PageButton.FAVOURITE),
            pageButtons(hasEditMetadata = true, hasRunWith = true),
        )
        assertEquals(RUN_WITH, pageActionLabel(PageButton.RUN_WITH, "Play"))
    }
}
