package com.linxi.mandu.data.library

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ResumeResolverTest {

    @Test
    fun foundEntryKeepsExactIndex() {
        val pages = listOf("001.png", "002.png", "003.png")
        val r = ResumeResolver.resolve(pages, "002.png", 1)
        assertEquals(1, r.index)
        assertFalse(r.adjusted)
    }

    @Test
    fun missingEntryClampsToLastReadPage() {
        val pages = listOf("001.png", "003.png", "004.png")
        val r = ResumeResolver.resolve(pages, "002.png", 1)
        assertEquals(1, r.index)
        assertTrue(r.adjusted)
    }

    @Test
    fun missingEntryWithOutOfRangePageClampsToLast() {
        val pages = listOf("001.png", "002.png")
        val r = ResumeResolver.resolve(pages, "deleted.png", 42)
        assertEquals(1, r.index)
        assertTrue(r.adjusted)
    }

    @Test
    fun negativePageClampsToFirst() {
        val pages = listOf("001.png", "002.png")
        val r = ResumeResolver.resolve(pages, "deleted.png", -5)
        assertEquals(0, r.index)
        assertTrue(r.adjusted)
    }

    @Test
    fun neverReadStartsAtFirstPage() {
        val pages = listOf("001.png", "002.png")
        val r = ResumeResolver.resolve(pages, null, 0)
        assertEquals(0, r.index)
        assertFalse(r.adjusted)
        assertFalse(ResumeResolver.resolve(pages, "", 0).adjusted)
    }

    @Test
    fun emptyPagesSafe() {
        val r = ResumeResolver.resolve(emptyList(), "001.png", 3)
        assertEquals(0, r.index)
    }
}
