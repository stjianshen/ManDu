package com.linxi.mandu.data.library

/**
 * 续读位置解析（纯逻辑，便于单元测试）。
 *
 * 规则：
 * 1. 从未读（无页标识）→ 第 0 页；
 * 2. 上次的页标识仍存在 → 该页（不调整）；
 * 3. 页标识已不存在（被删/重命名）→ 用上次页码夹取到合法范围，标记得调整过。
 */
object ResumeResolver {

    data class Result(val index: Int, val adjusted: Boolean)

    fun resolve(entryPaths: List<String>, lastReadEntry: String?, lastReadPage: Int): Result {
        if (entryPaths.isEmpty()) return Result(0, false)
        if (lastReadEntry.isNullOrBlank()) return Result(0, false)
        val found = entryPaths.indexOf(lastReadEntry)
        if (found >= 0) return Result(found, false)
        val clamped = lastReadPage.coerceIn(0, entryPaths.size - 1)
        return Result(clamped, true)
    }
}
