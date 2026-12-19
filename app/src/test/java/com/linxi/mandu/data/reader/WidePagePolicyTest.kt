package com.linxi.mandu.data.reader

import com.linxi.mandu.data.settings.ReadingMode
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidePagePolicyTest {

    @Test
    fun wideDetectionUsesPercentOverOne() {
        assertFalse(WidePagePolicy.isWide(null, 25))
        assertFalse(WidePagePolicy.isWide(1f, 25))
        assertFalse(WidePagePolicy.isWide(1.1f, 25))
        assertFalse(WidePagePolicy.isWide(1.2f, 25))
        assertTrue(WidePagePolicy.isWide(1.3f, 25))
        assertTrue(WidePagePolicy.isWide(1.6f, 25))
        assertFalse(WidePagePolicy.isWide(1.4f, 50))
        assertTrue(WidePagePolicy.isWide(1.6f, 50))
        assertTrue(WidePagePolicy.isWide(1.6f, 10))
    }

    @Test
    fun halfPageRequiresPageModeSingleNonGif() {
        assertTrue(
            WidePagePolicy.shouldHalfPage(
                enabled = true,
                readingMode = ReadingMode.PAGE,
                mime = "image/jpeg",
                ratio = 1.8f,
                thresholdPercent = 25,
            ),
        )
        assertFalse(
            WidePagePolicy.shouldHalfPage(true, ReadingMode.VERTICAL, "image/jpeg", 1.8f, 25),
        )
        assertFalse(
            WidePagePolicy.shouldHalfPage(true, ReadingMode.PAGE, "image/gif", 1.8f, 25),
        )
        assertFalse(
            WidePagePolicy.shouldHalfPage(false, ReadingMode.PAGE, "image/jpeg", 1.8f, 25),
        )
        assertFalse(
            WidePagePolicy.shouldHalfPage(true, ReadingMode.PAGE, "image/jpeg", 1.2f, 25),
        )
    }
}
