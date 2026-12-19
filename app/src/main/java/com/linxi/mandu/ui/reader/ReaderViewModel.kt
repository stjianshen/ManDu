package com.linxi.mandu.ui.reader

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.linxi.mandu.data.archive.PasswordRequiredException
import com.linxi.mandu.data.archive.WrongPasswordException
import com.linxi.mandu.data.db.BookEntity
import com.linxi.mandu.data.db.PageEntity
import com.linxi.mandu.data.library.LibraryRepository
import com.linxi.mandu.data.reader.PageStore
import com.linxi.mandu.data.settings.OpenMode
import com.linxi.mandu.data.settings.ReadingDirection
import com.linxi.mandu.data.settings.ReaderSettings
import com.linxi.mandu.data.settings.RotationMode
import com.linxi.mandu.data.settings.SettingsRepository
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

class ReaderViewModel(
    private val library: LibraryRepository,
    private val settingsRepo: SettingsRepository,
    private val pageStore: PageStore,
    private val bookId: Long,
    private val forcedStartPage: Int?,
) : ViewModel() {

    data class UiState(
        val loading: Boolean = true,
        val error: String? = null,
        val needsPassword: Boolean = false,
        val askingResume: Boolean = false,
        val resumeIndex: Int = 0,
        val adjusted: Boolean = false,
        val book: BookEntity? = null,
        val pages: List<PageEntity> = emptyList(),
        val current: Int = 0,
        val settings: ReaderSettings = ReaderSettings(),
        val showingBars: Boolean = true,
        val showingPanel: Boolean = false,
        val reloadTick: Int = 0,
        val displayPages: List<com.linxi.mandu.data.reader.DisplayPage> = emptyList(),
        val message: String? = null,
    )

    private val _state = MutableStateFlow(UiState())
    val state: StateFlow<UiState> = _state.asStateFlow()

    /** true = 需要横屏，false = 需要竖屏（按页面比例自动旋转）。 */
    private val _orientationRequests = MutableSharedFlow<Boolean>(extraBufferCapacity = 8)
    val orientationRequests: SharedFlow<Boolean> = _orientationRequests.asSharedFlow()

    private val _bookmarks = MutableStateFlow<List<com.linxi.mandu.data.db.BookmarkEntity>>(emptyList())
    val bookmarks: StateFlow<List<com.linxi.mandu.data.db.BookmarkEntity>> = _bookmarks.asStateFlow()

    private var lastPlanKey: String? = null

    init {
        viewModelScope.launch {
            settingsRepo.settings.collect { s ->
                _state.update { it.copy(settings = s) }
                val key = "${s.readingMode}|${s.verticalSplitWide}"
                if (key != lastPlanKey) {
                    lastPlanKey = key
                    refreshDisplayPages()
                }
            }
        }
        load()
        refreshBookmarks()
    }

    /** 连续纵向 + 宽图拆分时，计算实际渲染单元（仅文件夹漫画）。 */
    private fun refreshDisplayPages() {
        viewModelScope.launch {
            val s = _state.value
            val book = s.book
            val split = book != null &&
                s.settings.readingMode == com.linxi.mandu.data.settings.ReadingMode.VERTICAL &&
                s.settings.verticalSplitWide &&
                File(book.path).isDirectory
            if (!split) {
                if (s.displayPages.isNotEmpty()) _state.update { it.copy(displayPages = emptyList()) }
                return@launch
            }
            val ratios = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                s.pages.map { page ->
                    pageStore.pageDimensions(book, page)?.let { it.x.toFloat() / it.y }
                }
            }
            val plan = com.linxi.mandu.data.reader.VerticalDisplayPlanner.plan(ratios, true)
            _state.update { it.copy(displayPages = plan) }
        }
    }

    private fun refreshBookmarks() {
        viewModelScope.launch {
            val pages = _state.value.pages
            val all = runCatching { library.bookmarks(bookId) }.getOrDefault(emptyList())
            _bookmarks.value = if (pages.isEmpty()) {
                all
            } else {
                // 页文件/条目被删后，失效书签不再显示（避免跳到不存在的页）
                val entries = pages.map { it.entryPath }.toSet()
                all.filter { it.entryPath in entries }
            }
        }
    }

    fun toggleBookmark() {
        val s = _state.value
        val book = s.book ?: return
        val page = s.pages.getOrNull(s.current) ?: return
        viewModelScope.launch {
            val existing = _bookmarks.value.firstOrNull { it.entryPath == page.entryPath }
            if (existing != null) {
                library.removeBookmark(existing.id)
                _state.update { it.copy(message = "已取消当前页书签") }
            } else {
                library.addBookmark(book.id, page)
                _state.update { it.copy(message = "已添加当前页书签") }
            }
            refreshBookmarks()
        }
    }

    fun deleteBookmark(id: Long) {
        viewModelScope.launch {
            library.removeBookmark(id)
            refreshBookmarks()
        }
    }

    /**
     * 删除当前页（仅文件夹漫画）。
     * 删除后页列表重排，阅读器停在同位置的后一页；书签/进度由仓库同步调整。
     */
    fun deleteCurrentPage() {
        val s = _state.value
        val book = s.book ?: return
        val page = s.pages.getOrNull(s.current) ?: return
        viewModelScope.launch {
            val result = runCatching { library.deleteFolderPage(book.id, page.index) }
                .getOrElse {
                    com.linxi.mandu.data.library.PageDeleteResult.Error(it.message ?: "删除失败")
                }
            when (result) {
                is com.linxi.mandu.data.library.PageDeleteResult.Success -> {
                    val fresh = library.book(book.id) ?: book
                    val next = result.nextIndex.coerceIn(0, result.pages.lastIndex.coerceAtLeast(0))
                    _state.update {
                        it.copy(
                            book = fresh,
                            pages = result.pages,
                            current = next,
                            displayPages = emptyList(),
                            reloadTick = it.reloadTick + 1,
                            message = "已删除第 ${page.index + 1} 页",
                        )
                    }
                    refreshDisplayPages()
                    refreshBookmarks()
                    result.pages.getOrNull(next)?.let { nextPage ->
                        library.saveProgress(book.id, nextPage.entryPath, next)
                    }
                }
                is com.linxi.mandu.data.library.PageDeleteResult.Error -> {
                    _state.update { it.copy(message = result.message) }
                }
            }
        }
    }

    private fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null, needsPassword = false, askingResume = false) }
            try {
                val plan = library.planOpen(bookId)
                val s = settingsRepo.settings.first()
                var start = plan.resumeIndex
                var asking = false
                if (forcedStartPage != null) {
                    start = forcedStartPage.coerceIn(0, plan.pages.size - 1)
                } else {
                    when (s.openMode) {
                        OpenMode.FIRST -> start = 0
                        OpenMode.RESUME -> start = plan.resumeIndex
                        else -> {
                            // 不再弹续读询问：有上次进度就直接续读，否则第一页
                            start = if (plan.book.lastReadTime > 0) plan.resumeIndex else 0
                        }
                    }
                }
                _state.update {
                    it.copy(
                        loading = false,
                        book = plan.book,
                        pages = plan.pages,
                        current = start,
                        askingResume = asking,
                        resumeIndex = plan.resumeIndex,
                        adjusted = plan.adjusted,
                        settings = s,
                    )
                }
                // 上次的进度页被删/改名时会就近夹取，提示一下免得用户以为跳错
                if (plan.adjusted && plan.book.lastReadTime > 0 && plan.pages.isNotEmpty()) {
                    _state.update {
                        it.copy(message = "上次的进度页已不存在，已跳到第 ${start + 1} 页")
                    }
                }
                refreshBookmarks()
                refreshDisplayPages()
                maybeAutoRotate(start)
            } catch (e: PasswordRequiredException) {
                _state.update { it.copy(loading = false, needsPassword = true) }
            } catch (e: WrongPasswordException) {
                _state.update { it.copy(loading = false, needsPassword = true, message = "密码错误，请重试") }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.message ?: "打开失败") }
            }
        }
    }

    fun submitPassword(password: String) {
        viewModelScope.launch {
            val book = _state.value.book ?: library.book(bookId) ?: return@launch
            val ok = library.unlockArchive(book, password.toCharArray())
            if (ok) {
                _state.update { it.copy(needsPassword = false, message = null, reloadTick = it.reloadTick + 1) }
                load()
            } else {
                _state.update { it.copy(message = "密码错误，请重试") }
            }
        }
    }

    fun dismissPasswordDialog() {
        // 无法打开时退出阅读器由 UI 处理
        _state.update { it.copy(needsPassword = false) }
    }

    /** 页解压时发现需要密码（例如仅有内容加密的 zip）。 */
    fun onPagePasswordRequired() {
        _state.update { it.copy(needsPassword = true) }
    }

    /** 某一页文件缺失/解不开：只提示，不崩（占位图由 PageAdapter 负责）。 */
    fun onPageLoadError(index: Int, reason: String) {
        _state.update { it.copy(message = "第 ${index + 1} 页：$reason（文件可能已被删除）") }
    }

    fun onPageSelected(index: Int) {
        if (index !in _state.value.pages.indices) return
        _state.update { it.copy(current = index) }
        val book = _state.value.book ?: return
        val page = _state.value.pages.getOrNull(index) ?: return
        viewModelScope.launch { library.saveProgress(book.id, page.entryPath, index) }
        // 预取相邻页文件（压缩包会提前解压到缓存），减少翻页等待
        val preload = _state.value.settings.preloadCount.coerceIn(0, 3)
        if (preload > 0) {
            viewModelScope.launch {
                for (delta in 1..preload) {
                    listOf(index + delta, index - delta).forEach { idx ->
                        val p = _state.value.pages.getOrNull(idx) ?: return@forEach
                        runCatching { pageStore.resolvePageFile(book, p) }
                    }
                }
            }
        }
        maybeAutoRotate(index)
    }

    fun goTo(index: Int) {
        val clamped = index.coerceIn(0, _state.value.pages.lastIndex.coerceAtLeast(0))
        _state.update { it.copy(current = clamped) }
        onPageSelected(clamped)
    }

    fun nextPage() {
        val index = (_state.value.current + 1).coerceAtMost(_state.value.pages.lastIndex)
        goTo(index)
    }

    fun prevPage() {
        val index = (_state.value.current - 1).coerceAtLeast(0)
        goTo(index)
    }

    fun setFitMode(mode: String) {
        viewModelScope.launch { settingsRepo.setFitMode(mode) }
    }

    fun setFitModeFor(landscape: Boolean, mode: String) {
        viewModelScope.launch { settingsRepo.setFitModeFor(landscape, mode) }
    }

    fun setReadingMode(mode: String) {
        viewModelScope.launch { settingsRepo.setReadingMode(mode) }
    }

    fun setReadingDirection(direction: String) {
        viewModelScope.launch { settingsRepo.setReadingDirection(direction) }
    }

    fun setRotationMode(mode: String) {
        viewModelScope.launch { settingsRepo.setRotationMode(mode) }
    }

    fun setPanelFlow(value: String) {
        viewModelScope.launch { settingsRepo.setPanelFlow(value) }
    }

    fun setSplitWideHalfPage(value: Boolean) {
        viewModelScope.launch { settingsRepo.setSplitWideHalfPage(value) }
    }

    fun setSplitWideThreshold(value: Int) {
        viewModelScope.launch { settingsRepo.setSplitWideThreshold(value) }
    }

    fun setVerticalPageGap(value: Int) {
        viewModelScope.launch { settingsRepo.setVerticalPageGap(value) }
    }

    fun setVerticalSplitWide(value: Boolean) {
        viewModelScope.launch { settingsRepo.setVerticalSplitWide(value) }
    }

    fun setAutoCropMargins(value: Boolean) {
        viewModelScope.launch { settingsRepo.setAutoCropMargins(value) }
    }

    fun setImageAnchor(value: String) {
        viewModelScope.launch { settingsRepo.setImageAnchor(value) }
    }

    fun setPageAnimation(value: String) {
        viewModelScope.launch { settingsRepo.setPageAnimation(value) }
    }

    /** 对齐宽度 ⇄ 对齐高度。 */
    fun toggleFitMode(landscape: Boolean? = null) {
        val fit = landscape?.let { _state.value.settings.fitModeFor(it) } ?: _state.value.settings.fitMode
        val next = if (fit == com.linxi.mandu.data.settings.FitMode.FIT_HEIGHT) {
            com.linxi.mandu.data.settings.FitMode.FIT_WIDTH
        } else {
            com.linxi.mandu.data.settings.FitMode.FIT_HEIGHT
        }
        viewModelScope.launch {
            if (landscape != null) settingsRepo.setFitModeFor(landscape, next) else settingsRepo.setFitMode(next)
        }
    }

    fun toggleBars() {
        _state.update { it.copy(showingBars = !it.showingBars, showingPanel = false) }
    }

    fun showBars() {
        _state.update { it.copy(showingBars = true) }
    }

    fun hideBars() {
        _state.update { it.copy(showingBars = false) }
    }

    fun togglePanel() {
        _state.update { it.copy(showingPanel = !it.showingPanel, showingBars = false) }
    }

    fun hidePanel() {
        _state.update { it.copy(showingPanel = false) }
    }

    fun confirmResume(useResume: Boolean) {
        val s = _state.value
        val target = if (useResume) s.resumeIndex else 0
        _state.update { it.copy(askingResume = false, current = target) }
        onPageSelected(target)
    }

    fun consumeMessage() {
        _state.update { it.copy(message = null) }
    }

    /** 删除当前书籍（含本地文件），返回给用户看的提示。 */
    suspend fun deleteCurrentBook(): String {
        val book = _state.value.book ?: return "书籍不存在"
        return runCatching { library.deleteBook(book.id, deleteFiles = true) }
            .map { it.summary() }
            .getOrElse { "删除失败：${it.message}" }
    }

    suspend fun pageFile(page: PageEntity): File? = runCatching {
        pageStore.resolvePageFile(_state.value.book ?: return null, page)
    }.getOrNull()

    private fun maybeAutoRotate(index: Int) {
        // 「按页面比例自动」不改变界面方向：横图由 PageAdapter 旋转图片本身显示。
    }

    val readingDirectionRtl: Boolean
        get() = _state.value.settings.readingDirection == ReadingDirection.RTL
}
