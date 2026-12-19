package com.linxi.mandu.data.archive

import com.linxi.mandu.data.scanner.PNG_1X1
import com.linxi.mandu.data.scanner.deleteRecursively
import com.linxi.mandu.data.scanner.make7z
import com.linxi.mandu.data.scanner.makeZip
import com.linxi.mandu.data.scanner.newTempDir
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ZipArchiveReaderTest {

    @Test
    fun correctPasswordReadsOriginalBytes() {
        val dir = newTempDir("zip-right-pw")
        try {
            val file = File(dir, "enc.cbz")
            val password = "p@ss".toCharArray()
            makeZip(file, linkedMapOf("001.png" to PNG_1X1), password = password)
            val reader = Archives.open(file, password)
            try {
                assertTrue(reader.isEncrypted)
                val bytes = reader.openEntry("001.png", password).use { it.readBytes() }
                assertArrayEquals(PNG_1X1, bytes)
            } finally {
                reader.close()
            }
        } finally {
            deleteRecursively(dir)
        }
    }

    @Test
    fun wrongPasswordIsReported() {
        val dir = newTempDir("zip-wrong-pw")
        try {
            val file = File(dir, "enc.cbz")
            makeZip(file, linkedMapOf("001.png" to PNG_1X1), password = "right".toCharArray())
            val reader = Archives.open(file)
            var caught = false
            try {
                reader.openEntry("001.png", "wrong".toCharArray()).use { it.readBytes() }
            } catch (e: WrongPasswordException) {
                caught = true
            } catch (e: PasswordRequiredException) {
                caught = true
            } finally {
                reader.close()
            }
            assertTrue("wrong password should fail", caught)
        } finally {
            deleteRecursively(dir)
        }
    }

    @Test
    fun sevenZEncryptedRequiresPassword() {
        val dir = newTempDir("7z-enc")
        try {
            val file = File(dir, "enc.7z")
            make7z(file, linkedMapOf("001.png" to PNG_1X1), password = "secret".toCharArray())

            // 不带密码读取内容必须失败（或构造即要求密码）
            var failedWithoutPassword = false
            try {
                Archives.open(file).use { reader ->
                    try {
                        reader.openEntry("001.png", null).use { it.readBytes() }
                    } catch (e: PasswordRequiredException) {
                        failedWithoutPassword = true
                    }
                }
            } catch (e: PasswordRequiredException) {
                failedWithoutPassword = true
            }
            assertTrue("7z 无密码时不应能读出内容", failedWithoutPassword)

            val reader = Archives.open(file, "secret".toCharArray())
            try {
                val bytes = reader.openEntry("001.png", "secret".toCharArray()).use { it.readBytes() }
                assertArrayEquals(PNG_1X1, bytes)
            } finally {
                reader.close()
            }
        } finally {
            deleteRecursively(dir)
        }
    }
}
