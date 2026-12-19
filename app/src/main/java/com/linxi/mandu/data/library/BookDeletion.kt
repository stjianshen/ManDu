package com.linxi.mandu.data.library

import java.io.File

/** 删除书籍时的本地文件删除计划。 */
data class DeleteFilePlan(
    /** 真正要删除的最外层路径（已排除来源根目录，父子路径已去重）。 */
    val paths: List<String>,
    /** 与来源根目录重合的路径：为安全起见不删除文件。 */
    val skippedRoots: List<String>,
)

/**
 * 删除书籍时的本地文件安全规则（纯逻辑，便于单元测试）：
 * - 来源根目录本身绝不处理（否则会把整个来源清空）；
 * - 父目录已在列表里时，子路径不重复处理。
 */
object BookDeletion {

    private val sep: Char = File.separatorChar

    /** 去掉结尾分隔符，便于比较（保留根路径原样）。 */
    fun normalize(path: String): String {
        if (path.isEmpty()) return path
        val trimmed = path.trimEnd('/', '\\')
        return if (trimmed.isEmpty()) path else trimmed
    }

    /** child 是否严格位于 parent 目录之下。 */
    fun isUnder(child: String, parent: String): Boolean {
        val c = normalize(child)
        val p = normalize(parent)
        if (c == p || c.isEmpty() || p.isEmpty()) return false
        return c.startsWith("$p$sep")
    }

    /**
     * @param paths 待删除的书目路径（漫画文件夹 / 压缩包 / 合集文件夹）
     * @param sourceRoots 所有来源根目录
     */
    fun plan(paths: Collection<String>, sourceRoots: Collection<String>): DeleteFilePlan {
        val roots = sourceRoots.map { normalize(it) }.filter { it.isNotEmpty() }
        val skipped = LinkedHashSet<String>()
        val candidates = LinkedHashSet<String>()
        for (raw in paths) {
            val path = normalize(raw)
            if (path.isEmpty()) continue
            // 该书目就是来源根目录（或包含某个来源根目录）：不删文件
            val hitsRoot = roots.any { root -> path == root || isUnder(root, path) }
            if (hitsRoot) skipped += path else candidates += path
        }
        // 父目录也要删时，子路径不必再删一次
        val top = candidates.filter { path ->
            candidates.none { other -> other != path && isUnder(path, other) }
        }
        return DeleteFilePlan(top, skipped.toList())
    }
}
