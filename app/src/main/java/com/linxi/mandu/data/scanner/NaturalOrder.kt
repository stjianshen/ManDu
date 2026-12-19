package com.linxi.mandu.data.scanner

import java.util.Comparator

/**
 * 自然排序：数字段按数值比较（2.jpg < 10.jpg），路径按段比较。
 */
object NaturalOrder {

    val nameComparator: Comparator<String> = Comparator { a, b -> compareNames(a, b) }

    /** 比较单个名称/路径字符串。 */
    fun compareNames(a: String, b: String): Int {
        var i = 0
        var j = 0
        while (i < a.length && j < b.length) {
            val ca = a[i]
            val cb = b[j]
            if (ca.isDigit() && cb.isDigit()) {
                val si = i
                val sj = j
                while (i < a.length && a[i].isDigit()) i++
                while (j < b.length && b[j].isDigit()) j++
                val na = a.substring(si, i).trimStart('0')
                val nb = b.substring(sj, j).trimStart('0')
                val cmp = if (na.length != nb.length) na.length.compareTo(nb.length) else na.compareTo(nb)
                if (cmp != 0) return cmp
            } else {
                val cmp = ca.lowercaseChar().compareTo(cb.lowercaseChar())
                if (cmp != 0) return cmp
                i++
                j++
            }
        }
        return (a.length - i).compareTo(b.length - j)
    }

    /** 按 '/' 分段进行自然比较，用于压缩包内条目路径。 */
    fun comparePaths(a: String, b: String): Int {
        val pa = a.split('/')
        val pb = b.split('/')
        val n = minOf(pa.size, pb.size)
        for (k in 0 until n) {
            val cmp = compareNames(pa[k], pb[k])
            if (cmp != 0) return cmp
        }
        return pa.size.compareTo(pb.size)
    }

    val pathComparator: Comparator<String> = Comparator { a, b -> comparePaths(a, b) }
}
