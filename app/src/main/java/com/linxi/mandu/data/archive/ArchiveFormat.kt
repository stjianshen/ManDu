package com.linxi.mandu.data.archive

import java.io.File

enum class ArchiveFormat { ZIP, RAR, SEVEN_Z, TAR }

/**
 * 归档格式识别：优先魔数，扩展名兜底。
 */
object ArchiveFormatDetector {

    private val byExt: Map<String, ArchiveFormat> = mapOf(
        "zip" to ArchiveFormat.ZIP,
        "cbz" to ArchiveFormat.ZIP,
        "jar" to ArchiveFormat.ZIP,
        "rar" to ArchiveFormat.RAR,
        "cbr" to ArchiveFormat.RAR,
        "7z" to ArchiveFormat.SEVEN_Z,
        "cb7" to ArchiveFormat.SEVEN_Z,
        "tar" to ArchiveFormat.TAR,
        "cbt" to ArchiveFormat.TAR,
    )

    fun byExtension(name: String): ArchiveFormat? =
        byExt[name.substringAfterLast('.', "").lowercase()]

    /** 识别文件是否为受支持的归档；是则返回格式，否则 null。 */
    fun detect(file: File): ArchiveFormat? {
        if (!file.isFile || file.length() < 4) return null
        val head = ByteArray(512)
        val n = file.inputStream().use { it.read(head) }
        if (n < 4) return null

        // ZIP: "PK" + (0x03 0x04 | 0x05 0x06 | 0x07 0x08)
        if (head[0] == 'P'.code.toByte() && head[1] == 'K'.code.toByte() &&
            (head[2] == 3.toByte() || head[2] == 5.toByte() || head[2] == 7.toByte())
        ) {
            return ArchiveFormat.ZIP
        }
        // RAR: "Rar!\x1a\x07" （RAR4 以 \x00 结尾，RAR5 以 \x01 00 结尾）
        if (head[0] == 'R'.code.toByte() && head[1] == 'a'.code.toByte() &&
            head[2] == 'r'.code.toByte() && head[3] == '!'.code.toByte() &&
            head[4] == 0x1A.toByte() && head[5] == 0x07.toByte()
        ) {
            return ArchiveFormat.RAR
        }
        // 7z: 37 7A BC AF 27 1C
        if (head[0] == 0x37.toByte() && head[1] == 0x7A.toByte() && head[2] == 0xBC.toByte() &&
            head[3] == 0xAF.toByte() && head[4] == 0x27.toByte() && head[5] == 0x1C.toByte()
        ) {
            return ArchiveFormat.SEVEN_Z
        }
        // TAR: 偏移 257 处 "ustar"
        if (n >= 262 && String(head, 257, 5, Charsets.US_ASCII) == "ustar") {
            return ArchiveFormat.TAR
        }
        return byExtension(file.name)
    }
}
