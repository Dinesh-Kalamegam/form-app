package com.example.form

import org.junit.Assert.assertEquals
import org.junit.Test

class DisplayLogicTest {
    @Test
    fun burnInMovementIsContinuousAndSettlesAfterThreeSeconds() {
        val before = burnInOffset(19, 59_999, 37, 24f)
        val atBoundary = burnInOffset(20, 0, 37, 24f)
        assertEquals(before, atBoundary, 0.0001f)
        val end = burnInOffset(20, 3000, 37, 24f)
        assertEquals(end, burnInOffset(20, 45_000, 37, 24f), 0.0001f)
        assertEquals((atBoundary + end) / 2f, burnInOffset(20, 1500, 37, 24f), 0.0001f)
    }
}
