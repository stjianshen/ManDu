package com.linxi.mandu.data.archive

import com.github.junrar.Archive
import com.github.junrar.ArchiveOptions
import com.github.junrar.exception.BadRarArchiveException
import com.github.junrar.exception.CorruptHeaderException
import com.github.junrar.exception.CrcErrorException
import com.github.junrar.exception.MainHeaderNullException
import com.github.junrar.exception.NotRarArchiveException
import com.github.junrar.exception.RarException
import com.github.junrar.exception.UnsupportedDictionarySizeException
import com.github.junrar.exception.UnsupportedRarEncryptedException
import com.github.junrar.exception.UnsupportedRarMethodException
import com.github.junrar.exception.UnsupportedRarVersionException
import com.github.junrar.rarfile.FileHeader
import java.io.File
import java.io.FilterInputStream
import java.io.IOException
import java.io.InputStream

/**
 * RAR/CBR：junrar 8.x 实现（RAR4/RAR5/RAR7，含密码与加密头）。
 *
 * junrar 的 [Archive] 非线程安全，同一 reader 同一时刻只允许一个打开的流。
 */
class RarArchiveReader(file: File, password: CharArray?) : ArchiveReader {

    override val format: ArchiveFormat = ArchiveFormat.RAR

    private val archive: Archive
    private val byName: Map<String, FileHeader>
    override val entries: List<ArchiveEntryInfo>

    override var isEncrypted: Boolean = false
        private set

    init {
        val options = ArchiveOptions.builder()
            .maxDictionarySize(512L * 1024 * 1024)
            .apply { if (password != null && password.isNotEmpty()) password(password) }
            .build()
        val opened: Archive
        try {
            opened = Archive(file, options)
        } catch (e: com.github.junrar.exception.WrongPasswordException) {
            throw if (password != null && password.isNotEmpty()) WrongPasswordException()
            else PasswordRequiredException()
        } catch (e: UnsupportedRarEncryptedException) {
            throw PasswordRequiredException()
        } catch (e: UnsupportedRarVersionException) {
            throw ArchiveCorruptException("RAR 版本不支持", e)
        } catch (e: UnsupportedDictionarySizeException) {
            throw ArchiveCorruptException("RAR 字典过大/不支持", e)
        } catch (e: BadRarArchiveException) {
            throw ArchiveCorruptException("RAR 文件损坏", e)
        } catch (e: CorruptHeaderException) {
            throw ArchiveCorruptException("RAR 头部损坏", e)
        } catch (e: MainHeaderNullException) {
            throw ArchiveCorruptException("RAR 主头部缺失", e)
        } catch (e: NotRarArchiveException) {
            throw ArchiveCorruptException("不是 RAR 文件", e)
        } catch (e: RarException) {
            throw ArchiveCorruptException(e.message ?: "RAR 读取失败", e)
        }
        archive = opened
        val map = LinkedHashMap<String, FileHeader>()
        var encrypted = false
        opened.fileHeaders.forEach { h ->
            if (h.isEncrypted) encrypted = true
            if (!h.isDirectory) {
                val name = normalizeEntryName(h.fileName)
                if (name.isNotEmpty()) map[name] = h
            }
        }
        byName = map
        entries = map.map { (name, header) -> ArchiveEntryInfo(name, header.fullUnpackSize, false) }
        isEncrypted = encrypted
    }

    override fun openEntry(name: String, password: CharArray?): InputStream {
        val header = byName[name]
            ?: throw ArchiveCorruptException("压缩包内找不到条目: $name")
        return try {
            guardRead(archive.getInputStream(header))
        } catch (e: com.github.junrar.exception.WrongPasswordException) {
            throw WrongPasswordException()
        } catch (e: UnsupportedRarEncryptedException) {
            throw PasswordRequiredException()
        } catch (e: RarException) {
            throw translate(e)
        }
    }

    override fun close() {
        try {
            archive.close()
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
        } catch (e: IOException) {
            // junrar 读取阶段可能把密码/CRC 错误包在 IOException 里
            val cause = e.cause
            if (cause != null) throw translate(cause)
            throw e
        }
    }

    private fun translate(e: Throwable): IOException = when (e) {
        is com.github.junrar.exception.WrongPasswordException -> WrongPasswordException()
        is UnsupportedRarEncryptedException -> PasswordRequiredException()
        is CrcErrorException -> ArchiveCorruptException("CRC 校验失败", e)
        is UnsupportedRarMethodException -> ArchiveCorruptException("压缩方法不支持", e)
        is UnsupportedDictionarySizeException -> ArchiveCorruptException("字典过大/不支持", e)
        is IOException -> e
        else -> ArchiveCorruptException(e.message ?: "RAR 读取失败", e)
    }
}
