package com.linxi.mandu.data.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TrashStoreTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun newBook(dir: File, name: String): File {
        val f = File(dir, name)
        f.mkdirs()
        File(f, "01.png").writeBytes(ByteArray(4))
        return f
    }

    @Test
    fun `移动到回收站后原路径消失且能列出`() {
        val root = tmp.newFolder("lib")
        val book = newBook(root, "vol1")
        val ok = TrashStore.move(book.absolutePath, listOf(root.absolutePath), now = 1000L)
        assertTrue(ok)
        assertFalse(book.exists())
        val entries = TrashStore.list(listOf(root.absolutePath))
        assertEquals(1, entries.size)
        assertEquals(book.absolutePath, entries[0].originalPath)
        assertEquals("vol1", entries[0].name)
        assertTrue(entries[0].file.exists())
    }

    @Test
    fun `恢复回到原路径`() {
        val root = tmp.newFolder("lib")
        val book = newBook(root, "vol1")
        TrashStore.move(book.absolutePath, listOf(root.absolutePath), now = 2000L)
        val entry = TrashStore.list(listOf(root.absolutePath)).single()
        assertTrue(TrashStore.restore(entry))
        assertTrue(book.exists())
        assertFalse(entry.file.exists())
        assertTrue(TrashStore.list(listOf(root.absolutePath)).isEmpty())
    }

    @Test
    fun `原位置已有同名时恢复加后缀不覆盖`() {
        val root = tmp.newFolder("lib")
        val book = newBook(root, "vol1")
        TrashStore.move(book.absolutePath, listOf(root.absolutePath), now = 3000L)
        newBook(root, "vol1") // 恢复前又建了一个同名
        val entry = TrashStore.list(listOf(root.absolutePath)).single()
        assertTrue(TrashStore.restore(entry))
        assertTrue(File(root, "vol1_restored1").exists())
    }

    @Test
    fun `不在来源下的路径不移动`() {
        val root = tmp.newFolder("lib")
        val other = tmp.newFolder("elsewhere")
        val book = newBook(other, "vol1")
        assertFalse(TrashStore.move(book.absolutePath, listOf(root.absolutePath)))
        assertTrue(book.exists())
    }

    @Test
    fun `清空回收站删除全部条目`() {
        val root = tmp.newFolder("lib")
        newBook(root, "a").also { TrashStore.move(it.absolutePath, listOf(root.absolutePath), 1L) }
        newBook(root, "b").also { TrashStore.move(it.absolutePath, listOf(root.absolutePath), 2L) }
        assertEquals(2, TrashStore.list(listOf(root.absolutePath)).size)
        TrashStore.clear(listOf(root.absolutePath))
        assertTrue(TrashStore.list(listOf(root.absolutePath)).isEmpty())
    }
}
