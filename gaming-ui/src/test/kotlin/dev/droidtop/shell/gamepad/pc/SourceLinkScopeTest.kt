package dev.droidtop.shell.gamepad.pc

import org.junit.Assert.assertEquals
import org.junit.Test

class SourceLinkScopeTest {
    @Test fun multipartUsesOnlySelectedCopy() {
        val folders = listOf("one" to "/Games/Sample Part 1 v1.0", "two" to "/Games/Sample Part 2 v2.0")
        assertEquals(listOf("one"), sourceLinkIds("one", folders.first().second, folders))
        assertEquals(listOf("two"), sourceLinkIds("two", folders.last().second, folders))
    }

    @Test fun wholeGameAndPartsNeverShareSourceLink() {
        val folders = listOf("whole" to "/Games/Sample v1.0", "part" to "/Games/Sample Part 2 v2.0")
        assertEquals(listOf("whole"), sourceLinkIds("whole", folders.first().second, folders))
    }

    @Test fun wholeGameVersionsKeepExistingSharedLink() {
        val folders = listOf("old" to "/Games/Sample v1.0", "new" to "/Games/Sample v2.0")
        assertEquals(listOf("new", "old"), sourceLinkIds("new", folders.last().second, folders))
    }
}
