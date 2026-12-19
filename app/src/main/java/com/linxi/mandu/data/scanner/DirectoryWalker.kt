package com.linxi.mandu.data.scanner

import com.linxi.mandu.data.archive.ArchiveCorruptException
import com.linxi.mandu.data.archive.ArchiveFormatDetector
import com.linxi.mandu.data.archive.Archives
import com.linxi.mandu.data.archive.PasswordRequiredException
import com.linxi.mandu.data.archive.WrongPasswordException
import com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION
import com.linxi.mandu.data.db.BOOK_TYPE_COMIC
import java.io.File

/** 扫描进度（估算/实时计数）。 */
data class ScanProgress(
    val sourceName: String,
    val sourcePath: String,
    val currentPath: String,
    val dirsVisited: Int,
    val filesSeen: Int,
    val booksFound: Int,
    val unchangedSkipped: Int = 0,
)

/** 一次目录扫描的结果（未入库）。 */
data class WalkResult(
    val books: List<ScannedBook>,
    val ignored: List<ScannedIgnore>,
    /**
     * 上次扫描后文件未变化的路径 → 这次应归属的 collectionPath。
     * 未变化时页列表可以跳过重建，但归属（挂在哪个合集下）仍可能要修正。
     */
    val unchanged: Map<String, String?> = emptyMap(),
)

/**
 * 纯逻辑目录遍历：把「如何定义一本漫画」的规则作用于文件系统。
 * 与数据库无关，便于单元测试。
 *
 * @param isUnchanged 若路径的修改时间/大小与上次入库一致，可跳过昂贵的压缩包枚举。
 * @param onProgress 每进入一个目录/发现一批文件时回调。
 */
