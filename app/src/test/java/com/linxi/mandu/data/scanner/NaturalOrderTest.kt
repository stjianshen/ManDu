package com.linxi.mandu.data.scanner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NaturalOrderTest {

    @Test
    fun numbersCompareNumerically() {
        assertTrue(NaturalOrder.compareNames("2.jpg", "10.jpg") < 0)
        assertTrue(NaturalOrder.compareNames("10.jpg", "2.jpg") > 0)
        assertEquals(0, NaturalOrder.compareNames("001.jpg", "1.jpg"))
        assertEquals(0, NaturalOrder.compareNames("1.jpg", "001.jpg"))
    }

    @Test
    fun caseInsensitive() {
        assertTrue(NaturalOrder.compareNames("A2.png", "a10.png") < 0)
        assertEquals(0, NaturalOrder.compareNames("Page.PNG", "page.png"))
    }

    @Test
    fun pathsCompareBySegments() {
        assertTrue(NaturalOrder.comparePaths("ch2/9.jpg", "ch10/1.jpg") < 0)
        assertTrue(NaturalOrder.comparePaths("ch10/2.jpg", "ch10/10.jpg") < 0)
        assertTrue(NaturalOrder.comparePaths("ch1/02.jpg", "ch1/1.jpg") > 0)
    }

    @Test
    fun shortPrefixComesFirst() {
        assertTrue(NaturalOrder.compareNames("page", "page1") < 0)
    }
}
