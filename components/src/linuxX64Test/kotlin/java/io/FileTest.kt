package java.io

import kotlin.random.Random
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class FileTest {
    private val root = File("build/file-test-${Random.nextInt(1_000_000)}")

    @AfterTest
    fun clean() {
        root.deleteRecursively()
    }

    @Test
    fun pathPartsReadAsOnAndroid() {
        val file = File("/games//Stardew Valley/", "save.tar.gz")
        assertEquals("/games/Stardew Valley/save.tar.gz", file.path)
        assertEquals("save.tar.gz", file.name)
        assertEquals("gz", file.extension)
        assertEquals("save.tar", file.nameWithoutExtension)
        assertEquals("/games/Stardew Valley", file.parent)
        assertEquals("/", File("/games").parent)
        assertNull(File("games").parent)
        assertEquals("", File("README").extension)
    }

    @Test
    fun writesListsAndRemoves() {
        val folder = File(root, "a/b")
        assertTrue(folder.mkdirs())
        assertFalse(folder.mkdirs())
        val file = File(folder, "notes.txt")
        file.writeText("one\ntwo")
        file.appendText("\nthree")
        assertTrue(file.isFile)
        assertTrue(folder.isDirectory)
        assertEquals(listOf("one", "two", "three"), file.readLines())
        assertEquals(13L, file.length())
        assertTrue(file.lastModified() > 0L)
        assertEquals(listOf("notes.txt"), folder.listFiles()?.map { it.name })
        assertNull(file.listFiles())
        assertFalse(folder.delete(), "a folder with files in it stays")
        assertTrue(root.deleteRecursively())
        assertFalse(file.exists())
    }

    @Test
    fun underAFolderIsComparedByWholeNames() {
        assertTrue(File("/games/a/b").startsWith(File("/games/a")))
        assertFalse(File("/games/ab").startsWith(File("/games/a")))
        assertEquals("b/c", File("/games/a/b/c").relativeTo(File("/games/a")).path)
    }
}
