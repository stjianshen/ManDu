package com.linxi.mandu.data.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CollectionDiskPickerTest {

    @get:Rule
    val tmp = TemporaryFolder()

    private fun folder(vararg parts: String): File {
        var f = tmp.root
        for (p in parts) {
            f = File(f, p)
            f.mkdirs()
        }
        return f
    }

    private fun image(dir: File, name: String): File = File(dir, name).apply {
        // 只要扩展名是图片即可（这里不真的解码）
        writeBytes(ByteArray(8))
    }

    private fun archive(dir: File, name: String): File = File(dir, name).apply {
        writeBytes(byteArrayOf('P'.code.toByte(), 'K'.code.toByte(), 0x03, 0x04, 0, 0, 0, 0))
    }

    @Test
    fun `按自然序取第一个含图文件夹`() {
        val root = folder("c")
        folder("c", "2").also { image(it, "01.jpg") }
        folder("c", "10").also { image(it, "01.jpg") }
        assertEquals(
            File(root, "2").absolutePath,
            CollectionDiskPicker.firstComic(root)?.absolutePath,
        )
    }

    @Test
    fun `跳过空文件夹并识别压缩包`() {
        val root = folder("c")
        folder("c", "empty")
        archive(root, "02.zip")
        assertEquals(
            File(root, "02.zip").absolutePath,
            CollectionDiskPicker.firstComic(root)?.absolutePath,
        )
    }

    @Test
    fun `顶层没有漫画时下钻子文件夹`() {
        val root = folder("c")
        val nested = folder("c", "sub", "book")
        image(nested, "1.png")
        assertEquals(nested.absolutePath, CollectionDiskPicker.firstComic(root)?.absolutePath)
    }

    @Test
    fun `超过深度限制返回 null`() {
        val deep = folder("c", "a", "b", "c", "d")
        image(deep, "1.png")
        assertNull(CollectionDiskPicker.firstComic(folder("c"), maxDepth = 1))
    }

    @Test
    fun `firstImage 取自然序第一张图`() {
        val root = folder("c", "book")
        image(root, "10.jpg")
        image(root, "2.jpg")
        File(root, "readme.txt").writeText("x")
        assertTrue(CollectionDiskPicker.firstImage(root)?.name == "2.jpg")
    }

    @Test
    fun `空目录返回 null`() {
        assertNull(CollectionDiskPicker.firstComic(folder("empty")))
        assertNull(CollectionDiskPicker.firstImage(folder("empty2")))
    }
}
