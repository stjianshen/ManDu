package com.linxi.mandu.data.reader

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CropDetectorTest {

    private val white = 0xFFFFFFFF.toInt()
    private val art = 0xFF3366CC.toInt()

    private fun canvas(w: Int, h: Int): IntArray = IntArray(w * h) { white }

    private fun fillRect(pixels: IntArray, w: Int, h: Int, l: Int, t: Int, r: Int, b: Int) {
        for (y in t until b) for (x in l until r) pixels[y * w + x] = art
    }

    @Test
    fun detectsWhiteMargins() {
        val w = 200
        val h = 300
        val px = canvas(w, h)
        fillRect(px, w, h, 30, 40, 170, 260)
        val rect = CropDetector.detect(px, w, h)
        assertNotNull(rect)
        rect!!
        assertEquals(0.15f, rect.left, 0.02f)
        assertEquals(0.133f, rect.top, 0.02f)
        assertEquals(0.85f, rect.right, 0.02f)
        assertEquals(0.867f, rect.bottom, 0.02f)
    }

    @Test
    fun fullBleedNotCropped() {
        val w = 100
        val h = 100
        val px = canvas(w, h)
        fillRect(px, w, h, 0, 0, w, h)
        assertNull(CropDetector.detect(px, w, h))
    }

    @Test
    fun allWhiteNotCropped() {
        val px = canvas(100, 100)
        assertNull(CropDetector.detect(px, 100, 100))
    }

    @Test
    fun hugeMarginsRejected() {
        val w = 200
        val h = 300
        val px = canvas(w, h)
        fillRect(px, w, h, 90, 140, 110, 160)
        assertNull(CropDetector.detect(px, w, h))
    }
}
