package com.linxi.mandu.data.scanner

import com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION
import com.linxi.mandu.data.db.BOOK_TYPE_COMIC
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.charset.Charset

class DirectoryWalkerTest {

    @Test
    fun folderWithOnlyImagesIsOneComic() {
        val root = newTempDir("only-images")
        try {
            root.writeImage("10.png")
            root.writeImage("2.png")
            root.writeImage("1.png")
            val result = DirectoryWalker().walk(root)
            assertEquals(1, result.books.size)
            val book = result.books[0]
            assertEquals(BOOK_TYPE_COMIC, book.type)
            assertEquals(listOf("1.png", "2.png", "10.png"), book.pages.map { File(it.entryPath).name })
            assertFalse(book.isEncrypted)
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun rootWithOnlySubfoldersHasNoRootCollection() {
        val root = newTempDir("pack-root")
        try {
            root.writeImage("s1/001.png")
            root.writeImage("s1/002.png")
            root.writeImage("s2/001.png")
            val result = DirectoryWalker().walk(root)
            assertEquals(2, result.books.size)
            assertTrue(result.books.all { it.type == BOOK_TYPE_COMIC })
            assertTrue(result.books.all { it.collectionPath == null })
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun nestedPackBecomesCollection() {
        val root = newTempDir("nested-pack")
        try {
            root.writeImage("Series/vol1/001.png")
            root.writeImage("Series/vol1/002.png")
            root.writeImage("Series/vol2/001.png")
            val result = DirectoryWalker().walk(root)
            val series = result.books.firstOrNull { it.title == "Series" }
            assertTrue(series != null && series.type == BOOK_TYPE_COLLECTION)
            val vol1 = result.books.firstOrNull { it.path == File(root, "Series/vol1").absolutePath }
            val vol2 = result.books.firstOrNull { it.path == File(root, "Series/vol2").absolutePath }
            assertTrue(vol1 != null && vol2 != null)
            assertEquals(File(root, "Series").absolutePath, vol1!!.collectionPath)
            assertEquals(File(root, "Series").absolutePath, vol2!!.collectionPath)
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun mixedDirProducesComicAndSubBooks() {
        val root = newTempDir("mixed")
        try {
            root.writeImage("001.png")
            root.writeImage("002.png")
            root.writeImage("extra/p1.png")
            val result = DirectoryWalker().walk(root)
            assertEquals(2, result.books.size)
            val rootComic = result.books.first { it.path == root.absolutePath }
            assertEquals(2, rootComic.pages.size)
            val extra = result.books.first { it.path == File(root, "extra").absolutePath }
            assertEquals(1, extra.pages.size)
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun folderWithArchivesAndSubdirsBecomesCollection() {
        val root = newTempDir("mixed-pack")
        try {
            // 目录里有压缩包 + 子目录，且没有直接图片 → 应该成为一个合集，内容都挂在它下面
            root.writeImage("Shelf/BookA/001.png")
            makeZip(File(root, "Shelf/vol1.zip"), linkedMapOf("1.png" to PNG_1X1))
            val seriesPath = File(root, "Shelf").absolutePath
            val result = DirectoryWalker().walk(root)
            val series = result.books.firstOrNull { it.path == seriesPath }
            assertTrue(series != null && series.type == BOOK_TYPE_COLLECTION)
            val children = result.books.filter { it.collectionPath == seriesPath }
            assertEquals(2, children.size)
            assertTrue(children.all { it.path != seriesPath })
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun folderWithOnlyArchivesBecomesCollection() {
        val root = newTempDir("archives-pack")
        try {
            makeZip(File(root, "Shelf/vol1.zip"), linkedMapOf("1.png" to PNG_1X1))
            val seriesPath = File(root, "Shelf").absolutePath
            val result = DirectoryWalker().walk(root)
            val series = result.books.firstOrNull { it.path == seriesPath }
            assertTrue(series != null && series.type == BOOK_TYPE_COLLECTION)
            assertEquals(1, result.books.count { it.collectionPath == seriesPath })
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun unchangedFolderComicStillCarriesCollectionPath() {
        val root = newTempDir("unchanged-pack")
        try {
            root.writeImage("Shelf/vol1/001.png")
            val volPath = File(root, "Shelf/vol1").absolutePath
            val shelfPath = File(root, "Shelf").absolutePath
            val walker = DirectoryWalker(isUnchanged = { path, _, _ -> path == volPath })
            val result = walker.walk(root)
            assertTrue(result.books.none { it.path == volPath })
            assertEquals(shelfPath, result.unchanged[volPath])
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun scanLevelUnchangedArchiveKeepsCollectionPath() {
        val root = newTempDir("level-unchanged")
        try {
            makeZip(File(root, "vol1.zip"), linkedMapOf("1.png" to PNG_1X1))
            val zipPath = File(root, "vol1.zip").absolutePath
            val walker = DirectoryWalker(isUnchanged = { path, _, _ -> path == zipPath })
            val result = walker.scanLevel(root, baseCollectionPath = "/lib/pack")
            assertEquals("/lib/pack", result.unchanged[zipPath])
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun zipArchiveBecomesComicWithNaturalPages() {
        val root = newTempDir("zip")
        try {
            val zip = File(root, "vol1.cbz")
            makeZip(
                zip,
                linkedMapOf(
                    "10.png" to PNG_1X1,
                    "2.png" to PNG_1X1,
                    "1.png" to PNG_1X1,
                ),
            )
            val result = DirectoryWalker().walk(root)
            assertEquals(1, result.books.size)
            val book = result.books[0]
            assertEquals(BOOK_TYPE_COMIC, book.type)
            assertEquals(listOf("1.png", "2.png", "10.png"), book.pages.map { it.entryPath })
            assertFalse(book.isEncrypted)
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun encryptedZipIsFlaggedAndPagesStillListable() {
        val root = newTempDir("zip-enc")
        try {
            val zip = File(root, "locked.cbz")
            makeZip(
                zip,
                linkedMapOf("1.png" to PNG_1X1, "2.png" to PNG_1X1),
                password = "p@ss".toCharArray(),
            )
            val result = DirectoryWalker().walk(root)
            assertEquals(1, result.books.size)
            val book = result.books[0]
            assertTrue(book.isEncrypted)
            assertEquals(2, book.pages.size)
            assertFalse(book.needsPassword)
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun gbkZipNamesAreRecovered() {
        val root = newTempDir("zip-gbk")
        try {
            val zip = File(root, "gbk.cbz")
            makeZip(
                zip,
                linkedMapOf("第2页.png" to PNG_1X1, "第1页.png" to PNG_1X1),
                charset = Charset.forName("GBK"),
            )
            val result = DirectoryWalker().walk(root)
            assertEquals(1, result.books.size)
            val names = result.books[0].pages.map { it.entryPath }
            assertEquals(listOf("第1页.png", "第2页.png"), names)
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun sevenZArchiveBecomesComic() {
        val root = newTempDir("7z")
        try {
            val f = File(root, "pack.7z")
            make7z(
                f,
                linkedMapOf(
                    "ch1/02.png" to PNG_1X1,
                    "ch1/01.png" to PNG_1X1,
                ),
            )
            val result = DirectoryWalker().walk(root)
            assertEquals(1, result.books.size)
            assertEquals(listOf("ch1/01.png", "ch1/02.png"), result.books[0].pages.map { it.entryPath })
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun corruptArchiveIsIgnored() {
        val root = newTempDir("corrupt")
        try {
            File(root, "bad.cbz").writeText("this is definitely not a zip archive, just plain text")
            val result = DirectoryWalker().walk(root)
            assertEquals(0, result.books.size)
            assertEquals(1, result.ignored.size)
            assertEquals(IgnoreReason.CORRUPT, result.ignored[0].reason)
        } finally {
            deleteRecursively(root)
        }
    }

    @Test
    fun nonImageFilesAreNotPages() {
        val root = newTempDir("non-image")
        try {
            root.writeImage("001.png")
            root.writeBytes("readme.txt", "hello".toByteArray())
            root.writeBytes("001.png.txt", "hello".toByteArray())
            val result = DirectoryWalker().walk(root)
            assertEquals(1, result.books.size)
            assertEquals(1, result.books[0].pages.size)
        } finally {
            deleteRecursively(root)
        }
    }
}
