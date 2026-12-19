package com.linxi.mandu.data.scanner

import net.lingala.zip4j.ZipFile
import net.lingala.zip4j.model.ZipParameters
import net.lingala.zip4j.model.enums.AesKeyStrength
import net.lingala.zip4j.model.enums.CompressionMethod
import net.lingala.zip4j.model.enums.EncryptionMethod
import org.apache.commons.compress.archivers.sevenz.SevenZArchiveEntry
import org.apache.commons.compress.archivers.sevenz.SevenZOutputFile
import org.apache.commons.compress.archivers.tar.TarArchiveEntry
import org.apache.commons.compress.archivers.tar.TarArchiveOutputStream
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.charset.Charset
import java.nio.file.Files

/** 测试用最小 1x1 PNG。 */
val PNG_1X1: ByteArray = java.util.Base64.getDecoder().decode(
    "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII="
)

fun newTempDir(prefix: String = "mandu-test"): File =
    Files.createTempDirectory(prefix).toFile().also { it.deleteOnExit() }

fun File.writeBytes(name: String, bytes: ByteArray = PNG_1X1): File {
    val f = File(this, name)
    f.parentFile?.mkdirs()
    f.writeBytes(bytes)
    return f
}

fun File.writeImage(name: String): File = writeBytes(name, PNG_1X1)

fun makeZip(
    target: File,
    entries: Map<String, ByteArray>,
    charset: Charset = Charsets.UTF_8,
    password: CharArray? = null,
) {
    target.parentFile?.mkdirs()
    val zip = ZipFile(target)
    zip.setCharset(charset)
    if (password != null) zip.setPassword(password)
    val params = ZipParameters().apply {
        compressionMethod = CompressionMethod.DEFLATE
        if (password != null) {
            setEncryptFiles(true)
            encryptionMethod = EncryptionMethod.AES
            aesKeyStrength = AesKeyStrength.KEY_STRENGTH_256
        }
    }
    entries.forEach { (name, bytes) ->
        params.fileNameInZip = name
        zip.addStream(ByteArrayInputStream(bytes), params)
    }
}

fun make7z(
    target: File,
    entries: Map<String, ByteArray>,
    password: CharArray? = null,
) {
    target.parentFile?.mkdirs()
    val out = SevenZOutputFile(target, password)
    try {
        entries.forEach { (name, bytes) ->
            val entry = SevenZArchiveEntry()
            entry.name = name
            entry.size = bytes.size.toLong()
            entry.setHasStream(true)
            out.putArchiveEntry(entry)
            out.write(bytes)
            out.closeArchiveEntry()
        }
        out.finish()
    } finally {
        out.close()
    }
}

fun makeTar(target: File, entries: Map<String, ByteArray>) {
    target.parentFile?.mkdirs()
    target.outputStream().use { out ->
        TarArchiveOutputStream(out).use { tar ->
            entries.forEach { (name, bytes) ->
                val entry = TarArchiveEntry(name)
                entry.size = bytes.size.toLong()
                tar.putArchiveEntry(entry)
                tar.write(bytes)
                tar.closeArchiveEntry()
            }
            tar.finish()
        }
    }
}

fun deleteRecursively(dir: File) {
    dir.listFiles()?.forEach { child ->
        if (child.isDirectory) deleteRecursively(child) else child.delete()
    }
    dir.delete()
}
