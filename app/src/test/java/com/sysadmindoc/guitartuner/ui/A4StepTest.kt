package com.sysadmindoc.guitartuner.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class A4StepTest {
    @Test
    fun a4StepsByTenthsWithoutDriftAndShowsItsCentsFrom440() {
        assertEquals(440.1, stepA4Hz(440.0, 1), 0.0)
        assertEquals(439.9, stepA4Hz(440.0, -1), 0.0)

        var a4 = 440.0
        repeat(10) { a4 = stepA4Hz(a4, 1) }
        assertEquals(441.0, a4, 0.0)

        assertEquals(442.0, stepA4Hz(441.0, 10), 0.0)
        assertEquals(480.0, stepA4Hz(479.95, 1), 0.0)
        assertEquals(400.0, stepA4Hz(400.0, -10), 0.0)

        // 440.1 Hz is 0.39 cents sharp of 440, and 432 Hz is 31.8 cents flat.
        assertEquals(0.39, centsFrom440(440.1), 0.01)
        assertEquals(-31.77, centsFrom440(432.0), 0.01)
        assertEquals("+0.4", formatSignedOneDecimal(centsFrom440(440.1)))
    }
}
