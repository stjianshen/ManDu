package com.linxi.mandu.data.reader

import com.linxi.mandu.data.archive.ArchiveFormatDetector
import com.linxi.mandu.data.scanner.ImageFiles
import com.linxi.mandu.data.scanner.NaturalOrder
import java.io.File

/**
 * 合集封面在「索引里没有成员」时的磁盘兜底：
 * 快速扫描（根书架只扫一层）只给纯文件夹建合集索引，不递归成员。
 * 这时直接从磁盘按自然序找第一个漫画，用它的第一页当合集封面。
 *
 * 规则：
 * 1. 当前目录按自然序找第一个「漫画」：含图片的文件夹，或压缩包文件；
 * 2. 当前目录没有漫画，就按自然序下钻子文件夹（最多 [maxDepth] 层）；
 * 3. 全都没有返回 null，保持黄色文件夹占位。
 */
object CollectionDiskPicker {

    fun firstComic(dir: File, maxDepth: Int = 2): File? {
        if (!dir.isDirectory) return null
        val kids = dir.listFiles()
            ?.sortedWith(Comparator { a, b -> NaturalOrder.compareNames(a.name, b.name) })
            ?: return null
        for (kid in kids) {
            if (kid.isDirectory && hasImages(kid)) return kid
            if (kid.isFile && ArchiveFormatDetector.detect(kid) != null) return kid
        }
        if (maxDepth <= 0) return null
        for (kid in kids) {
            if (!kid.isDirectory) continue
            firstComic(kid, maxDepth - 1)?.let { return it }
        }
        return null
    }

    fun hasImages(dir: File): Boolean =
        dir.listFiles()?.any { it.isFile && ImageFiles.isImage(it.name) } == true

    /** 文件夹漫画的第一页（自然序第一张图）。 */
    fun firstImage(dir: File): File? =
        dir.listFiles()
            ?.filter { it.isFile && ImageFiles.isImage(it.name) }
            ?.sortedWith(Comparator { a, b -> NaturalOrder.compareNames(a.name, b.name) })
            ?.firstOrNull()
}
