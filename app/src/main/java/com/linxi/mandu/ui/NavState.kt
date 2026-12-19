package com.linxi.mandu.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue

/** 应用内页面路由（阅读器是独立 Activity）。 */
enum class Route { SHELF, SOURCES, SETTINGS }

/**
 * 全局导航状态（简单状态机，不引入 Navigation 依赖）。
 *
 * 书架文件夹用**栈**保存进入链路：根 → 00 → 01 时 `folderStack=[/…/00, /…/00/01]`，
 * 返回只弹一层（01 → 00 → 根），不再像旧版那样一个 `collectionPath` 永远回根。
 */
class NavState(initial: Route = Route.SHELF) {
    var route by mutableStateOf(initial)

    /** 已进入的文件夹（浅 → 深）；空 = 根书架，最后一项 = 当前文件夹。 */
    var folderStack by mutableStateOf<List<String>>(emptyList())
        private set

    val collectionPath: String? get() = folderStack.lastOrNull()

    /** 进入文件夹；如果它已经在链路里，就截断到那一层（避免重复/分支残留）。 */
    fun openFolder(path: String) {
        folderStack = FolderTrail.push(folderStack, path)
    }

    /** 返回上一层。已经在根书架时返回 false，交给系统退出 App。 */
    fun goUp(): Boolean {
        if (folderStack.isEmpty()) return false
        folderStack = FolderTrail.pop(folderStack)
        return true
    }

    /** 冷启动/Activity 重建时直接恢复整条链路。 */
    fun restoreFolders(folders: List<String>) {
        folderStack = folders
    }

    companion object {
        /** 路径里不会出现 \u0000，用它把栈压成一个 String 存进 Bundle。 */
        private const val STACK_SEPARATOR = "\u0000"

        /** 让路由/当前文件夹链路在 Activity 重建后恢复，避免从阅读器回来掉回根目录。 */
        val Saver: Saver<NavState, Any> = listSaver(
            save = { listOf(it.route.name, it.folderStack.joinToString(STACK_SEPARATOR)) },
            restore = { values ->
                val route = Route.values().firstOrNull { it.name == values.getOrNull(0) }
                    ?: Route.SHELF
                val folders = values.getOrNull(1)
                    ?.toString()
                    .orEmpty()
                    .split(STACK_SEPARATOR)
                    .filter { it.isNotEmpty() }
                NavState(route).apply { restoreFolders(folders) }
            },
        )
    }
}
