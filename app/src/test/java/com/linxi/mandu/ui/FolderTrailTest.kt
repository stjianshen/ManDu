package com.linxi.mandu.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FolderTrailTest {

    @Test
    fun `直接子文件夹只有一层`() {
        assertEquals(
            listOf("/lib/00"),
            FolderTrail.stackFor("/lib/00", listOf("/lib")),
        )
    }

    @Test
    fun `两层子文件夹还原成两级链路`() {
        assertEquals(
            listOf("/lib/00", "/lib/00/01"),
            FolderTrail.stackFor("/lib/00/01", listOf("/lib")),
        )
    }

    @Test
    fun `来源根本身是根书架`() {
        assertTrue(FolderTrail.stackFor("/lib", listOf("/lib")).isEmpty())
    }

    @Test
    fun `不在任何来源根下时不恢复`() {
        assertTrue(FolderTrail.stackFor("/other/00", listOf("/lib")).isEmpty())
    }

    @Test
    fun `来源根有嵌套时选最长的那个`() {
        // /lib/00 本身也是来源根：它的路径应从这一层开始算，而不是从 /lib
        assertEquals(
            listOf("/lib/00/01"),
            FolderTrail.stackFor("/lib/00/01", listOf("/lib", "/lib/00")),
        )
    }

    @Test
    fun `路径末尾斜杠不影响还原`() {
        assertEquals(
            listOf("/lib/00", "/lib/00/01"),
            FolderTrail.stackFor("/lib/00/01/", listOf("/lib/")),
        )
    }

    @Test
    fun `逐层返回再从根进入同一层不残留分支`() {
        var stack = FolderTrail.push(emptyList(), "/lib/00")
        stack = FolderTrail.push(stack, "/lib/00/01")
        stack = FolderTrail.push(stack, "/lib/00/01/02")
        assertEquals(listOf("/lib/00", "/lib/00/01", "/lib/00/01/02"), stack)

        stack = FolderTrail.pop(stack)
        stack = FolderTrail.pop(stack)
        assertEquals(listOf("/lib/00"), stack)

        // 从 00 再进 01，链路应重新从 00 之后开始
        stack = FolderTrail.push(stack, "/lib/00/01")
        assertEquals(listOf("/lib/00", "/lib/00/01"), stack)

        stack = FolderTrail.pop(stack)
        stack = FolderTrail.pop(stack)
        assertTrue(stack.isEmpty())
        // 根书架再返回由系统退出 App 接管
        assertTrue(FolderTrail.pop(emptyList()).isEmpty())
    }

    @Test
    fun `重复进入已在链路里的祖先会截断到那一层`() {
        val stack = listOf("/lib/00", "/lib/00/01", "/lib/00/01/02")
        assertEquals(listOf("/lib/00"), FolderTrail.push(stack, "/lib/00"))
    }

    @Test
    fun `同名前缀的兄弟目录不算父子`() {
        assertFalse(FolderTrail.isUnder("/lib/001", "/lib/00"))
        assertTrue(FolderTrail.isUnder("/lib/00/001", "/lib/00"))
    }
}
