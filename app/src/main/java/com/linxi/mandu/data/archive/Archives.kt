package com.linxi.mandu.data.archive

import java.io.File

/** 归档 reader 工厂。 */
object Archives {

    /**
     * 打开归档。7z/rar 的头部加密只能靠密码解开，因此构造时就要提供密码；
     * zip 允许后置密码（[ArchiveReader.openEntry] 的 password 参数）。
     */
    fun open(file: File, password: CharArray? = null): ArchiveReader {
        val format = ArchiveFormatDetector.detect(file)
            ?: throw ArchiveCorruptException("不是受支持的压缩包: ${file.name}")
        return when (format) {
            ArchiveFormat.ZIP -> ZipArchiveReader(file)
            ArchiveFormat.RAR -> RarArchiveReader(file, password)
            ArchiveFormat.SEVEN_Z -> SevenZArchiveReader(file, password)
            ArchiveFormat.TAR -> TarArchiveReader(file)
        }
    }
}
