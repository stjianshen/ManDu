package com.linxi.mandu.ui.shelf

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver

/**
 * 书架滚动位置记忆：按「文件夹路径 + 视图模式」保存 LazyGrid/LazyList 的第一个可见项。
 * 对象由 AppRoot 的 rememberSaveable 持有，进入设置/阅读器再回来时不会丢。
 */
class ShelfScrollMemory {
    private val positions = mutableMapOf<String, Pair<Int, Int>>()

    fun get(folderPath: String?, mode: String): Pair<Int, Int>? = positions[key(folderPath, mode)]

    fun put(folderPath: String?, mode: String, index: Int, offset: Int) {
        positions[key(folderPath, mode)] = index to offset
    }

    private fun key(folderPath: String?, mode: String): String =
        "${folderPath ?: ""}\u0001$mode"

    private fun entries(): List<Pair<String, Pair<Int, Int>>> = positions.toList()

    private fun putRaw(key: String, index: Int, offset: Int) {
        positions[key] = index to offset
    }

    companion object {
        val Saver: Saver<ShelfScrollMemory, Any> = listSaver(
            save = { memory ->
                memory.entries().flatMap { (key, pos) ->
                    listOf(key, pos.first.toString(), pos.second.toString())
                }
            },
            restore = { values ->
                ShelfScrollMemory().apply {
                    var i = 0
                    while (i + 2 < values.size) {
                        putRaw(
                            key = values[i],
                            index = values[i + 1].toIntOrNull() ?: 0,
                            offset = values[i + 2].toIntOrNull() ?: 0,
                        )
                        i += 3
                    }
                }
            },
        )
    }
}
