package com.linxi.mandu.data.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageFilesTest {

    @Test
    fun recognizesSupportedImagesCaseInsensitively() {
        listOf("a.jpg", "b.JPEG", "c.PNG", "d.webp", "e.gif", "f.bmp", "g.avif", "h.heic", "i.jfif").forEach {
            assertTrue(it, ImageFiles.isImage(it))
        }
    }

    @Test
    fun rejectsNonImages() {
        listOf("a.txt", "b.zip", "c.cbz", "d.png.txt", "noext", "e.tif", "f.tiff").forEach {
            assertFalse(it, ImageFiles.isImage(it))
        }
    }

    @Test
    fun mimeMapping() {
        assertEquals("image/jpeg", ImageFiles.mimeOf("x.JPG"))
        assertEquals("image/png", ImageFiles.mimeOf("x.png"))
        assertEquals("image/gif", ImageFiles.mimeOf("x.gif"))
        assertEquals("application/octet-stream", ImageFiles.mimeOf("x.bin"))
    }

    @Test
    fun extensionLowercased() {
        assertEquals("png", ImageFiles.extensionOf("A.PNG"))
    }
}
