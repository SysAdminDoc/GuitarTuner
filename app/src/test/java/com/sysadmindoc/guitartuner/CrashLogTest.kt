package com.sysadmindoc.guitartuner

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class CrashLogTest {

    @get:Rule
    val temp = TemporaryFolder()

    @Test
    fun keepsTheLastFiveCrashesWithVersionsAndNothingTheUserTyped() {
        val folder = temp.newFolder("crashes")
        for (minute in 1..7) {
            val error = IllegalStateException(
                "Tuning “My secret name” failed",
                IllegalArgumentException("typed text 82,41"),
            )
            CrashLog.record(folder, "0.2.0 (7)", "Android 16 (API 36), Samsung SM-S931U", "main", error, minute * 60_000L)
        }

        val reports = CrashLog.reports(folder)
        assertEquals(CrashLog.MaxCrashes, reports.size)
        assertEquals("crash-420000.txt", reports.first().name)
        assertEquals("crash-180000.txt", reports.last().name)

        val text = reports.first().readText()
        assertTrue(text, text.startsWith("GuitarTuner 0.2.0 (7)\nAndroid 16 (API 36)"))
        assertTrue(text, text.contains("java.lang.IllegalStateException\n    at "))
        assertTrue(text, text.contains("Caused by: java.lang.IllegalArgumentException"))
        assertFalse(text, text.contains("secret"))
        assertFalse(text, text.contains("82,41"))

        CrashLog.deleteAll(folder)
        assertTrue(CrashLog.reports(folder).isEmpty())
    }
}
