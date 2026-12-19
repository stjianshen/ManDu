package com.linxi.mandu.data.library

import com.linxi.mandu.data.db.BOOK_STATUS_OK
import com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION
import com.linxi.mandu.data.db.BookEntity
import com.linxi.mandu.data.scanner.NaturalOrder

/** 阅读器「上一本/下一本」定位：同来源、同层级、按标题自然序。 */
object SiblingSelector {

    fun candidates(books: List<BookEntity>, current: BookEntity): List<BookEntity> =
        books.filter {
            it.collectionPath == current.collectionPath &&
                it.type != BOOK_TYPE_COLLECTION &&
                it.status == BOOK_STATUS_OK
        }.sortedWith { a, b -> NaturalOrder.compareNames(a.title, b.title) }

    fun pick(books: List<BookEntity>, currentId: Long, delta: Int): BookEntity? {
        val sorted = candidates(books, books.firstOrNull { it.id == currentId } ?: return null)
        val index = sorted.indexOfFirst { it.id == currentId }
        if (index < 0) return null
        return sorted.getOrNull(index + delta)
    }
}
