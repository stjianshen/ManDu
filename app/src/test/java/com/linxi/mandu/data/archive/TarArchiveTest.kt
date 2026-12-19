package com.linxi.mandu.data.archive

import com.linxi.mandu.data.scanner.PNG_1X1
import com.linxi.mandu.data.scanner.deleteRecursively
import com.linxi.mandu.data.scanner.makeTar
import com.linxi.mandu.data.scanner.newTempDir
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class TarArchiveTest {

    @Test
    fun walkerSeesTarComicWithNaturalPages() {
        val root = newTempDir("tar-walk")
        try {
            makeTar(
                File(root, "pack.tar"),
                linkedMapOf("10.png" to PNG_1X1, "2.png" to PNG_1X1, "1.png" to PNG_1X1),
            )
            val book = com.linxi.mandu.data.scanner.DirectoryWalker().walk(root).books.single()
            assertEquals("COMIC", book.type)
            assertEquals(listOf("1.png", "2.png", "10.png"), book.pages.map { it.entryPath })
            assertTrue(!book.isEncrypted)
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun tarEntryBytesReadable() {
        val dir = newTempDir("tar-read")
        try {
            val file = File(dir, "pack.tar")
            makeTar(file, linkedMapOf("ch1/001.png" to PNG_1X1))
            Archives.open(file).use { reader ->
                val bytes = reader.openEntry("ch1/001.png", null).use { it.readBytes() }
                assertArrayEquals(PNG_1X1, bytes)
            }
        } finally {
            deleteRecursively(dir)
        }
    }
}
