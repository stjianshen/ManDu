package com.linxi.mandu.data.library

import com.linxi.mandu.data.db.PageEntity

/** 删除单页后的页列表/进度调整计划。 */
object PageDeletion {

    data class Plan(
        val deleted: PageEntity,
        /** 已重新编号（index 连续）的剩余页。 */
        val remaining: List<PageEntity>,
        /** 删除后应停在哪一页（同位置的后一页，越界则最后一页）。 */
        val nextIndex: Int,
        val progressIndex: Int,
        val progressEntry: String?,
    )

    /**
     * @param pages 当前页列表（index 连续，按顺序）
     * @param deleteIndex 要删除的当前页
     * @param lastEntry 书里记录的续读 entry
     * @param lastPage 书里记录的续读页
     * @return null 表示不能删（索引非法或只剩一页）
     */
    fun plan(
        pages: List<PageEntity>,
        deleteIndex: Int,
        lastEntry: String?,
        lastPage: Int,
    ): Plan? {
        if (deleteIndex !in pages.indices || pages.size <= 1) return null
        val deleted = pages[deleteIndex]
        val remaining = pages
            .filterIndexed { index, _ -> index != deleteIndex }
            .mapIndexed { index, page -> page.copy(index = index) }
        val nextIndex = deleteIndex.coerceAtMost(remaining.lastIndex)

        var progressIndex = lastPage.coerceIn(0, pages.lastIndex)
        var progressEntry = lastEntry
        if (lastEntry == deleted.entryPath || progressIndex == deleteIndex) {
            progressIndex = nextIndex
            progressEntry = remaining[nextIndex].entryPath
        } else if (progressIndex > deleteIndex) {
            progressIndex -= 1
        }
        return Plan(
            deleted = deleted,
            remaining = remaining,
            nextIndex = nextIndex,
            progressIndex = progressIndex,
            progressEntry = progressEntry,
        )
    }

    /** 书签页在新列表中的位置；null = 这一页被删了，书签应一起删。 */
    fun bookmarkIndexAfter(bookmarkPageIndex: Int, deleteIndex: Int): Int? = when {
        bookmarkPageIndex == deleteIndex -> null
        bookmarkPageIndex > deleteIndex -> bookmarkPageIndex - 1
        else -> bookmarkPageIndex
    }
}

/** 文件夹漫画删单页的结果。 */
sealed class PageDeleteResult {
    data class Success(
        val deletedPage: PageEntity,
        val pages: List<PageEntity>,
        val nextIndex: Int,
    ) : PageDeleteResult()

    data class Error(val message: String) : PageDeleteResult()
}
