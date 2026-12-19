package com.linxi.mandu.data.reader

import com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION
import com.linxi.mandu.data.db.BOOK_TYPE_COMIC
import com.linxi.mandu.data.db.BookEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CollectionCoverSelectorTest {

    private fun book(
        id: Long,
        title: String,
        type: String = BOOK_TYPE_COMIC,
        lastRead: Long = 0,
    ) = BookEntity(
        id = id,
        title = title,
        type = type,
        sourceId = 1,
        path = "/x/$title",
        lastReadTime = lastRead,
    )

    @Test
    fun unreadPicksFirstComicByNaturalOrder() {
        val children = listOf(
            book(1, "Vol 10"),
            book(2, "Vol 2"),
            book(3, "Vol 1"),
        )
        assertEquals(3L, CollectionCoverSelector.choose(children)!!.id)
    }

    @Test
    fun readPicksMostRecentlyRead() {
        val children = listOf(
            book(1, "Vol 1", lastRead = 100),
            book(2, "Vol 2", lastRead = 300),
            book(3, "Vol 3", lastRead = 200),
        )
        assertEquals(2L, CollectionCoverSelector.choose(children)!!.id)
    }

    @Test
    fun readBeatsUnreadEvenIfLaterTitle() {
        val children = listOf(
            book(1, "A"),
            book(2, "Z", lastRead = 50),
        )
        assertEquals(2L, CollectionCoverSelector.choose(children)!!.id)
    }

    @Test
    fun onlyNestedCollectionsFallbackToSmallestTitle() {
        val children = listOf(
            book(1, "Z pack", type = BOOK_TYPE_COLLECTION),
            book(2, "A pack", type = BOOK_TYPE_COLLECTION),
        )
        assertEquals(2L, CollectionCoverSelector.choose(children)!!.id)
    }

    @Test
    fun emptyReturnsNull() {
        assertNull(CollectionCoverSelector.choose(emptyList()))
    }
}
