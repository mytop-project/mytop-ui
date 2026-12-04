package dev.droidtop.library.theme

import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.Test

/** [esDeLetterCase]: exactly four lowercase literals are accepted; anything else is null for the caller's default. */
class EsDeLetterCaseParseTest {
    @Test
    fun `the four real literals parse`() {
        assertEquals(EsDeLetterCase.UPPERCASE, esDeLetterCase("uppercase"))
        assertEquals(EsDeLetterCase.LOWERCASE, esDeLetterCase("lowercase"))
        assertEquals(EsDeLetterCase.CAPITALIZE, esDeLetterCase("capitalize"))
        assertEquals(EsDeLetterCase.NONE, esDeLetterCase("none"))
    }

    @Test
    fun `anything else is null`() {
        assertNull(esDeLetterCase(null))
        assertNull(esDeLetterCase(""))
        assertNull(esDeLetterCase("Uppercase"))
        assertNull(esDeLetterCase("upper"))
    }

    @Test
    fun caseRulesApplyToTheDisplayedText() {
        assertEquals("Sega Of America", EsDeLetterCase.CAPITALIZE.applyTo("sega of america"))
        assertEquals("SEGA OF AMERICA", EsDeLetterCase.UPPERCASE.applyTo("sega of america"))
        assertEquals("sega of america", EsDeLetterCase.LOWERCASE.applyTo("SEGA OF AMERICA"))
        assertEquals("sega of America", EsDeLetterCase.NONE.applyTo("sega of America"))
    }
}
