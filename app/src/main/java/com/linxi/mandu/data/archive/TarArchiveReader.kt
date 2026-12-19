package com.linxi.mandu.data.archive

import org.apache.commons.compress.archivers.tar.TarArchiveInputStream
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

/**
 * TAR/CBT：commons-compress 实现（顺序读取，无加密）。
 * 条目较小众，这里采用「重新打开并顺序定位」的方式支持按条目读取。
 */
class TarArchiveReader(private val file: File) : ArchiveReader {

    override val format: ArchiveFormat = ArchiveFormat.TAR
    override val isEncrypted: Boolean = false

    private val entriesList: List<ArchiveEntryInfo> = run {
        val list = mutableListOf<ArchiveEntryInfo>()
        try {
            file.inputStream().use { input ->
                TarArchiveInputStream(input).use { tar ->
                    while (true) {
                        val entry = tar.nextEntry ?: break
                        if (!entry.isDirectory) {
                            val name = normalizeEntryName(entry.name)
                            if (name.isNotEmpty()) {
                                list += ArchiveEntryInfo(name, entry.size, false)
                            }
                        }
                    }
                }
            }
        } catch (e: IOException) {
            throw ArchiveCorruptException("TAR 解析失败", e)
        }
        list
    }

    override val entries: List<ArchiveEntryInfo> = entriesList

    override fun openEntry(name: String, password: CharArray?): InputStream {
        val stream = file.inputStream()
        val tar = TarArchiveInputStream(stream)
        while (true) {
            val entry = try {
                tar.nextEntry
            } catch (e: IOException) {
                tar.close()
                throw ArchiveCorruptException("TAR 读取失败", e)
            } ?: run {
                tar.close()
                throw ArchiveCorruptException("压缩包内找不到条目: $name")
            }
            if (!entry.isDirectory && normalizeEntryName(entry.name) == name) {
                return object : FilterInputStream(tar) {
                    override fun close() {
                        try {
                            super.close()
                        } finally {
                            stream.close()
                        }
                    }
                }
            }
        }
    }

    override fun close() = Unit
}
