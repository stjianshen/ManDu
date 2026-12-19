package com.linxi.mandu.data.scanner

import com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION
import com.linxi.mandu.data.db.BOOK_TYPE_COMIC

/** 扫描出的页（未入库）。 */
data class ScannedPage(
    val index: Int,
    val entryPath: String,
    val mime: String,
    val size: Long,
)

/** 扫描出的一本书/一个合集（未入库）。 */
data class ScannedBook(
    val title: String,
    val type: String,
    val path: String,
    val collectionPath: String?,
    val isEncrypted: Boolean,
    val needsPassword: Boolean,
    val pages: List<ScannedPage>,
    val sizeBytes: Long,
    val dateModified: Long,
)

data class ScannedIgnore(
    val path: String,
    val reason: String,
    val detail: String = "",
)

data class ScanReport(
    val booksAdded: Int = 0,
    val booksUpdated: Int = 0,
    val booksMissing: Int = 0,
    val ignored: Int = 0,
    val pages: Int = 0,
    val errors: List<String> = emptyList(),
) {
    fun summary(): String {
        val parts = mutableListOf<String>()
        if (booksAdded > 0) parts += "新增 $booksAdded"
        if (booksUpdated > 0) parts += "更新 $booksUpdated"
        if (booksMissing > 0) parts += "移除失效 $booksMissing"
        if (ignored > 0) parts += "忽略 $ignored"
        if (pages > 0) parts += "页 $pages"
        if (errors.isNotEmpty()) parts += "错误 ${errors.size}"
        return parts.joinToString("，").ifEmpty { "无变化" }
    }
}

/** 扫描忽略原因常量。 */
object IgnoreReason {
    const val ENCRYPTED = "ENCRYPTED"
    const val UNSUPPORTED = "UNSUPPORTED"
    const val CORRUPT = "CORRUPT"
    const val EMPTY = "EMPTY"
    const val RAR5 = "RAR5"
    const val READ_ERROR = "READ_ERROR"
}

@Suppress("unused")
private val typeConstants = listOf(BOOK_TYPE_COMIC, BOOK_TYPE_COLLECTION)
