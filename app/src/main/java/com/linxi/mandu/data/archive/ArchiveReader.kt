package com.linxi.mandu.data.archive

/** 归档内一个条目（文件）。 */
data class ArchiveEntryInfo(
    /** 归一化后的相对路径，统一使用 '/'。 */
    val name: String,
    val size: Long,
    val isDirectory: Boolean,
)

/**
 * 归档统一读取接口。实现内部负责格式/编码/密码细节。
 *
 * 约定：
 * - [entries] 在构造后即可用（若头部被加密且未提供正确密码，构造时抛 [PasswordRequiredException]）；
 * - [openEntry] 返回的流由调用方关闭；
 * - 不支持并发：同一个 reader 同一时刻只应有一个打开的流。
 */
interface ArchiveReader : AutoCloseable {
    val format: ArchiveFormat
    /** 是否加密（条目或头部）。未加密为 false。 */
    val isEncrypted: Boolean
    val entries: List<ArchiveEntryInfo>

    @Throws(PasswordRequiredException::class, WrongPasswordException::class, ArchiveCorruptException::class, java.io.IOException::class)
    fun openEntry(name: String, password: CharArray?): java.io.InputStream

    override fun close()
}
