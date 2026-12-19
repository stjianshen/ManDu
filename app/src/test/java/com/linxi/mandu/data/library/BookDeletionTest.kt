package com.linxi.mandu.data.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BookDeletionTest {

    private val sep = File.separator

    private fun p(vararg parts: String): String = parts.joinToString(sep.toString())

    @Test
    fun `普通漫画文件保留在删除计划里`() {
        val plan = BookDeletion.plan(
            paths = listOf(p("漫画库", "a", "1.zip")),
            sourceRoots = listOf(p("漫画库")),
        )
        assertEquals(listOf(p("漫画库", "a", "1.zip")), plan.paths)
        assertTrue(plan.skippedRoots.isEmpty())
    }

    @Test
    fun `来源根目录本身不删除`() {
        val root = p("漫画库")
        val plan = BookDeletion.plan(
            paths = listOf(root, p("漫画库", "b", "2.zip")),
            sourceRoots = listOf(root),
        )
        assertEquals(listOf(p("漫画库", "b", "2.zip")), plan.paths)
        assertEquals(listOf(root), plan.skippedRoots)
    }

    @Test
    fun `父目录已删时子路径去重`() {
        val plan = BookDeletion.plan(
            paths = listOf(
                p("漫画库", "合集"),
                p("漫画库", "合集", "成员1"),
                p("漫画库", "合集", "成员2"),
            ),
            sourceRoots = listOf(p("漫画库")),
        )
        assertEquals(listOf(p("漫画库", "合集")), plan.paths)
    }

    @Test
    fun `同名前缀但不是子路径不算嵌套`() {
        val plan = BookDeletion.plan(
            paths = listOf(p("漫画库", "合集"), p("漫画库", "合集2")),
            sourceRoots = listOf(p("漫画库")),
        )
        assertEquals(2, plan.paths.size)
    }

    @Test
    fun `isUnder 只认严格子路径`() {
        assertTrue(BookDeletion.isUnder(p("库", "a", "b"), p("库", "a")))
        assertFalse(BookDeletion.isUnder(p("库", "a"), p("库", "a")))
        assertFalse(BookDeletion.isUnder(p("库", "ab"), p("库", "a")))
    }

    @Test
    fun `删除结果摘要包含文件与跳过信息`() {
        val summary = DeleteOutcome(removedBooks = 2, deletedFiles = 2, skippedRoots = 0, failed = 0).summary()
        assertTrue(summary.contains("已删除 2 本"))
        val skipped = DeleteOutcome(removedBooks = 1, deletedFiles = 0, skippedRoots = 1, failed = 0).summary()
        assertTrue(skipped.contains("来源根目录"))
    }
}
