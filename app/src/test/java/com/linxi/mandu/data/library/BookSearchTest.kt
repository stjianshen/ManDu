package com.linxi.mandu.data.library

import com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION
import com.linxi.mandu.data.db.BOOK_TYPE_COMIC
import com.linxi.mandu.data.db.BookEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BookSearchTest {

    private fun book(
        id: Long,
        title: String,
        path: String = "/lib/$title",
        type: String = BOOK_TYPE_COMIC,
    ) = BookEntity(id = id, title = title, type = type, sourceId = 1, path = path)

    @Test
    fun `空关键字返回空列表`() {
        val books = listOf(book(1, "ArtGravia"))
        assertTrue(BookSearch.query(books, "").isEmpty())
        assertTrue(BookSearch.query(books, "   ").isEmpty())
    }

    @Test
    fun `标题与路径都能命中且大小写不敏感`() {
        val books = listOf(
            book(1, "ArtGravia 巨乳少女"),
            book(2, "随便的标题", path = "/lib/ARTworks/01.zip"),
            book(3, "完全无关"),
        )
        val hits = BookSearch.query(books, "art").map { it.id }.toSet()
        assertEquals(setOf(1L, 2L), hits)
    }

    @Test
    fun `标题以关键字开头的排前面`() {
        val books = listOf(
            book(1, "xx ART yyy"),
            book(2, "ART 合集"),
        )
        assertEquals(listOf(2L, 1L), BookSearch.query(books, "art").map { it.id })
    }

    @Test
    fun `限定目录只搜该目录子树`() {
        val root = "/lib"
        val books = listOf(
            book(1, "合集A", path = "$root/00", type = BOOK_TYPE_COLLECTION),
            book(2, "成员1", path = "$root/00/1.zip"),
            book(3, "成员2", path = "$root/00/sub/2.zip"),
            book(4, "别的根目录", path = "$root/001/3.zip"),
        )
        val hits = BookSearch.query(books, "", null)
        assertTrue(hits.isEmpty())

        val scoped = BookSearch.query(books, "成员", "$root/00").map { it.id }.toSet()
        assertEquals(setOf(2L, 3L), scoped)

        val names = BookSearch.query(books, "3", "$root/00")
        assertTrue(names.isEmpty())
    }

    @Test
    fun `同前缀兄弟目录不会被误命中`() {
        val books = listOf(
            book(1, "a", path = "/lib/001/x.zip"),
        )
        assertTrue(BookSearch.query(books, "x", "/lib/00").isEmpty())
    }
}
