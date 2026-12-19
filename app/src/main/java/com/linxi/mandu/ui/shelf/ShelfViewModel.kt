package com.linxi.mandu.ui.shelf

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linxi.mandu.data.db.BOOK_TYPE_COLLECTION
import com.linxi.mandu.data.db.BookEntity
import com.linxi.mandu.data.library.DeletePreview
import com.linxi.mandu.data.library.LibraryRepository
import com.linxi.mandu.data.reader.PageStore
import com.linxi.mandu.data.scanner.ScanProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ShelfViewModel(
    private val library: LibraryRepository,
    private val pageStore: PageStore,
) : ViewModel() {

    val sources = library.sources.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allBooks: StateFlow<List<BookEntity>> = library.allBooks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning.asStateFlow()

    private val _scanProgress = MutableStateFlow<ScanProgress?>(null)
    val scanProgress: StateFlow<ScanProgress?> = _scanProgress.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    fun consumeMessage() {
        _message.value = null
    }

    fun addAndScan(path: String, name: String) {
        viewModelScope.launch {
            _scanning.value = true
            try {
                val existing = library.findSourceByPath(path)
                val id = existing ?: library.addSource(name, path)
                val report = library.scanSource(id) { _scanProgress.value = it }
                _message.value = if (existing != null) {
                    "该文件夹已在来源中，已重新扫描：${report.summary()}"
                } else {
                    "已添加来源：${report.summary()}"
                }
            } catch (e: Exception) {
                _message.value = "添加失败：${e.message}"
            } finally {
                _scanning.value = false
                _scanProgress.value = null
            }
        }
    }

    fun scanAll() {
        viewModelScope.launch {
            _scanning.value = true
            try {
                // 不能依赖 sources.stateIn 的缓存值：书架页没有订阅它时会是空列表
                val list = library.sources.first()
                if (list.isEmpty()) {
                    _message.value = "没有可扫描的来源"
                    return@launch
                }
                var added = 0
                list.forEach { source ->
                    val report = library.scanSource(source.id) { _scanProgress.value = it }
                    added += report.booksAdded
                }
                _message.value = "扫描完成，新增 $added 本"
            } catch (e: Exception) {
                _message.value = "扫描失败：${e.message}"
            } finally {
                _scanning.value = false
                _scanProgress.value = null
            }
        }
    }

    /** 本次进程里已经自动同步过的路径：每个路径只扫一次，之后来回切换书架/文件夹不再扫。 */
    private val autoSyncedPaths = mutableSetOf<String>()

    /** 扫描进行中又进入了别的路径：记下来，当前扫描结束后补一次。 */
    private var pendingAutoSync: String? = null
    private var hasPendingAutoSync = false

    /**
     * 进入书架/文件夹时后台同步一次；同一路径只扫一次，重启应用才会重新扫描。
     * 应用一直开着时来回切换不再重复扫描（需要时用长按详情里的「重新扫描」或 ⋮ 里的全量扫描）。
     */
    fun autoSync(folderPath: String?) {
        val key = folderPath ?: "<root>"
        if (key in autoSyncedPaths) return
        if (_scanning.value) {
            // 正在扫别的路径：先记下，扫完再补这次
            pendingAutoSync = folderPath
            hasPendingAutoSync = true
            return
        }
        autoSyncedPaths += key
        viewModelScope.launch {
            _scanning.value = true
            try {
                var added = 0
                var removed = 0
                if (folderPath == null) {
                    // 根书架：只同步各来源根目录直属的漫画，不递归文件夹合集
                    library.sources.first().forEach { source ->
                        val r = library.syncRoot(source.id) { _scanProgress.value = it }
                        added += r.booksAdded
                        removed += r.booksMissing
                    }
                } else {
                    val report = library.syncFolder(folderPath) { _scanProgress.value = it }
                    added = report.booksAdded
                    removed = report.booksMissing
                }
                if (added > 0 || removed > 0) {
                    _message.value = "自动同步：新增 $added 本，移除 $removed 本"
                }
            } catch (_: Exception) {
                // 自动同步失败不打扰用户，手动重新扫描即可
            } finally {
                _scanning.value = false
                _scanProgress.value = null
                if (hasPendingAutoSync) {
                    val pending = pendingAutoSync
                    hasPendingAutoSync = false
                    pendingAutoSync = null
                    autoSync(pending)
                }
            }
        }
    }

    /**
     * 长按详情里的「重新扫描」：只处理这一本书或这一个文件夹，不动整个来源。
     * - 合集：只扫该文件夹一层（`syncFolder`）；
     * - 漫画：重新校验页列表/文件状态（`revalidateBook`）。
     */
    fun rescan(book: BookEntity) {
        viewModelScope.launch {
            _scanning.value = true
            try {
                pageStore.clearCover(book.id)
                if (book.type == BOOK_TYPE_COLLECTION) {
                    // 长按文件夹 = 深度扫描该文件夹（递归子目录），不是只扫一层
                    val report = library.scanFolderDeep(book.path) { _scanProgress.value = it }
                    _message.value = "已深度扫描「${book.title}」：新增 ${report.booksAdded} 本，更新 ${report.booksUpdated} 本，移除 ${report.booksMissing} 本"
                } else {
                    val fresh = library.revalidateBook(book)
                    _message.value = "已刷新「${book.title}」：${fresh.pageCount} 页" +
                        if (fresh.status != com.linxi.mandu.data.db.BOOK_STATUS_OK) "（文件丢失）" else ""
                }
            } catch (e: com.linxi.mandu.data.archive.PasswordRequiredException) {
                _message.value = "「${book.title}」需要密码：先打开一次输入密码再重新扫描"
            } catch (e: Exception) {
                _message.value = "重新扫描失败：${e.message}"
            } finally {
                _scanning.value = false
                _scanProgress.value = null
            }
        }
    }

    fun scanSource(sourceId: Long) {
        viewModelScope.launch {
            _scanning.value = true
            try {
                val report = library.scanSource(sourceId) { _scanProgress.value = it }
                _message.value = "扫描完成：${report.summary()}"
            } catch (e: Exception) {
                _message.value = "扫描失败：${e.message}"
            } finally {
                _scanning.value = false
                _scanProgress.value = null
            }
        }
    }

    /**
     * 书架下拉第一档：只重新扫描当前层。
     * 根目录 = 每个来源根目录的一层；文件夹 = 该文件夹一层。
     */
    fun rescanCurrentLevel(folderPath: String?) {
        if (_scanning.value) {
            _message.value = "正在扫描，请稍候"
            return
        }
        viewModelScope.launch {
            _scanning.value = true
            try {
                if (folderPath == null) {
                    var added = 0
                    var removed = 0
                    val list = library.sources.first()
                    if (list.isEmpty()) {
                        _message.value = "没有可扫描的来源"
                        return@launch
                    }
                    list.forEach { source ->
                        val report = library.syncRoot(source.id) { _scanProgress.value = it }
                        added += report.booksAdded
                        removed += report.booksMissing
                    }
                    _message.value = "已重新扫描书架：新增 $added 本，移除 $removed 本"
                } else {
                    val report = library.syncFolder(folderPath) { _scanProgress.value = it }
                    _message.value = "已重新扫描当前文件夹：${report.summary()}"
                }
            } catch (e: Exception) {
                _message.value = "重新扫描失败：${e.message}"
            } finally {
                _scanning.value = false
                _scanProgress.value = null
            }
        }
    }

    /**
     * 书架下拉第二档：递归扫描当前目录。
     * 根目录 = 全量扫描所有来源；文件夹 = 递归该文件夹子树。
     */
    fun deepScanCurrent(folderPath: String?) {
        if (_scanning.value) {
            _message.value = "正在扫描，请稍候"
            return
        }
        viewModelScope.launch {
            _scanning.value = true
            try {
                if (folderPath == null) {
                    val list = library.sources.first()
                    if (list.isEmpty()) {
                        _message.value = "没有可扫描的来源"
                        return@launch
                    }
                    var added = 0
                    var updated = 0
                    var removed = 0
                    list.forEach { source ->
                        val report = library.scanSource(source.id) { _scanProgress.value = it }
                        added += report.booksAdded
                        updated += report.booksUpdated
                        removed += report.booksMissing
                    }
                    _message.value = "已深度扫描全部来源：新增 $added 本，更新 $updated 本，移除 $removed 本"
                } else {
                    val report = library.scanFolderDeep(folderPath) { _scanProgress.value = it }
                    _message.value = "已深度扫描当前文件夹：${report.summary()}"
                }
            } catch (e: Exception) {
                _message.value = "深度扫描失败：${e.message}"
            } finally {
                _scanning.value = false
                _scanProgress.value = null
            }
        }
    }

    fun deleteBook(bookId: Long, deleteFiles: Boolean = true) {
        deleteBooks(listOf(bookId), deleteFiles)
    }

    /** 批量删除（书架多选）。 */
    /** 删除确认弹窗用：统计影响范围（本数/页数/体积/路径）。 */
    suspend fun previewDelete(ids: List<Long>): DeletePreview = library.previewDelete(ids)

    fun deleteBooks(bookIds: List<Long>, deleteFiles: Boolean = true) {
        if (bookIds.isEmpty()) return
        viewModelScope.launch {
            try {
                val outcome = library.deleteBooks(bookIds, deleteFiles)
                _message.value = outcome.summary()
            } catch (e: Exception) {
                _message.value = "删除失败：${e.message}"
            }
        }
    }

    fun cleanMissing() {
        viewModelScope.launch {
            try {
                library.cleanMissing()
                _message.value = "已清理失效书目"
            } catch (e: Exception) {
                _message.value = "清理失败：${e.message}"
            }
        }
    }
}
