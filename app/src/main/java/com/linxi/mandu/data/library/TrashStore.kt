package com.linxi.mandu.data.library

import java.io.File

/**
 * 简易回收站：删除书籍时把文件/文件夹**移动**到来源根目录下的 `.mandu_trash/`，
 * 而不是直接 `deleteRecursively()`，误删还能恢复。
 *
 * 约定：
 * - 回收站目录放在来源根目录里（同一挂载点，移动是 O(1) 重命名）；
 * - 每个条目旁边有一个 `<条目名>.meta`，记录原始绝对路径；
 * - 扫描器会跳过 `.` 开头的隐藏目录，不会把回收站当成书。
 */
object TrashStore {

    const val DIR_NAME = ".mandu_trash"
    private const val META_SUFFIX = ".meta"

    data class Entry(
        val file: File,
        /** 删除前的原始绝对路径。 */
        val originalPath: String,
        val deletedAt: Long,
    ) {
        val name: String get() = file.name.substringAfter('_', file.name)
    }

    fun trashRoot(sourceRoot: String): File = File(sourceRoot, DIR_NAME)

    /** 把 path 移进回收站；成功（或本来就不存在）返回 true。 */
    fun move(path: String, sourceRoots: Collection<String>, now: Long = System.currentTimeMillis()): Boolean {
        val file = File(path)
        if (!file.exists()) return true
        val root = sourceRoots.firstOrNull { BookDeletion.isUnder(path, it) } ?: return false
        val dir = trashRoot(root)
        if (!dir.exists() && !dir.mkdirs()) return false
        var target = File(dir, "${now}_${file.name}")
        var i = 1
        while (target.exists()) {
            target = File(dir, "${now}_${i++}_${file.name}")
        }
        if (!file.renameTo(target)) return false
        runCatching { File(dir, target.name + META_SUFFIX).writeText(path) }
        return true
    }

    /** 列出各来源回收站里的条目，按删除时间倒序。 */
    fun list(sourceRoots: Collection<String>): List<Entry> {
        val out = mutableListOf<Entry>()
        for (root in sourceRoots) {
            val dir = trashRoot(root)
            val children = dir.listFiles() ?: continue
            for (child in children) {
                if (child.name.endsWith(META_SUFFIX)) continue
                val meta = File(dir, child.name + META_SUFFIX)
                val original = runCatching { meta.readText() }.getOrNull()?.takeIf { it.isNotBlank() }
                    ?: continue
                val ts = child.name.substringBefore('_').toLongOrNull() ?: 0L
                out += Entry(child, original, ts)
            }
        }
        return out.sortedByDescending { it.deletedAt }
    }

    /** 恢复到原始路径；原位置已有同名时加后缀，避免覆盖。 */
    fun restore(entry: Entry): Boolean {
        val original = File(entry.originalPath)
        val parent = original.parentFile ?: return false
        if (!parent.exists() && !parent.mkdirs()) return false
        var target = original
        var i = 1
        while (target.exists()) {
            target = File(parent, "${original.name}_restored${i++}")
        }
        if (!entry.file.renameTo(target)) return false
        runCatching { File(entry.file.parentFile, entry.file.name + META_SUFFIX).delete() }
        return true
    }

    /** 清空所有来源的回收站。 */
    fun clear(sourceRoots: Collection<String>): Int {
        var removed = 0
        for (root in sourceRoots) {
            val dir = trashRoot(root)
            dir.listFiles()?.forEach { if (it.deleteRecursively()) removed++ }
        }
        return removed
    }
}
