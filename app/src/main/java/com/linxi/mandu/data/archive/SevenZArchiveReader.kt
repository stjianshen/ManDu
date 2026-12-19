package com.linxi.mandu.data.archive

import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry
import org.apache.commons.compress.archivers.sevenz.SevenZFile
import org.apache.commons.compress.utils.IOUtils
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

/**
 * 7z/CB7：commons-compress 实现（支持密码；加密头需要密码才能列出内容）。
 *
 * 注意：7z 的 AES 没有密码校验位，密码错误通常表现为解码异常/CRC 失败；
 * 带密码读取失败时统一按「密码错误」处理，交由 UI 重新输入。
 */
class SevenZArchiveReader(file: File, password: CharArray?) : ArchiveReader {

    override val format: ArchiveFormat = ArchiveFormat.SEVEN_Z

    private val sevenZ: SevenZFile
    private val byName: Map<String, SevenZArchiveEntry>
    override val entries: List<ArchiveEntryInfo>

    override var isEncrypted: Boolean = false
        private set

    init {
        val opened: SevenZFile
        try {
            opened = if (password != null && !password.isEmpty()) {
                SevenZFile(file, password)
            } else {
                SevenZFile(file)
            }
        } catch (e: org.apache.commons.compress.PasswordRequiredException) {
            throw if (password != null && password.isNotEmpty()) WrongPasswordException()
            else PasswordRequiredException()
        } catch (e: IOException) {
            throw ArchiveCorruptException(e.message ?: "7z 打开失败", e)
        }
        sevenZ = opened
        val list = opened.entries.toList()
        val map = LinkedHashMap<String, SevenZArchiveEntry>()
        list.forEach { e ->
            if (!e.isDirectory && e.hasStream()) {
                val name = normalizeEntryName(e.name)
                if (name.isNotEmpty()) map[name] = e
            }
        }
        byName = map
        entries = map.map { (name, entry) -> ArchiveEntryInfo(name, entry.size, false) }
    }

    override fun openEntry(name: String, password: CharArray?): InputStream {
        val entry = byName[name]
            ?: throw ArchiveCorruptException("压缩包内找不到条目: $name")
        return try {
            guardRead(sevenZ.getInputStream(entry))
        } catch (e: org.apache.commons.compress.PasswordRequiredException) {
            throw PasswordRequiredException()
        } catch (e: IOException) {
            if (e.message?.contains("password", ignoreCase = true) == true) {
                throw WrongPasswordException()
            }
            throw ArchiveCorruptException(e.message ?: "7z 读取失败", e)
        }
    }

    override fun close() {
        try {
            sevenZ.close()
        } catch (_: IOException) {
            // 忽略
        }
    }

    private fun guardRead(input: InputStream): InputStream = object : FilterInputStream(input) {
        override fun read(): Int = guard { super.read() }
        override fun read(b: ByteArray, off: Int, len: Int): Int = guard { super.read(b, off, len) }
        override fun skip(n: Long): Long = guard { super.skip(n) }

        private fun <T> guard(block: () -> T): T = try {
            block()
        } catch (e: org.apache.commons.compress.PasswordRequiredException) {
            // 7z 内容加密但当前实例没有密码
            throw PasswordRequiredException()
        } catch (e: IOException) {
            val lower = (e.message ?: "").lowercase()
            if (lower.contains("password")) throw WrongPasswordException()
            throw ArchiveCorruptException(e.message ?: "7z 读取失败", e)
        }
    }
}

/** 复制 [InputStream] 全部内容（用于提取页到缓存文件）。 */
@Suppress("unused")
internal fun InputStream.copyToFile(target: File) {
    target.outputStream().use { out -> IOUtils.copy(this, out) }
}
