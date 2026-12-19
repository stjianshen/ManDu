package com.linxi.mandu.data.scanner

import com.linxi.mandu.data.db.BOOK_TYPE_COMIC
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ScannerEdgeCaseTest {

    @Test
    fun utf8ChineseNamesAreNotMisdetectedAsGbk() {
        val root = newTempDir("utf8-names")
        try {
            makeZip(
                File(root, "utf8.cbz"),
                linkedMapOf("第1页.png" to PNG_1X1, "第2页.png" to PNG_1X1),
                charset = Charsets.UTF_8,
            )
            val book = DirectoryWalker().walk(root).books.single()
            assertEquals(listOf("第1页.png", "第2页.png"), book.pages.map { it.entryPath })
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun archiveAndLooseImagesInSameDirProduceBoth() {
        val root = newTempDir("mixed-archive")
        try {
            makeZip(File(root, "vol1.cbz"), linkedMapOf("1.png" to PNG_1X1))
            root.writeImage("cover.png")
            val result = DirectoryWalker().walk(root)
            assertEquals(2, result.books.size)
            assertTrue(result.books.any { it.path.endsWith(".cbz") })
            assertTrue(result.books.any { it.path == root.absolutePath })
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun magicBeatsWrongExtension() {
        val root = newTempDir("magic")
        try {
            // 7z 内容但扩展名写成 .zip
            make7z(File(root, "fake.zip"), linkedMapOf("1.png" to PNG_1X1))
            val book = DirectoryWalker().walk(root).books.single()
            assertEquals(BOOK_TYPE_COMIC, book.type)
            assertEquals(listOf("1.png"), book.pages.map { it.entryPath })
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun uppercaseImageExtensionRecognized() {
        val root = newTempDir("uppercase")
        try {
            root.writeBytes("001.PNG", PNG_1X1)
            val book = DirectoryWalker().walk(root).books.single()
            assertEquals(1, book.pages.size)
            assertTrue(book.pages[0].entryPath.endsWith("001.PNG"))
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun zipInsidePackGetsCollectionPath() {
        val root = newTempDir("pack-zip")
        try {
            root.writeImage("Series/a/001.png")
            makeZip(File(root, "Series/c/b.cbz"), linkedMapOf("1.png" to PNG_1X1))
            val result = DirectoryWalker().walk(root)
            val series = result.books.first { it.path == File(root, "Series").absolutePath }
            assertEquals("COLLECTION", series.type)
            // 只含压缩包的目录也算合集（与 scanLevel 规则一致），压缩包挂在最内层合集下
            val pack = result.books.first { it.path == File(root, "Series/c").absolutePath }
            assertEquals("COLLECTION", pack.type)
            assertEquals(File(root, "Series").absolutePath, pack.collectionPath)
            val zipBook = result.books.first { it.path.endsWith("b.cbz") }
            assertEquals(File(root, "Series/c").absolutePath, zipBook.collectionPath)
        } finally {
            deleteRecursively(root)
        }
    }
}
