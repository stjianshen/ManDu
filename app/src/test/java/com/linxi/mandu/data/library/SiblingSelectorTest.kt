package com.linxi.mandu.data.library

import com.linxi.mandu.data.db.BOOK_STATUS_MISSING
import com.linxi.mandu.data.db.BOOK_STATUS_OK
import com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION
import com.linxi.mandu.data.db.BOOK_TYPE_COMIC
import com.linxi.mandu.data.db.BookEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SiblingSelectorTest {

    private fun book(
        id: Long,
        title: String,
        collectionPath: String? = null,
        type: String = BOOK_TYPE_COMIC,
        status: String = BOOK_STATUS_OK,
    ) = BookEntity(
        id = id,
        title = title,
        type = type,
        sourceId = 1,
        path = "/x/$title",
        collectionPath = collectionPath,
        status = status,
    )

    @Test
    fun picksNeighbourInNaturalTitleOrder() {
        val books = listOf(
            book(1, "Vol 10"),
            book(2, "Vol 2"),
            book(3, "Vol 1"),
        )
        // 自然序: Vol 1, Vol 2, Vol 10
        assertEquals(2L, SiblingSelector.pick(books, 3L, 1)!!.id)
        assertEquals(1L, SiblingSelector.pick(books, 2L, 1)!!.id)
        assertEquals(2L, SiblingSelector.pick(books, 1L, -1)!!.id)
    }

    @Test
    fun skipsCollectionsMissingAndDifferentLevels() {
        val books = listOf(
            book(1, "A"),
            book(2, "Pack", type = BOOK_TYPE_COLLECTION),
            book(3, "B", status = BOOK_STATUS_MISSING),
            book(4, "C", collectionPath = "/other"),
            book(5, "D"),
        )
        assertEquals(5L, SiblingSelector.pick(books, 1L, 1)!!.id)
        assertEquals(1L, SiblingSelector.pick(books, 5L, -1)!!.id)
    }

    @Test
    fun boundaryReturnsNull() {
        val books = listOf(book(1, "A"), book(2, "B"))
        assertNull(SiblingSelector.pick(books, 1L, -1))
        assertNull(SiblingSelector.pick(books, 2L, 1))
    }
}
