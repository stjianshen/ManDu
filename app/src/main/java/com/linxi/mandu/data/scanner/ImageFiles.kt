package com.linxi.mandu.data.scanner

/**
 * 图片文件识别与 MIME 推断。
 * 只收录 BitmapFactory/ImageDecoder 能解码的格式（tif/tiff 等不支持的不算页）。
 */
object ImageFiles {

    private val extToMime: Map<String, String> = mapOf(
        "jpg" to "image/jpeg",
        "jpeg" to "image/jpeg",
        "jfif" to "image/jpeg",
        "png" to "image/png",
        "webp" to "image/webp",
        "gif" to "image/gif",
        "bmp" to "image/bmp",
        "avif" to "image/avif",
        "heic" to "image/heic",
        "heif" to "image/heif",
    )

    fun isImage(name: String): Boolean =
        extToMime.containsKey(name.substringAfterLast('.', "").lowercase())

    fun mimeOf(name: String): String =
        extToMime[name.substringAfterLast('.', "").lowercase()] ?: "application/octet-stream"

    fun extensionOf(name: String): String = name.substringAfterLast('.', "").lowercase()
}