class DirectoryWalker(
    private val passwordFor: (String) -> CharArray? = { null },
    private val isUnchanged: (path: String, modified: Long, size: Long) -> Boolean = { _, _, _ -> false },
    private val onProgress: (ScanProgress) -> Unit = {},
) {

    fun walk(root: File): WalkResult {
        val books = LinkedHashMap<String, ScannedBook>()
        val ignored = mutableListOf<ScannedIgnore>()
        val unchanged = LinkedHashMap<String, String?>()
        val counter = Counter()
        if (root.isDirectory) {
            scanDir(
                root,
                isRoot = true,
                collectionPath = null,
                out = books,
                ignored = ignored,
                unchanged = unchanged,
                counter = counter,
                root = root,
            )
        }
        return WalkResult(books.values.toList(), ignored, unchanged)
    }

    /** 只扫描一层：直属压缩包、含图片的文件夹、纯文件夹（合集索引，不递归）。 */
    fun scanLevel(root: File, baseCollectionPath: String? = null): WalkResult {
        val books = LinkedHashMap<String, ScannedBook>()
        val ignored = mutableListOf<ScannedIgnore>()
        val unchanged = LinkedHashMap<String, String?>()
        val counter = Counter()
        val children = root.listFiles()?.toList() ?: return WalkResult(emptyList(), emptyList(), emptyMap())
        val archives = children.filter { it.isFile && ArchiveFormatDetector.detect(it) != null }
        // 跳过 . 开头的隐藏目录（例如 .mandu_trash 回收站），不要把回收站当书扫进来
        val dirs = children.filter { it.isDirectory && !it.name.startsWith(".") }
        counter.dirs++
        counter.files += archives.size
        archives.forEach { f ->
            counter.files++
            if (isUnchanged(f.absolutePath, f.lastModified(), f.length())) {
                unchanged[f.absolutePath] = baseCollectionPath
                counter.skipped++
            } else {
                scanArchive(f, baseCollectionPath, ignored)?.let {
                    books[it.path] = it
                    counter.books = books.size
                }
            }
            onProgress(
                ScanProgress(
                    sourceName = root.name,
                    sourcePath = root.absolutePath,
                    currentPath = f.absolutePath,
                    dirsVisited = counter.dirs,
                    filesSeen = counter.files,
                    booksFound = books.size,
                    unchangedSkipped = counter.skipped,
                )
            )
        }
        dirs.forEach { d ->
            val images = d.listFiles()?.filter { it.isFile && ImageFiles.isImage(it.name) }.orEmpty()
            if (images.isEmpty()) {
                // 纯文件夹：只建立合集索引，不递归扫描内容
                books[d.absolutePath] = ScannedBook(
                    title = d.name,
                    type = BOOK_TYPE_COLLECTION,
                    path = d.absolutePath,
                    collectionPath = baseCollectionPath,
                    isEncrypted = false,
                    needsPassword = false,
                    pages = emptyList(),
                    sizeBytes = 0,
                    dateModified = d.lastModified(),
                )
                counter.books = books.size
                return@forEach
            }
            counter.files += images.size
            val folderSize = images.sumOf { it.length() }
            if (isUnchanged(d.absolutePath, d.lastModified(), folderSize)) {
                unchanged[d.absolutePath] = baseCollectionPath
                counter.skipped++
            } else {
                val book = folderComic(d, images, baseCollectionPath)
                books[book.path] = book
                counter.books = books.size
            }
            onProgress(
                ScanProgress(
                    sourceName = root.name,
                    sourcePath = root.absolutePath,
                    currentPath = d.absolutePath,
                    dirsVisited = counter.dirs,
                    filesSeen = counter.files,
                    booksFound = books.size,
                    unchangedSkipped = counter.skipped,
                )
            )
        }
        return WalkResult(books.values.toList(), ignored, unchanged)
    }

    private data class Counter(
        var dirs: Int = 0,
        var files: Int = 0,
        var books: Int = 0,
        var skipped: Int = 0,
    )

    private fun scanDir(
        dir: File,
        isRoot: Boolean,
        collectionPath: String?,
        out: MutableMap<String, ScannedBook>,
        ignored: MutableList<ScannedIgnore>,
        unchanged: MutableMap<String, String?>,
        counter: Counter,
        root: File,
    ) {
        val children = dir.listFiles()?.toList() ?: return
        val archives = children.filter { it.isFile && ArchiveFormatDetector.detect(it) != null }
        val images = children.filter { it.isFile && ImageFiles.isImage(it.name) }
        val dirs = children.filter { it.isDirectory && !it.name.startsWith(".") }

        counter.dirs++
        counter.files += archives.size + images.size
        onProgress(
            ScanProgress(
                sourceName = root.name,
                sourcePath = root.absolutePath,
                currentPath = dir.absolutePath,
                dirsVisited = counter.dirs,
                filesSeen = counter.files,
                booksFound = out.size,
                unchangedSkipped = counter.skipped,
            )
        )

        // 不含直接图片的目录视为合集（与 scanLevel 规则一致）：
        // 里面的压缩包、子文件夹都归到这个合集下面，而不是散落到父级
        val isPack = images.isEmpty() && (archives.isNotEmpty() || dirs.isNotEmpty())

        if (isPack && !isRoot) {
            out[dir.absolutePath] = ScannedBook(
                title = dir.name,
                type = BOOK_TYPE_COLLECTION,
                path = dir.absolutePath,
                collectionPath = collectionPath,
                isEncrypted = false,
                needsPassword = false,
                pages = emptyList(),
                sizeBytes = 0,
                dateModified = dir.lastModified(),
            )
            counter.books = out.size
        }

        val childCollectionPath = if (isPack && !isRoot) dir.absolutePath else collectionPath

        archives.forEach { f ->
            if (isUnchanged(f.absolutePath, f.lastModified(), f.length())) {
                unchanged[f.absolutePath] = childCollectionPath
                counter.skipped++
            } else {
                scanArchive(f, childCollectionPath, ignored)?.let {
                    out[it.path] = it
                    counter.books = out.size
                }
            }
        }

        if (images.isNotEmpty() && !isPack) {
            val folderSize = images.sumOf { it.length() }
            if (isUnchanged(dir.absolutePath, dir.lastModified(), folderSize)) {
                // 文件夹漫画未变化：不重建页列表，直接复用库里已有索引
                unchanged[dir.absolutePath] = childCollectionPath
                counter.skipped++
            } else {
                val book = folderComic(dir, images, childCollectionPath)
                out[book.path] = book
                counter.books = out.size
            }
        }

        dirs.forEach { d ->
            scanDir(
                dir = d,
                isRoot = false,
                collectionPath = childCollectionPath,
                out = out,
                ignored = ignored,
                unchanged = unchanged,
                counter = counter,
                root = root,
            )
        }
    }

    private fun scanArchive(
        file: File,
        collectionPath: String?,
        ignored: MutableList<ScannedIgnore>,
    ): ScannedBook? {
        val title = file.nameWithoutExtension
        val password = passwordFor(file.absolutePath)
        return try {
            Archives.open(file, password).use { reader ->
                val imageEntries = reader.entries
                    .filter { !it.isDirectory && ImageFiles.isImage(it.name) }
                    .sortedWith(compareBy(NaturalOrder.pathComparator) { it.name })
                val pages = imageEntries.mapIndexed { index, entry ->
                    ScannedPage(index, entry.name, ImageFiles.mimeOf(entry.name), entry.size)
                }
                ScannedBook(
                    title = title,
                    type = BOOK_TYPE_COMIC,
                    path = file.absolutePath,
                    collectionPath = collectionPath,
                    isEncrypted = reader.isEncrypted,
                    needsPassword = reader.isEncrypted && pages.isEmpty(),
                    pages = pages,
                    sizeBytes = file.length(),
                    dateModified = file.lastModified(),
                )
            }
        } catch (_: PasswordRequiredException) {
            lockedBook(file, title, collectionPath)
        } catch (_: WrongPasswordException) {
            lockedBook(file, title, collectionPath)
        } catch (e: ArchiveCorruptException) {
            ignored += ScannedIgnore(file.absolutePath, IgnoreReason.CORRUPT, e.message ?: "")
            null
        } catch (e: Exception) {
            ignored += ScannedIgnore(file.absolutePath, IgnoreReason.READ_ERROR, e.message ?: "")
            null
        }
    }

    private fun lockedBook(file: File, title: String, collectionPath: String?): ScannedBook =
        ScannedBook(
            title = title,
            type = BOOK_TYPE_COMIC,
            path = file.absolutePath,
            collectionPath = collectionPath,
            isEncrypted = true,
            needsPassword = true,
            pages = emptyList(),
            sizeBytes = file.length(),
            dateModified = file.lastModified(),
        )

    private fun folderComic(dir: File, images: List<File>, collectionPath: String?): ScannedBook {
        val sorted = images.sortedWith(Comparator { a, b -> NaturalOrder.compareNames(a.name, b.name) })
        val pages = sorted.mapIndexed { index, f ->
            ScannedPage(index, f.absolutePath, ImageFiles.mimeOf(f.name), f.length())
        }
        return ScannedBook(
            title = dir.name,
            type = BOOK_TYPE_COMIC,
            path = dir.absolutePath,
            collectionPath = collectionPath,
            isEncrypted = false,
            needsPassword = false,
            pages = pages,
            sizeBytes = sorted.sumOf { it.length() },
            dateModified = dir.lastModified(),
        )
    }
}

