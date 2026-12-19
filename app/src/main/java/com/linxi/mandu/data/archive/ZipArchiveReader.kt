package com.linxi.mandu.data.archive

import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.exception.ZipException
import net.lingala.zip4j.model.FileHeader
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream
import java.nio.charset.Charset

/**
 * ZIP/CBZ：zip4j 实现。
 * - 支持传统 PKWARE 与 AES 加密（打开条目时提供密码）；
 * - 中文旧包常见 GBK 文件名：先按 UTF-8 解码，出现替换字符则回退 GBK；
 * - 两种编码都无法列出条目时判定为损坏/不受支持。
 */
class ZipArchiveReader(file: File) : ArchiveReader {

    override val format: ArchiveFormat = ArchiveFormat.ZIP

    private val zip: ZipFile
    private val byName: Map<String, FileHeader>
    override val entries: List<ArchiveEntryInfo>

    override var isEncrypted: Boolean = false
        private set

    init {
        val opened = openBest(file)
        zip = opened.zip
        byName = opened.byName
        entries = byName.map { (name, header) -> ArchiveEntryInfo(name, header.uncompressedSize, false) }
        isEncrypted = try {
            zip.isEncrypted
        } catch (_: Exception) {
            false
        }
    }

    private class OpenedZip(val zip: ZipFile, val byName: Map<String, FileHeader>)

    private fun openBest(file: File): OpenedZip {
        val utf8 = tryOpen(file, Charsets.UTF_8)
        if (utf8 != null) {
            val hasMojibake = utf8.byName.keys.any { it.contains('\uFFFD') || it.contains('\u0000') }
            if (!hasMojibake) return OpenedZip(utf8.zip, utf8.byName)
            utf8.zip.close()
        }
        val gbk = tryOpen(file, Charset.forName("GBK"))
            ?: throw ArchiveCorruptException("无法读取 ZIP 条目（文件损坏或不受支持）")
        return OpenedZip(gbk.zip, gbk.byName)
    }

    private fun tryOpen(file: File, charset: Charset): OpenedZip? = try {
        val z = ZipFile(file)
        z.setCharset(charset)
        val map = LinkedHashMap<String, FileHeader>()
        z.fileHeaders.forEach { h ->
            if (!h.isDirectory) {
                val name = normalizeEntryName(h.fileName)
                if (name.isNotEmpty()) map[name] = h
            }
        }
        OpenedZip(z, map)
    } catch (e: Exception) {
        null
    }

    override fun openEntry(name: String, password: CharArray?): InputStream {
        val header = byName[name]
            ?: throw ArchiveCorruptException("压缩包内找不到条目: $name")
        try {
            if (password != null && !password.isEmpty()) zip.setPassword(password)
            return guardRead(zip.getInputStream(header))
        } catch (e: ZipException) {
            throw translate(e)
        }
    }

    override fun close() {
        try {
            zip.close()
        } catch (_: IOException) {
            // 忽略关闭异常
        }
    }

    private fun guardRead(input: InputStream): InputStream = object : FilterInputStream(input) {
        override fun read(): Int = guard { super.read() }
        override fun read(b: ByteArray, off: Int, len: Int): Int = guard { super.read(b, off, len) }
        override fun skip(n: Long): Long = guard { super.skip(n) }

        private fun <T> guard(block: () -> T): T = try {
            block()
        } catch (e: ZipException) {
            throw translate(e)
        }
    }

    private fun translate(e: ZipException): IOException {
        val lower = (e.message ?: "").lowercase()
        return when {
            lower.contains("wrong password") || lower.contains("wrong") -> WrongPasswordException()
            lower.contains("password") || lower.contains("encrypt") -> PasswordRequiredException()
            else -> ArchiveCorruptException(e.message ?: "zip 读取失败", e)
        }
    }
}
