package com.linxi.mandu.data.library

import com.linxi.mandu.data.archive.Archives
import com.linxi.mandu.data.db.AppDatabase
import com.linxi.mandu.data.db.BOOK_STATUS_EMPTY
import com.linxi.mandu.data.db.BOOK_STATUS_MISSING
import com.linxi.mandu.data.db.BOOK_STATUS_OK
import com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION
import com.linxi.mandu.data.db.BOOK_TYPE_COMIC
import com.linxi.mandu.data.db.BookEntity
import com.linxi.mandu.data.db.PageEntity
import com.linxi.mandu.data.db.ScanIgnoreEntity
import com.linxi.mandu.data.db.SourceEntity
import com.linxi.mandu.data.password.PasswordCipher
import com.linxi.mandu.data.password.SecretsRepository
import com.linxi.mandu.data.reader.PageStore
import com.linxi.mandu.data.scanner.ImageFiles
import com.linxi.mandu.data.scanner.LibraryScanner
import com.linxi.mandu.data.scanner.NaturalOrder
import com.linxi.mandu.data.scanner.ScanProgress
import com.linxi.mandu.data.scanner.ScanReport
import com.linxi.mandu.data.settings.SettingsRepository
import androidx.room.withTransaction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

/** 打开一本书所需的全部数据。 */
data class OpenPlan(
    val book: BookEntity,
    val pages: List<PageEntity>,
    /** 建议续读的页索引（已按最新页列表校正）。 */
    val resumeIndex: Int,
    /** 上次阅读位置已失效、被就近调整过。 */
    val adjusted: Boolean,
)

/** 删除书籍的结果，用于给用户提示。 */
data class DeleteOutcome(
    val removedBooks: Int,
    val deletedFiles: Int,
    /** 与来源根目录重合、为安全起见未删除的文件项数。 */
    val skippedRoots: Int,
    val failed: Int,
) {
    fun summary(): String = buildString {
        append("已删除 $removedBooks 本")
        if (deletedFiles > 0) append("，$deletedFiles 项移入回收站")
        if (skippedRoots > 0) append("；$skippedRoots 项是来源根目录，已跳过")
        if (failed > 0) append("；$failed 项移动失败（可能没有文件访问权限）")
    }
}

/** 删除前的影响范围预览（确认弹窗用）。 */
data class DeletePreview(
    /** 会被移除索引的书目总数（合集连同成员）。 */
    val books: Int,
    /** 其中的漫画数量（不含合集节点）。 */
    val comics: Int,
    /** 其中的合集数量。 */
    val collections: Int,
    val pages: Int,
    val sizeBytes: Long,
    /** 与来源根目录重合、会被跳过的项数。 */
    val skippedRoots: Int,
    /** 受影响路径样例（最多 6 条，首条通常是选中项本身）。 */
    val samplePaths: List<String>,
)

