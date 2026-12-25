package com.sysadmindoc.guitartuner.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class ReadoutFormatTest {

    @Test
    fun sampleRatesReadAsKilohertz() {
        assertEquals("48", formatKilohertz(48_000))
        assertEquals("44.1", formatKilohertz(44_100))
    }
}
