package com.linxi.mandu.ui

/**
 * 书架文件夹层级（纯字符串逻辑，便于单测）。
 *
 * 书架的「文件夹」是磁盘目录：来源根 = 书架根（collectionPath=null），
 * 下面每一层子目录都是一个合集。进入时压栈、返回时出栈，才能做到
 * 「在子文件夹返回上一层，而不是直接回根」。
 */
object FolderTrail {
    private const val SEP = '/'

    /** 进入一个文件夹：已在链路里就截断到它，否则追加。 */
    fun push(stack: List<String>, path: String): List<String> {
        val target = path.trimEnd(SEP)
        if (target.isEmpty()) return stack
        val existing = stack.indexOf(target)
        return if (existing >= 0) stack.take(existing + 1) else stack + target
    }

    /** 返回上一层；空栈仍然返回空栈。 */
    fun pop(stack: List<String>): List<String> = stack.dropLast(1)

    /**
     * 把「上次停留的文件夹路径」还原成整条层级链（不含来源根）。
     *
     * 例：saved=/lib/00/01、roots=[/lib] → [/lib/00, /lib/00/01]；
     * saved 直接是来源根 → 空（根书架）；路径不在任何来源根下 → 空（回根）。
     */
    fun stackFor(savedPath: String, sourceRoots: List<String>): List<String> {
        val target = savedPath.trimEnd(SEP)
        if (target.isEmpty()) return emptyList()
        val root = sourceRoots
            .map { it.trimEnd(SEP) }
            .filter { it.isNotEmpty() && isUnder(target, it) }
            .maxByOrNull { it.length }
            ?: return emptyList()
        if (target.length <= root.length) return emptyList()
        val rest = target.removePrefix(root).trimStart(SEP)
        if (rest.isEmpty()) return emptyList()

        val trail = ArrayList<String>(rest.count { it == SEP } + 1)
        var current = root
        for (part in rest.split(SEP)) {
            if (part.isEmpty()) continue
            current = if (current.endsWith(SEP.toString())) "$current$part" else "$current$SEP$part"
            trail += current
        }
        return trail
    }

    /** [path] 是否在 [root] 之下（含等于）。 */
    fun isUnder(path: String, root: String): Boolean {
        if (path == root) return true
        val prefix = if (root.endsWith(SEP.toString())) root else "$root$SEP"
        return path.startsWith(prefix)
    }
}
