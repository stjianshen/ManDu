package com.linxi.mandu.data.library

import com.linxi.mandu.data.db.BookEntity

/**
 * 书架搜索（纯逻辑，便于单测）：
 * - 标题或路径包含关键字即命中（大小写不敏感）；
 * - 标题以关键字开头的排在前面，其余按标题排序；
 * - [scopePath] 非空时只搜该目录子树（进到文件夹里时的“搜索当前文件夹”）。
 */
object BookSearch {

    const val LIMIT = 300

    fun query(books: List<BookEntity>, query: String, scopePath: String? = null): List<BookEntity> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val prefix = scopePath?.let { if (it.endsWith("/")) it else "$it/" }
        return books.asSequence()
            .filter { book -> prefix == null || book.path.startsWith(prefix) }
            .filter { book ->
                book.title.lowercase().contains(q) || book.path.lowercase().contains(q)
            }
            .sortedWith(
                compareBy<BookEntity> { !it.title.lowercase().startsWith(q) }
                    .thenBy { it.title.lowercase() },
            )
            .take(LIMIT)
            .toList()
    }
}
