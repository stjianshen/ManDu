package com.linxi.mandu.data.library

import com.linxi.mandu.data.db.PageEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PageDeletionTest {

    private fun page(index: Int) = PageEntity(
        bookId = 1,
        index = index,
        entryPath = "/comic/$index.jpg",
        mime = "image/jpeg",
        size = 100L,
    )

    private val pages = listOf(page(0), page(1), page(2))

    @Test
    fun planRemovesAndReindexes() {
        val plan = PageDeletion.plan(pages, deleteIndex = 1, lastEntry = pages[1].entryPath, lastPage = 1)
        assertTrue(plan != null)
        plan!!
        assertEquals(listOf(0, 1), plan.remaining.map { it.index })
        assertEquals(listOf("/comic/0.jpg", "/comic/2.jpg"), plan.remaining.map { it.entryPath })
        assertEquals(1, plan.nextIndex)
        assertEquals(1, plan.progressIndex)
        assertEquals("/comic/2.jpg", plan.progressEntry)
    }

    @Test
    fun progressAfterDeletedPageShifts() {
        val plan = PageDeletion.plan(pages, deleteIndex = 0, lastEntry = pages[2].entryPath, lastPage = 2)
        assertTrue(plan != null)
        assertEquals(1, plan!!.progressIndex)
        assertEquals("/comic/2.jpg", plan.progressEntry)
    }

    @Test
    fun lastPageCannotBeDeleted() {
        assertNull(PageDeletion.plan(listOf(page(0)), 0, "/comic/0.jpg", 0))
        assertNull(PageDeletion.plan(pages, 99, null, 0))
    }

    @Test
    fun bookmarkIndexAdjusts() {
        assertEquals(0, PageDeletion.bookmarkIndexAfter(0, 1))
        assertEquals(1, PageDeletion.bookmarkIndexAfter(2, 1))
        assertNull(PageDeletion.bookmarkIndexAfter(1, 1))
    }
}
