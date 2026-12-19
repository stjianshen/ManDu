package com.linxi.mandu.data.reader

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Point
import com.linxi.mandu.data.archive.Archives
import com.linxi.mandu.data.archive.PasswordRequiredException
import com.linxi.mandu.data.db.AppDatabase
import com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION
import com.linxi.mandu.data.db.BookEntity
import com.linxi.mandu.data.db.PageEntity
import com.linxi.mandu.data.password.SecretsRepository
import com.linxi.mandu.data.scanner.ImageFiles
import com.linxi.mandu.data.scanner.NaturalOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 页文件与缩略图缓存：
 * - 文件夹漫画：直接使用原图片文件；
 * - 压缩包漫画：按需解压到 cacheRoot/pages（磁盘 LRU，超限清理）；
 * - 缩略图（书架封面 / 底部进度条）缓存到 cacheRoot/thumbs、covers；
 * - 密码从 [SecretsRepository] 取，需要密码时抛 [PasswordRequiredException]。
 */
class PageStore(
    cacheRoot: File,
    private val db: AppDatabase,
    private val secrets: SecretsRepository,
    private val pageCacheLimitMb: suspend () -> Int = { 512 },
) {

    private val pagesDir = File(cacheRoot, "pages")
    private val thumbsDir = File(cacheRoot, "thumbs")
    private val coversDir = File(cacheRoot, "covers")
    private val lock = Mutex()
    private val cropCache = object : java.util.LinkedHashMap<String, android.graphics.RectF>(64, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, android.graphics.RectF>?): Boolean = size > 64
    }
    private val thumbThrottle = Semaphore(2)
    private val lastEvictAt = mutableMapOf<String, Long>()

    /** 封面缓存代际：删除/扫描后自增，UI 重新取封面并用新 key 绕开 Coil 旧内存缓存。 */
    private val _coverVersion = MutableStateFlow(0L)
    val coverVersion: StateFlow<Long> = _coverVersion.asStateFlow()

    fun invalidateCovers() {
        _coverVersion.value += 1
    }

    init {
        pagesDir.mkdirs()
        thumbsDir.mkdirs()
        coversDir.mkdirs()
    }

    /** 解析页文件（必要时解压/复制）。文件夹书返回原文件；不存在返回 null。 */
    suspend fun resolvePageFile(book: BookEntity, page: PageEntity): File? = withContext(Dispatchers.IO) {
        val bookFile = File(book.path)
        if (bookFile.isDirectory) {
            val f = File(page.entryPath)
            return@withContext if (f.isFile) f else null
        }
        val ext = ImageFiles.extensionOf(page.entryPath).ifEmpty { "img" }
        val target = File(pagesDir, "${book.id}/${page.index}.$ext")
        val extracted = lock.withLock {
            if (target.isFile && (page.size <= 0 || target.length() == page.size)) {
                target.setLastModified(System.currentTimeMillis())
                false
            } else {
                extractPage(book, page, target)
                true
            }
        }
        if (extracted) {
            evictIfNeeded(pagesDir, pageCacheLimitMb().toLong() * 1024 * 1024)
        }
        target.takeIf { it.isFile }
    }

    private suspend fun extractPage(book: BookEntity, page: PageEntity, target: File) {
        target.parentFile?.mkdirs()
        val password = passwordFor(book)
        Archives.open(File(book.path), password).use { reader ->
            val input = reader.openEntry(page.entryPath, password)
            val tmp = File(target.parentFile, target.name + ".tmp")
            try {
                input.use { stream -> tmp.outputStream().use { out -> stream.copyTo(out) } }
                if (tmp.isFile) {
                    target.delete()
                    tmp.renameTo(target)
                }
            } finally {
                tmp.delete()
            }
        }
    }

    private suspend fun passwordFor(book: BookEntity): CharArray? {
        val bookFile = File(book.path)
        if (bookFile.isDirectory) return null
        val source = db.sourceDao().byId(book.sourceId) ?: return null
        return secrets.passwordForArchive(source, book.path)
    }

    /** 页的像素尺寸（只读文件头，不解码整图）；加密但无密码等情况下返回 null。 */
    suspend fun pageDimensions(book: BookEntity, page: PageEntity): Point? = withContext(Dispatchers.IO) {
        runCatching {
            val file = resolvePageFile(book, page) ?: return@runCatching null
            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.absolutePath, options)
            if (options.outWidth > 0 && options.outHeight > 0) Point(options.outWidth, options.outHeight) else null
        }.getOrNull()
    }

    /** 生成/获取页缩略图（jpg）。 */
    suspend fun thumbnail(book: BookEntity, page: PageEntity, targetWidth: Int = 160): File? =
        withContext(Dispatchers.IO) {
            val dir = File(thumbsDir, book.id.toString())
            val target = File(dir, "${page.index}_$targetWidth.jpg")
            if (target.isFile && target.length() > 0) return@withContext target
            thumbThrottle.withPermit {
                val src = resolvePageFile(book, page) ?: return@withPermit null
                val bitmap = decodeSampled(src, targetWidth) ?: return@withPermit null
                dir.mkdirs()
                val ok = runCatching {
                    target.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out) }
                }.getOrDefault(false)
                bitmap.recycle()
                if (!ok) return@withPermit null
            }
            evictIfNeeded(thumbsDir, 256L * 1024 * 1024)
            target.takeIf { it.isFile }
        }

    /** 逐页白边检测（缩小到 256px 采样），结果缓存；检测失败返回 null。 */
    suspend fun cropFraction(book: BookEntity, page: PageEntity): android.graphics.RectF? =
        withContext(Dispatchers.IO) {
            val file = resolvePageFile(book, page) ?: return@withContext null
            val key = "${book.id}:${page.index}:${file.length()}:${file.lastModified()}"
            synchronized(cropCache) { cropCache[key] }?.let { return@withContext it }
            val bitmap = decodeSampled(file, 256) ?: return@withContext null
            val w = bitmap.width
            val h = bitmap.height
            val pixels = IntArray(w * h)
            bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
            bitmap.recycle()
            val box = CropDetector.detect(pixels, w, h) ?: return@withContext null
            val rect = android.graphics.RectF(box.left, box.top, box.right, box.bottom)
            synchronized(cropCache) { cropCache[key] = rect }
            rect
        }

    /** 封面（首页缩略图，宽 400px）。合集使用成员的封面。 */
    suspend fun cover(book: BookEntity): File? = withContext(Dispatchers.IO) {
        if (book.type == BOOK_TYPE_COLLECTION) {
            return@withContext collectionCover(book, 0)
        }
        if (book.pageCount <= 0) return@withContext null
        val target = File(coversDir, "${book.id}.jpg")
        if (target.isFile && target.length() > 0) return@withContext target
        thumbThrottle.withPermit {
            val first = db.pageDao().page(book.id, 0) ?: return@withPermit null
            val src = resolvePageFile(book, first) ?: return@withPermit null
            val bitmap = decodeSampled(src, 400) ?: return@withPermit null
            val ok = runCatching {
                target.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out) }
            }.getOrDefault(false)
            bitmap.recycle()
            if (!ok) return@withPermit null
        }
        evictIfNeeded(coversDir, 128L * 1024 * 1024)
        target.takeIf { it.isFile }
    }

    /**
     * 合集封面，优先级：
     * 1. 该文件夹里**最后读过**的那本书（按 lastReadTime）；没有则按成员选择（读过的优先，否则标题自然序第一个）；
     * 2. 索引里没有成员（快速扫描只给纯文件夹建了合集索引）时，直接从磁盘找第一个漫画，取它的第一页；
     * 结果写入合集自己的封面文件，marker 记录签名，成员/磁盘内容变化时自动重生成。
     */
    private suspend fun collectionCover(collection: BookEntity, depth: Int): File? = withContext(Dispatchers.IO) {
        if (depth > 3) return@withContext null
        val target = File(coversDir, "${collection.id}.jpg")
        val marker = File(coversDir, "${collection.id}.member")

        val member = db.bookDao().lastReadUnder(coverPrefix(collection.path))
            ?: CollectionCoverSelector.choose(db.bookDao().children(collection.path))

        if (member != null) {
            val signature = "id:${member.id}"
            if (isCoverFresh(target, marker, signature)) return@withContext target
            val memberCover = runCatching {
                if (member.type == BOOK_TYPE_COLLECTION) collectionCover(member, depth + 1) else cover(member)
            }.getOrNull()
            if (memberCover != null) {
                return@withContext saveCollectionCover(collection, memberCover, signature)
            }
        }

        // 快速扫描兜底：磁盘上第一个漫画的第一页
        val disk = CollectionDiskPicker.firstComic(File(collection.path)) ?: return@withContext null
        val signature = "fs:${disk.absolutePath}@${disk.lastModified()}"
        if (isCoverFresh(target, marker, signature)) return@withContext target
        val ok = thumbThrottle.withPermit { renderCoverFromDisk(collection, disk, target) }
        if (!ok) return@withContext null
        runCatching { marker.writeText(signature) }
        evictIfNeeded(coversDir, 128L * 1024 * 1024)
        target.takeIf { it.isFile }
    }

    /** SQLite LIKE 前缀：转义 % 和 _（转义符反斜杠，配合 DAO 的 ESCAPE '\\'）。 */
    private fun coverPrefix(dirPath: String): String =
        dirPath.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "/%"

    private fun isCoverFresh(target: File, marker: File, signature: String): Boolean =
        target.isFile && target.length() > 0 &&
            marker.isFile && runCatching { marker.readText() }.getOrNull() == signature

    private suspend fun saveCollectionCover(collection: BookEntity, src: File, signature: String): File? {
        val target = File(coversDir, "${collection.id}.jpg")
        val marker = File(coversDir, "${collection.id}.member")
        val ok = thumbThrottle.withPermit {
            runCatching {
                val tmp = File(coversDir, "${collection.id}.jpg.tmp")
                src.inputStream().use { input -> tmp.outputStream().use { input.copyTo(it) } }
                target.delete()
                tmp.renameTo(target)
                marker.writeText(signature)
            }.isSuccess
        }
        return if (ok) target.takeIf { it.isFile } else null
    }

    /** 从磁盘上的「第一个漫画」渲染封面：文件夹取第一张图，压缩包取自然序第一张图片条目。 */
    private suspend fun renderCoverFromDisk(collection: BookEntity, member: File, target: File): Boolean {
        val bitmap = try {
            if (member.isDirectory) {
                val first = CollectionDiskPicker.firstImage(member) ?: return false
                decodeSampled(first, 400)
            } else {
                val password = passwordForArchive(collection, member.absolutePath)
                Archives.open(member, password).use { reader ->
                    val entry = reader.entries
                        .filter { !it.isDirectory && ImageFiles.isImage(it.name) }
                        .sortedWith(compareBy(NaturalOrder.pathComparator) { it.name })
                        .firstOrNull() ?: return false
                    reader.openEntry(entry.name, password).use { input ->
                        decodeBytesSampled(input.readBytes(), 400)
                    }
                }
            }
        } catch (_: Exception) {
            null
        } ?: return false

        val tmp = File(coversDir, "${collection.id}.jpg.tmp")
        val ok = runCatching {
            tmp.outputStream().use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out) }
        }.getOrDefault(false)
        bitmap.recycle()
        if (!ok) {
            tmp.delete()
            return false
        }
        target.delete()
        return tmp.renameTo(target)
    }

    private suspend fun passwordForArchive(collection: BookEntity, archivePath: String): CharArray? {
        val source = db.sourceDao().byId(collection.sourceId) ?: return null
        return secrets.passwordForArchive(source, archivePath)
    }

    private fun decodeBytesSampled(bytes: ByteArray, targetWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= targetWidth) sample *= 2
        return BitmapFactory.decodeByteArray(
            bytes,
            0,
            bytes.size,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            },
        )
    }

    private fun decodeSampled(file: File, targetWidth: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= targetWidth) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.RGB_565
        }
        return BitmapFactory.decodeFile(file.absolutePath, options)
    }

    /** 清理某本书的缓存（删除书架条目时调用）。 */
    suspend fun clearBook(bookId: Long) = withContext(Dispatchers.IO) {
        File(pagesDir, bookId.toString()).deleteRecursively()
        File(thumbsDir, bookId.toString()).deleteRecursively()
        File(coversDir, "$bookId.jpg").delete()
    }

    /** 只删封面缓存（重新扫描/刷新页列表后，避免继续用旧封面）。 */
    suspend fun clearCover(bookId: Long) = withContext(Dispatchers.IO) {
        File(coversDir, "$bookId.jpg").delete()
        File(coversDir, "$bookId.member").delete()
    }

    private fun evict(dir: File, limitBytes: Long) {
        val files = dir.walkTopDown().filter { it.isFile }.toList()
        var total = files.sumOf { it.length() }
        if (total <= limitBytes) return
        for (file in files.sortedBy { it.lastModified() }) {
            if (total <= limitBytes) break
            val size = file.length()
            if (file.delete()) total -= size
        }
    }

    /** 缓存淘汰节流：每个目录最多每 30 秒扫描一次。 */
    private fun evictIfNeeded(dir: File, limitBytes: Long) {
        val now = System.currentTimeMillis()
        val key = dir.absolutePath
        if (now - (lastEvictAt[key] ?: 0L) < 30_000) return
        lastEvictAt[key] = now
        evict(dir, limitBytes)
    }
}
