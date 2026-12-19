package com.linxi.mandu.data.scanner

import com.linxi.mandu.data.db.AppDatabase
import com.linxi.mandu.data.db.BOOK_STATUS_EMPTY
import com.linxi.mandu.data.db.BOOK_STATUS_MISSING
import com.linxi.mandu.data.db.BOOK_STATUS_OK
import com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION
import com.linxi.mandu.data.db.BookEntity
import com.linxi.mandu.data.db.PageEntity
import com.linxi.mandu.data.db.ScanIgnoreEntity
import com.linxi.mandu.data.db.SourceEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 书库扫描器：目录遍历（[DirectoryWalker]）+ 入库（Room）。
 * 「如何定义一本漫画」的规则见 [DirectoryWalker]。
 */
class LibraryScanner(
    private val db: AppDatabase,
    private val passwordFor: (String) -> CharArray? = { null },
    /** 删除失效书目时同时清理页面/封面/缩略图缓存。 */
    private val onDeleteBook: suspend (Long) -> Unit = {},
) {

    suspend fun scan(
        source: SourceEntity,
        onProgress: ((ScanProgress) -> Unit)? = null,
    ): ScanReport = withContext(Dispatchers.IO) {
        val root = File(source.path)
        if (!root.isDirectory) {
            return@withContext ScanReport(errors = listOf("来源目录不存在: ${source.path}"))
        }
        val existing = db.bookDao().bySource(source.id).associateBy { it.path }
        val walker = DirectoryWalker(
            passwordFor = passwordFor,
            isUnchanged = { path, modified, size ->
                existing[path]?.let {
                    it.dateModified == modified && it.sizeBytes == size &&
                        (it.pageCount > 0 || it.needsPassword)
                } == true
            },
            onProgress = { progress ->
                onProgress?.invoke(
                    progress.copy(
                        sourceName = source.name,
                        sourcePath = source.path,
                    )
                )
            },
        )
        val result = try {
            walker.walk(root)
        } catch (e: Exception) {
            return@withContext ScanReport(errors = listOf("扫描失败: ${e.message}"))
        }
        persist(source, result)
    }

    /** 只扫描来源根目录直属漫画（不递归纯文件夹合集）。 */
    suspend fun scanRoot(
        source: SourceEntity,
        onProgress: ((ScanProgress) -> Unit)? = null,
    ): ScanReport = withContext(Dispatchers.IO) {
        val root = File(source.path)
        if (!root.isDirectory) {
            return@withContext ScanReport(errors = listOf("来源目录不存在: ${source.path}"))
        }
        val existing = db.bookDao().bySource(source.id).associateBy { it.path }
        val walker = DirectoryWalker(
            passwordFor = passwordFor,
            isUnchanged = { path, modified, size ->
                existing[path]?.let {
                    it.dateModified == modified && it.sizeBytes == size &&
                        (it.pageCount > 0 || it.needsPassword)
                } == true
            },
            onProgress = { progress ->
                onProgress?.invoke(
                    progress.copy(sourceName = source.name, sourcePath = source.path)
                )
            },
        )
        val result = try {
            walker.scanLevel(root, null)
        } catch (e: Exception) {
            return@withContext ScanReport(errors = listOf("扫描失败: ${e.message}"))
        }
        persistLevel(source, result, source.path)
    }

    /** 只扫描当前文件夹的一层（不递归）。 */
    suspend fun scanLevelFolder(
        source: SourceEntity,
        folderPath: String,
        onProgress: ((ScanProgress) -> Unit)? = null,
    ): ScanReport = withContext(Dispatchers.IO) {
        val root = File(folderPath)
        if (!root.isDirectory) {
            return@withContext ScanReport(errors = listOf("文件夹不存在: $folderPath"))
        }
        val existing = db.bookDao().bySource(source.id).associateBy { it.path }
        val walker = DirectoryWalker(
            passwordFor = passwordFor,
            isUnchanged = { path, modified, size ->
                existing[path]?.let {
                    it.dateModified == modified && it.sizeBytes == size &&
                        (it.pageCount > 0 || it.needsPassword)
                } == true
            },
            onProgress = { progress ->
                onProgress?.invoke(progress.copy(sourceName = source.name, sourcePath = source.path))
            },
        )
        val result = try {
            walker.scanLevel(root, folderPath)
        } catch (e: Exception) {
            return@withContext ScanReport(errors = listOf("扫描失败: ${e.message}"))
        }
        persistLevel(source, result, folderPath)
    }

    private suspend fun persistLevel(
        source: SourceEntity,
        result: WalkResult,
        rootPath: String,
    ): ScanReport = withContext(Dispatchers.IO) {
        val bookDao = db.bookDao()
        val pageDao = db.pageDao()
        val existing = bookDao.bySource(source.id).associateBy { it.path }
        val scanned = result.books.mapTo(HashSet()) { it.path }
        val unchanged = result.unchanged
        var added = 0
        var updated = 0
        var removed = 0
        var pagesTotal = 0
        val now = System.currentTimeMillis()

        for (sb in result.books) {
            val old = existing[sb.path]
            val bookId: Long
            if (old == null) {
                bookId = bookDao.insert(
                    BookEntity(
                        title = sb.title,
                        type = sb.type,
                        sourceId = source.id,
                        path = sb.path,
                        collectionPath = sb.collectionPath,
                        isEncrypted = sb.isEncrypted,
                        needsPassword = sb.needsPassword,
                        pageCount = sb.pages.size,
                        sizeBytes = sb.sizeBytes,
                        dateModified = sb.dateModified,
                    )
                )
                added++
            } else {
                bookId = old.id
                bookDao.update(
                    old.copy(
                        title = sb.title,
                        type = sb.type,
                        collectionPath = sb.collectionPath,
                        isEncrypted = sb.isEncrypted,
                        needsPassword = sb.needsPassword,
                        pageCount = if (sb.type == BOOK_TYPE_COLLECTION) 0 else sb.pages.size,
                        sizeBytes = sb.sizeBytes,
                        dateModified = sb.dateModified,
                        status = BOOK_STATUS_OK,
                    )
                )
                updated++
            }
            if (sb.type != BOOK_TYPE_COLLECTION && sb.pages.isNotEmpty()) {
                val fresh = sb.pages.map { PageEntity(bookId, it.index, it.entryPath, it.mime, it.size) }
                val oldPages = pageDao.byBook(bookId)
                val same = oldPages.size == fresh.size &&
                    oldPages.zip(fresh).all { (a, b) -> a.entryPath == b.entryPath && a.size == b.size }
                if (!same) {
                    pageDao.deleteByBook(bookId)
                    pageDao.insertAll(fresh)
                    pagesTotal += fresh.size
                }
            }
        }

        // 文件没变但归属变了（例如从散落变成合集成员）：只修 collectionPath，不重建页列表
        for ((path, collectionPath) in unchanged) {
            val old = existing[path] ?: continue
            if (old.collectionPath != collectionPath) bookDao.update(old.copy(collectionPath = collectionPath))
        }

        // 只处理当前目录直属项的删除；删除直属合集时连带其子树索引/缓存
        val direct = existing.values.filter {
            File(it.path).parentFile?.absolutePath == rootPath
        }
        for (old in direct) {
            if (old.path in scanned || old.path in unchanged) continue
            val victims = existing.values.filter {
                it.path == old.path || it.path.startsWith("${old.path}/")
            }
            for (v in victims) {
                pageDao.deleteByBook(v.id)
                bookDao.deleteById(v.id)
                onDeleteBook(v.id)
            }
            removed++
        }
        db.sourceDao().markScanned(source.id, now)
        return@withContext ScanReport(
            booksAdded = added,
            booksUpdated = updated,
            booksMissing = removed,
            ignored = 0,
            pages = pagesTotal,
        )
    }

    /** 只扫描某个文件夹的子树（当前目录），并用它的路径作为 collectionPath。 */
    suspend fun scanFolder(
        source: SourceEntity,
        folderPath: String,
        onProgress: ((ScanProgress) -> Unit)? = null,
    ): ScanReport = withContext(Dispatchers.IO) {
        val root = File(folderPath)
        if (!root.isDirectory) {
            return@withContext ScanReport(errors = listOf("文件夹不存在: $folderPath"))
        }
        val existing = db.bookDao().bySource(source.id).associateBy { it.path }
        val walker = DirectoryWalker(
            passwordFor = passwordFor,
            isUnchanged = { path, modified, size ->
                existing[path]?.let {
                    it.dateModified == modified && it.sizeBytes == size &&
                        (it.pageCount > 0 || it.needsPassword)
                } == true
            },
            onProgress = { progress ->
                onProgress?.invoke(
                    progress.copy(
                        sourceName = source.name,
                        sourcePath = source.path,
                    )
                )
            },
        )
        val raw = try {
            walker.walk(root)
        } catch (e: Exception) {
            return@withContext ScanReport(errors = listOf("扫描失败: ${e.message}"))
        }
        val rootPath = root.absolutePath
        val result = raw.copy(
            books = raw.books
                .filter { it.path != rootPath }
                .map { book ->
                    if (book.collectionPath == null) book.copy(collectionPath = rootPath) else book
                },
            // 未变化项也要把归属改成这个文件夹（深层扫描时它们原本散落在上层）
            unchanged = raw.unchanged.mapValues { (_, path) -> path ?: rootPath },
        )
        persist(source, result, scopePath = rootPath)
    }

    private suspend fun persist(
        source: SourceEntity,
        result: WalkResult,
        scopePath: String? = null,
        rootOnly: Boolean = false,
    ): ScanReport {
        val bookDao = db.bookDao()
        val pageDao = db.pageDao()
        val ignoreDao = db.scanIgnoreDao()

        val existing = bookDao.bySource(source.id).associateBy { it.path }
        val unchangedPaths = result.unchanged
        var added = 0
        var updated = 0
        var missing = 0
        var pagesTotal = 0
        val now = System.currentTimeMillis()

        for (sb in result.books) {
            if (sb.path in unchangedPaths) continue
            val old = existing[sb.path]
            val bookId: Long
            if (old == null) {
                bookId = bookDao.insert(
                    BookEntity(
                        title = sb.title,
                        type = sb.type,
                        sourceId = source.id,
                        path = sb.path,
                        collectionPath = sb.collectionPath,
                        isEncrypted = sb.isEncrypted,
                        needsPassword = sb.needsPassword,
                        pageCount = sb.pages.size,
                        sizeBytes = sb.sizeBytes,
                        dateModified = sb.dateModified,
                    )
                )
                added++
            } else {
                bookId = old.id
                val pageCount = if (sb.pages.isEmpty() && sb.needsPassword) old.pageCount else sb.pages.size
                bookDao.update(
                    old.copy(
                        title = sb.title,
                        type = sb.type,
                        collectionPath = sb.collectionPath,
                        isEncrypted = sb.isEncrypted,
                        needsPassword = sb.needsPassword,
                        pageCount = pageCount,
                        sizeBytes = sb.sizeBytes,
                        dateModified = sb.dateModified,
                        status = BOOK_STATUS_OK,
                    )
                )
                updated++
            }

            when {
                sb.type == BOOK_TYPE_COLLECTION -> Unit
                sb.pages.isNotEmpty() -> {
                    val fresh = sb.pages.map { PageEntity(bookId, it.index, it.entryPath, it.mime, it.size) }
                    val oldPages = pageDao.byBook(bookId)
                    val same = oldPages.size == fresh.size &&
                        oldPages.zip(fresh).all { (a, b) ->
                            a.entryPath == b.entryPath && a.size == b.size
                        }
                    if (!same) {
                        pageDao.deleteByBook(bookId)
                        pageDao.insertAll(fresh)
                        pagesTotal += fresh.size
                    }
                }
                !sb.needsPassword -> {
                    pageDao.deleteByBook(bookId)
                    bookDao.updatePageCountAndStatus(bookId, 0, BOOK_STATUS_EMPTY)
                }
            }
        }

        // 文件没变但归属变了（例如从散落变成合集成员）：只修 collectionPath，不重建页列表
        for ((path, collectionPath) in unchangedPaths) {
            val old = existing[path] ?: continue
            if (old.collectionPath != collectionPath) bookDao.update(old.copy(collectionPath = collectionPath))
        }

        // 源文件/文件夹被手动删除：直接删除索引与缓存，不再保留“文件丢失”条目
        val scannedPaths = result.books.mapTo(HashSet()) { it.path }
        existing.values.forEach { old ->
            val inScope = when {
                scopePath == null -> true
                rootOnly -> old.path != scopePath &&
                    File(old.path).parentFile?.absolutePath == scopePath &&
                    old.type != BOOK_TYPE_COLLECTION
                else -> old.path != scopePath &&
                    (old.path.startsWith("$scopePath/") || old.collectionPath == scopePath)
            }
            if (inScope && old.path !in scannedPaths && old.path !in unchangedPaths) {
                pageDao.deleteByBook(old.id)
                bookDao.deleteById(old.id)
                onDeleteBook(old.id)
                missing++
            }
        }

        ignoreDao.deleteBySource(source.id)
        if (result.ignored.isNotEmpty()) {
            ignoreDao.insertAll(
                result.ignored.map {
                    ScanIgnoreEntity(sourceId = source.id, path = it.path, reason = it.reason, detail = it.detail)
                }
            )
        }
        db.sourceDao().markScanned(source.id, now)

        return ScanReport(
            booksAdded = added,
            booksUpdated = updated,
            booksMissing = missing,
            ignored = result.ignored.size,
            pages = pagesTotal,
        )
    }
}
