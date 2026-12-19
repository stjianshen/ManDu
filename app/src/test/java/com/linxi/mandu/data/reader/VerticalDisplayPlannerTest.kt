package com.linxi.mandu.data.reader

import org.junit.Assert.assertEquals
import org.junit.Test

class VerticalDisplayPlannerTest {

    @Test
    fun widePagesSplitIntoTopBottom() {
        val plan = VerticalDisplayPlanner.plan(listOf(1.5f, 0.7f), splitWide = true)
        assertEquals(3, plan.size)
        assertEquals(DisplayPage(0, SLICE_TOP), plan[0])
        assertEquals(DisplayPage(0, SLICE_BOTTOM), plan[1])
        assertEquals(DisplayPage(1, SLICE_FULL), plan[2])
    }

    @Test
    fun splitDisabledKeepsSingleItem() {
        val plan = VerticalDisplayPlanner.plan(listOf(1.5f, 0.7f, null), splitWide = false)
        assertEquals(3, plan.size)
        assertEquals(DisplayPage(0, SLICE_FULL), plan[0])
        assertEquals(DisplayPage(2, SLICE_FULL), plan[2])
    }
}
