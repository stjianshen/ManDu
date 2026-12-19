package com.linxi.mandu.data.reader

import com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION
import com.linxi.mandu.data.db.BookEntity
import com.linxi.mandu.data.scanner.NaturalOrder

/**
 * 合集封面成员选择：
 * 1. 若成员中有读过的，取最近阅读的那本（lastReadTime 最大）；
 * 2. 否则取第一个漫画（按标题自然序）；
 * 3. 若只有嵌套合集，退化为标题最小的成员。
 */
object CollectionCoverSelector {

    fun choose(children: List<BookEntity>): BookEntity? {
        if (children.isEmpty()) return null
        children.filter { it.lastReadTime > 0 }.maxByOrNull { it.lastReadTime }?.let { return it }
        return children
            .filter { it.type != BOOK_TYPE_COLLECTION }
            .minWithOrNull { a, b -> NaturalOrder.compareNames(a.title, b.title) }
            ?: children.minWithOrNull { a, b -> NaturalOrder.compareNames(a.title, b.title) }
    }
}