class LibraryRepository(
    private val db: AppDatabase,
    private val settings: SettingsRepository,
    private val secrets: SecretsRepository,
    private val pageStore: PageStore,
) {

    val sources: Flow<List<SourceEntity>> = db.sourceDao().flowAll()

    /** 扫描与删除互斥：避免扫描进行中删掉文件夹后又被扫描重新写回索引。 */
    private val scanMutex = Mutex()

    /** 所有来源根目录（回收站/删除保护用）。 */
    suspend fun sourceRoots(): List<String> = db.sourceDao().all().map { it.path }

    fun allBooks(): Flow<List<BookEntity>> = db.bookDao().flowAll()

    fun childrenOf(path: String): Flow<List<BookEntity>> = db.bookDao().flowChildren(path)

    fun ignoredFor(sourceId: Long): Flow<List<ScanIgnoreEntity>> = db.scanIgnoreDao().flowBySource(sourceId)

    suspend fun findSourceByPath(path: String): Long? =
        db.sourceDao().all().firstOrNull { it.path == path }?.id

    suspend fun addSource(name: String, path: String): Long {
        findSourceByPath(path)?.let { return it }
        return db.sourceDao().insert(SourceEntity(name = name, path = path))
    }

    suspend fun removeSource(id: Long) {
        val source = db.sourceDao().byId(id) ?: return
        db.bookDao().bySource(id).forEach { pageStore.clearBook(it.id) }
        db.pageDao().deleteBySource(id)
        db.bookDao().deleteBySource(id)
        db.scanIgnoreDao().deleteBySource(id)
        db.sourceDao().deleteById(id)
        pageStore.invalidateCovers()
    }

    /** 只同步来源根目录直属漫画（根书架自动调用）。 */
    suspend fun syncRoot(
        sourceId: Long,
        onProgress: ((ScanProgress) -> Unit)? = null,
    ): ScanReport = scanMutex.withLock {
        withContext(Dispatchers.IO) {
        val source = db.sourceDao().byId(sourceId)
            ?: return@withContext ScanReport(errors = listOf("来源不存在"))
        val secretMap: MutableMap<String, CharArray?> = HashMap()
        for (secret in db.archiveSecretDao().all()) {
            secretMap[secret.archivePath] = PasswordCipher.decrypt(secret.passwordCipher)
        }
        val defaultPassword = PasswordCipher.decrypt(source.defaultPasswordCipher)
        val scanner = LibraryScanner(
            db = db,
            passwordFor = { path -> secretMap[path] ?: defaultPassword },
            onDeleteBook = { id -> pageStore.clearBook(id) },
        )
        val report = scanner.scanRoot(source, onProgress)
        if (report.booksAdded > 0 || report.booksUpdated > 0 || report.booksMissing > 0) {
            pageStore.invalidateCovers()
        }
        report
        }
    }

    /** 只同步某个文件夹子树（进入文件夹时自动调用）。 */
    suspend fun syncFolder(
        folderPath: String,
        onProgress: ((ScanProgress) -> Unit)? = null,
    ): ScanReport = scanMutex.withLock {
        withContext(Dispatchers.IO) {
        val book = db.bookDao().byPathAny(folderPath)
            ?: return@withContext ScanReport(errors = listOf("文件夹索引不存在"))
        val source = db.sourceDao().byId(book.sourceId)
            ?: return@withContext ScanReport(errors = listOf("来源不存在"))
        val secretMap: MutableMap<String, CharArray?> = HashMap()
        for (secret in db.archiveSecretDao().all()) {
            secretMap[secret.archivePath] = PasswordCipher.decrypt(secret.passwordCipher)
        }
        val defaultPassword = PasswordCipher.decrypt(source.defaultPasswordCipher)
        val scanner = LibraryScanner(
            db = db,
            passwordFor = { path -> secretMap[path] ?: defaultPassword },
            onDeleteBook = { id -> pageStore.clearBook(id) },
        )
        val report = scanner.scanLevelFolder(source, folderPath, onProgress)
        if (report.booksAdded > 0 || report.booksUpdated > 0 || report.booksMissing > 0) {
            pageStore.invalidateCovers()
        }
        report
        }
    }

    /** 深度扫描某个文件夹子树（长按「重新扫描此文件夹」用，会递归该文件夹内的子目录）。 */
    suspend fun scanFolderDeep(
        folderPath: String,
        onProgress: ((ScanProgress) -> Unit)? = null,
    ): ScanReport = scanMutex.withLock {
        withContext(Dispatchers.IO) {
        val book = db.bookDao().byPathAny(folderPath)
            ?: return@withContext ScanReport(errors = listOf("文件夹索引不存在"))
        val source = db.sourceDao().byId(book.sourceId)
            ?: return@withContext ScanReport(errors = listOf("来源不存在"))
        val secretMap: MutableMap<String, CharArray?> = HashMap()
        for (secret in db.archiveSecretDao().all()) {
            secretMap[secret.archivePath] = PasswordCipher.decrypt(secret.passwordCipher)
        }
        val defaultPassword = PasswordCipher.decrypt(source.defaultPasswordCipher)
        val scanner = LibraryScanner(
            db = db,
            passwordFor = { path -> secretMap[path] ?: defaultPassword },
            onDeleteBook = { id -> pageStore.clearBook(id) },
        )
        val report = scanner.scanFolder(source, folderPath, onProgress)
        if (report.booksAdded > 0 || report.booksUpdated > 0 || report.booksMissing > 0) {
            pageStore.invalidateCovers()
        }
        report
        }
    }

    suspend fun scanSource(
        sourceId: Long,
        onProgress: ((ScanProgress) -> Unit)? = null,
    ): ScanReport = scanMutex.withLock {
        withContext(Dispatchers.IO) {
        val source = db.sourceDao().byId(sourceId)
            ?: return@withContext ScanReport(errors = listOf("来源不存在"))
        val secretMap: MutableMap<String, CharArray?> = HashMap()
        for (secret in db.archiveSecretDao().all()) {
            secretMap[secret.archivePath] = PasswordCipher.decrypt(secret.passwordCipher)
        }
        val defaultPassword = PasswordCipher.decrypt(source.defaultPasswordCipher)
        val scanner = LibraryScanner(
            db = db,
            passwordFor = { path -> secretMap[path] ?: defaultPassword },
            onDeleteBook = { id -> pageStore.clearBook(id) },
        )
        val report = scanner.scan(source, onProgress)
        if (report.booksAdded > 0 || report.booksUpdated > 0 || report.booksMissing > 0) {
            pageStore.invalidateCovers()
        }
        report
        }
    }

    suspend fun deleteBook(bookId: Long, deleteFiles: Boolean = false): DeleteOutcome =
        deleteBooks(listOf(bookId), deleteFiles)

    /**
     * 删除书目：可选连同本地文件一起删除。
     * - 合集连同其所有成员一起删；
     * - 文件删除受 [BookDeletion] 保护：来源根目录绝不删；
     * - 同时清理页缓存、缩略图、封面、书签、压缩包密码记录。
     */
    suspend fun deleteBooks(bookIds: Collection<Long>, deleteFiles: Boolean): DeleteOutcome =
        scanMutex.withLock {
        withContext(Dispatchers.IO) {
            if (bookIds.isEmpty()) return@withContext DeleteOutcome(0, 0, 0, 0)
            val bookDao = db.bookDao()
            val all = bookDao.all()
            val byId = all.associateBy { it.id }
            val roots = db.sourceDao().all().map { it.path }

            val victims = expandVictims(all, byId, bookIds)
            val targets = victims.values.toList()
            val plan = BookDeletion.plan(targets.map { it.path }, roots)
            val skipped = plan.skippedRoots.toSet()
            // 与来源根目录重合的书目既不删文件，也不移除索引：否则下次扫描又会冒出来
            val removable = if (deleteFiles) {
                targets.filter { BookDeletion.normalize(it.path) !in skipped }
            } else {
                targets
            }

            var movedToTrash = 0
            var failed = 0
            val failedPaths = mutableListOf<String>()
            if (deleteFiles) {
                for (path in BookDeletion.plan(removable.map { it.path }, roots).paths) {
                    // 只移动目标本身，绝不动它的上级目录：删子文件夹不能连带把父文件夹删掉
                    if (TrashStore.move(path, roots)) {
                        movedToTrash++
                    } else {
                        failed++
                        failedPaths += path
                    }
                }
            }

            // 移动失败的书目保留索引（否则文件还在、书架却没了，下次扫描又冒出来）
            val removed = if (deleteFiles) {
                removable.filter { book ->
                    failedPaths.none { fp ->
                        BookDeletion.normalize(book.path) == BookDeletion.normalize(fp) ||
                            BookDeletion.isUnder(book.path, fp)
                    }
                }
            } else {
                removable
            }

            val removedIds = removed.map { it.id }.toSet()
            // 索引必须一起提交：避免删到一半让书架留下半本书/半个合集
            db.withTransaction {
                for (book in removed) {
                    db.pageDao().deleteByBook(book.id)
                    db.bookmarkDao().deleteByBook(book.id)
                    if (!File(book.path).isDirectory) db.archiveSecretDao().delete(book.path)
                    bookDao.deleteById(book.id)
                }
            }
            for (book in removed) {
                pageStore.clearBook(book.id)
            }

            // 被删项的父合集封面/成员数也要立刻刷新；否则书架上会残留被删文件夹的封面
            val byPath = all.associateBy { it.path }
            val parentIds = mutableSetOf<Long>()
            for (book in removed) {
                var parentPath = book.collectionPath
                val guard = mutableSetOf<String>()
                while (parentPath != null && guard.add(parentPath)) {
                    val parent = byPath[parentPath] ?: break
                    if (parent.id !in removedIds) parentIds += parent.id
                    parentPath = parent.collectionPath
                }
            }
            parentIds.forEach { pageStore.clearCover(it) }
            pageStore.invalidateCovers()

            DeleteOutcome(
                removedBooks = removed.size,
                deletedFiles = movedToTrash,
                skippedRoots = targets.size - removable.size,
                failed = failed,
            )
        }
        }

    /** 删除前统计影响范围：会被移除多少本、多少页、多大，以及涉及的路径样例。 */
    suspend fun previewDelete(bookIds: Collection<Long>): DeletePreview = withContext(Dispatchers.IO) {
        if (bookIds.isEmpty()) return@withContext DeletePreview(0, 0, 0, 0, 0, 0, emptyList())
        val all = db.bookDao().all()
        val byId = all.associateBy { it.id }
        val roots = db.sourceDao().all().map { it.path }
        val targets = expandVictims(all, byId, bookIds).values.toList()
        val plan = BookDeletion.plan(targets.map { it.path }, roots)
        val skipped = plan.skippedRoots.toSet()
        val removable = targets.filter { BookDeletion.normalize(it.path) !in skipped }
        DeletePreview(
            books = removable.size,
            comics = removable.count { it.type != BOOK_TYPE_COLLECTION },
            collections = removable.count { it.type == BOOK_TYPE_COLLECTION },
            pages = removable.sumOf { it.pageCount },
            sizeBytes = removable.sumOf { it.sizeBytes },
            skippedRoots = targets.size - removable.size,
            samplePaths = removable.map { it.path }.take(6),
        )
    }

    /** 展开要处理的书目：合集连同其 `path/` 子树全部成员。 */
    private fun expandVictims(
        all: List<BookEntity>,
        byId: Map<Long, BookEntity>,
        bookIds: Collection<Long>,
    ): LinkedHashMap<Long, BookEntity> {
        val victims = LinkedHashMap<Long, BookEntity>()
        for (id in bookIds) {
            val book = byId[id] ?: continue
            if (book.type == BOOK_TYPE_COLLECTION) {
                all.filter {
                    it.sourceId == book.sourceId &&
                        (it.path == book.path || BookDeletion.isUnder(it.path, book.path))
                }.forEach { victims[it.id] = it }
            } else {
                victims[book.id] = book
            }
        }
        return victims
    }

    suspend fun cleanMissing() = withContext(Dispatchers.IO) {
        db.bookDao().missingBooks().forEach { pageStore.clearBook(it.id) }
        db.pageDao().deletePagesOfMissing()
        db.bookDao().deleteMissing()
        pageStore.invalidateCovers()
    }

    /**
     * 校验一本书的页列表与磁盘/压缩包是否一致，不一致则更新数据库。
     * 需要密码的压缩包会抛 PasswordRequiredException，由 UI 弹密码框。
     */
    suspend fun revalidateBook(book: BookEntity): BookEntity = withContext(Dispatchers.IO) {
        val fresh = db.bookDao().byId(book.id) ?: return@withContext book
        val bookFile = File(fresh.path)
        if (!bookFile.exists()) {
            db.bookDao().update(fresh.copy(status = BOOK_STATUS_MISSING))
            return@withContext db.bookDao().byId(book.id)!!
        }

        val newPages: List<PageEntity>
        if (bookFile.isDirectory) {
            val images = bookFile.listFiles()?.filter { it.isFile && ImageFiles.isImage(it.name) }.orEmpty()
            val sorted = images.sortedWith(Comparator { a, b -> NaturalOrder.compareNames(a.name, b.name) })
            newPages = sorted.mapIndexed { index, f ->
                PageEntity(fresh.id, index, f.absolutePath, ImageFiles.mimeOf(f.name), f.length())
            }
        } else {
            val source = db.sourceDao().byId(fresh.sourceId)
                ?: throw IllegalStateException("来源记录丢失")
            val password = secrets.passwordForArchive(source, fresh.path)
            val entries = Archives.open(bookFile, password).use { reader ->
                reader.entries
                    .filter { !it.isDirectory && ImageFiles.isImage(it.name) }
                    .sortedWith(compareBy(NaturalOrder.pathComparator) { it.name })
            }
            newPages = entries.mapIndexed { index, e ->
                PageEntity(fresh.id, index, e.name, ImageFiles.mimeOf(e.name), e.size)
            }
        }

        val old = db.pageDao().byBook(fresh.id)
        val same = old.size == newPages.size &&
            old.zip(newPages).all { (a, b) -> a.entryPath == b.entryPath && a.size == b.size }
        if (!same) {
            db.pageDao().deleteByBook(fresh.id)
            if (newPages.isNotEmpty()) db.pageDao().insertAll(newPages)
            db.bookDao().updatePageCountAndStatus(
                fresh.id,
                newPages.size,
                if (newPages.isEmpty()) BOOK_STATUS_EMPTY else BOOK_STATUS_OK,
            )
            // 页被删/重命名后，把库里的续读进度夹到有效范围，避免书架进度条出现 5/4、下次打开落空
            if (fresh.lastReadTime > 0) {
                val resume = ResumeResolver.resolve(
                    entryPaths = newPages.map { it.entryPath },
                    lastReadEntry = fresh.lastReadEntry,
                    lastReadPage = fresh.lastReadPage,
                )
                val entry = newPages.getOrNull(resume.index)?.entryPath
                if (entry != null && (entry != fresh.lastReadEntry || resume.index != fresh.lastReadPage)) {
                    db.bookDao().updateProgress(fresh.id, entry, resume.index, fresh.lastReadTime)
                }
            }
            // 页列表变化后封面也要重做；父合集的选择可能正是这本书
            pageStore.clearCover(fresh.id)
            var parentPath = fresh.collectionPath
            val guard = mutableSetOf<String>()
            while (parentPath != null && guard.add(parentPath)) {
                val parent = db.bookDao().byPathAny(parentPath)
                if (parent != null) pageStore.clearCover(parent.id)
                parentPath = parent?.collectionPath
            }
            pageStore.invalidateCovers()
        }

        db.bookDao().byId(book.id)!!
    }

    /**
     * 打开书籍前的准备：
     * - 校验页列表（外部删改文件后自动同步）；
     * - 计算续读位置（按「页标识」映射，失效则夹取/就近）。
     */
    suspend fun planOpen(bookId: Long): OpenPlan = withContext(Dispatchers.IO) {
        val book0 = db.bookDao().byId(bookId) ?: throw IllegalStateException("书籍不存在")
        val book = revalidateBook(book0)
        val pages = db.pageDao().byBook(book.id)
        if (pages.isEmpty()) throw IllegalStateException("没有可显示的页面")

        val resume = ResumeResolver.resolve(
            entryPaths = pages.map { it.entryPath },
            lastReadEntry = book.lastReadEntry,
            lastReadPage = book.lastReadPage,
        )
        OpenPlan(book = book, pages = pages, resumeIndex = resume.index, adjusted = resume.adjusted)
    }

    suspend fun saveProgress(bookId: Long, entryPath: String?, pageIndex: Int) {
        db.bookDao().updateProgress(bookId, entryPath, pageIndex, System.currentTimeMillis())
    }

    /**
     * 删除文件夹漫画的当前页：
     * - 只支持图片文件夹（压缩包/RAR/7Z 等不做重打包，避免损坏原包）；
     * - 直接删除磁盘图片，失败/路径越界都不动数据库；
     * - 成功后重排页索引、同步书签/进度/页数/体积，并清掉该书的页/缩略图/封面缓存。
     */
    suspend fun deleteFolderPage(bookId: Long, pageIndex: Int): PageDeleteResult = scanMutex.withLock {
        withContext(Dispatchers.IO) {
        val book = db.bookDao().byId(bookId)
            ?: return@withContext PageDeleteResult.Error("书籍不存在")
        if (book.type != BOOK_TYPE_COMIC) {
            return@withContext PageDeleteResult.Error("只能删除单本漫画的页面")
        }
        val bookDir = File(book.path)
        if (!bookDir.isDirectory) {
            return@withContext PageDeleteResult.Error("压缩包暂不支持删除单页；请删除整本或使用文件夹漫画")
        }
        val oldPages = db.pageDao().byBook(bookId)
        val plan = PageDeletion.plan(oldPages, pageIndex, book.lastReadEntry, book.lastReadPage)
            ?: return@withContext PageDeleteResult.Error(
                if (oldPages.size <= 1) "这是最后一页，至少保留一页；要删除整本请用左侧垃圾桶" else "页索引无效",
            )

        val canonicalBookDir = runCatching { bookDir.canonicalFile }.getOrNull()
            ?: return@withContext PageDeleteResult.Error("漫画目录路径无效")
        val pageFile = runCatching { File(plan.deleted.entryPath).canonicalFile }.getOrNull()
            ?: return@withContext PageDeleteResult.Error("页面路径无效")
        if (pageFile.parentFile != canonicalBookDir ||
            !pageFile.path.startsWith(canonicalBookDir.path + File.separator) ||
            !pageFile.isFile
        ) {
            return@withContext PageDeleteResult.Error("页面文件不在漫画目录内或已丢失")
        }
        if (!pageFile.delete()) {
            return@withContext PageDeleteResult.Error("删除文件失败：${pageFile.name}")
        }

        try {
            db.withTransaction {
                db.pageDao().deleteByBook(bookId)
                db.pageDao().insertAll(plan.remaining)
                db.bookmarkDao().deleteForDeletedPage(bookId, plan.deleted.entryPath, pageIndex)
                db.bookmarkDao().shiftAfterPage(bookId, pageIndex)
                db.bookDao().updateAfterPageDelete(
                    id = bookId,
                    pageCount = plan.remaining.size,
                    sizeBytes = (book.sizeBytes - plan.deleted.size).coerceAtLeast(0),
                    modified = System.currentTimeMillis(),
                    status = BOOK_STATUS_OK,
                )
                db.bookDao().updateProgress(
                    bookId,
                    plan.progressEntry,
                    plan.progressIndex,
                    book.lastReadTime,
                )
            }
        } catch (e: Exception) {
            return@withContext PageDeleteResult.Error("更新索引失败：${e.message}（文件已删除，重新扫描可修复）")
        }
        pageStore.clearBook(bookId)
        book.collectionPath?.let { parentPath ->
            var p: String? = parentPath
            val guard = mutableSetOf<String>()
            while (p != null && guard.add(p)) {
                val parent = db.bookDao().byPathAny(p)
                if (parent != null && parent.id != bookId) pageStore.clearCover(parent.id)
                p = parent?.collectionPath
            }
        }
        pageStore.invalidateCovers()
        PageDeleteResult.Success(plan.deleted, plan.remaining, plan.nextIndex)
        }
    }

    suspend fun bookmarks(bookId: Long) = db.bookmarkDao().byBook(bookId)

    suspend fun addBookmark(bookId: Long, page: PageEntity, note: String = "") {
        db.bookmarkDao().insert(
            com.linxi.mandu.data.db.BookmarkEntity(
                bookId = bookId,
                pageIndex = page.index,
                entryPath = page.entryPath,
                note = note,
            )
        )
    }

    suspend fun removeBookmark(bookmarkId: Long) {
        db.bookmarkDao().delete(bookmarkId)
    }

    suspend fun book(bookId: Long): BookEntity? = db.bookDao().byId(bookId)

    suspend fun mostRecentlyRead(): BookEntity? = db.bookDao().mostRecentlyRead()

    /**
     * 上次停留的文件夹是否仍然有效：
     * 合集本身还在，或库里还有归属于该路径的子项（文件夹卡片被删但书还在的过渡态）。
     * 冷启动恢复书架位置前用它兜底，避免落进一个空文件夹。
     */
    suspend fun collectionExists(path: String): Boolean = withContext(Dispatchers.IO) {
        val entity = db.bookDao().byPathAny(path)
        if (entity?.type == BOOK_TYPE_COLLECTION) return@withContext true
        db.bookDao().children(path).isNotEmpty()
    }

    suspend fun recentBooks(limit: Int = 20): List<BookEntity> = db.bookDao().recentlyRead(limit)

    suspend fun pagesOf(bookId: Long): List<PageEntity> = db.pageDao().byBook(bookId)

    /** 同一来源、同一层级的相邻书籍（用于阅读器「上一本/下一本」）。 */
    suspend fun siblingBook(book: BookEntity, delta: Int): BookEntity? = withContext(Dispatchers.IO) {
        val all = db.bookDao().bySource(book.sourceId)
        SiblingSelector.pick(all, book.id, delta) ?: run {
            // 回退：忽略层级，按标题自然序在同一来源内找相邻本
            val sorted = all
                .filter {
                    it.type != com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION &&
                        it.status == com.linxi.mandu.data.db.BOOK_STATUS_OK
                }
                .sortedWith { a, b -> com.linxi.mandu.data.scanner.NaturalOrder.compareNames(a.title, b.title) }
            val idx = sorted.indexOfFirst { it.id == book.id }
            if (idx < 0) null else sorted.getOrNull(idx + delta)
        }
    }

    /** 验证并记录压缩包密码；成功后自动刷新页列表。 */
    suspend fun unlockArchive(book: BookEntity, password: CharArray): Boolean = withContext(Dispatchers.IO) {
        val ok = try {
            Archives.open(File(book.path), password).use { reader ->
                val first = reader.entries.firstOrNull { !it.isDirectory }
                if (first == null) false
                else {
                    reader.openEntry(first.name, password).use { input -> input.read(); true }
                }
            }
        } catch (e: Exception) {
            false
        }
        if (ok) {
            val remember = runCatching { settings.settings.first().rememberPasswords }.getOrDefault(true)
            if (remember) secrets.saveArchivePassword(book.path, book.sourceId, password)
            runCatching {
                val refreshed = revalidateBook(book)
                if (refreshed.needsPassword) {
                    db.bookDao().update(refreshed.copy(needsPassword = false))
                }
            }
        }
        ok
    }

    /** 设置「来源默认密码」并重扫该来源（可选）。 */
    suspend fun saveSourceDefaultPassword(sourceId: Long, password: CharArray?) {
        secrets.saveSourceDefault(sourceId, password)
    }
}
