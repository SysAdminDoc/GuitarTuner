package com.sysadmindoc.guitartuner.audio

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TonePlayerTest {
    @Test
    fun playableReferenceToneFrequencyRequiresFinitePracticalAudioRange() {
        assertTrue(isPlayableReferenceToneFrequency(82.41))
        assertTrue(isPlayableReferenceToneFrequency(440.0))
        assertTrue(isPlayableReferenceToneFrequency(5_000.0))

        assertFalse(isPlayableReferenceToneFrequency(19.99))
        assertFalse(isPlayableReferenceToneFrequency(5_000.1))
        assertFalse(isPlayableReferenceToneFrequency(Double.NaN))
        assertFalse(isPlayableReferenceToneFrequency(Double.POSITIVE_INFINITY))
        assertFalse(isPlayableReferenceToneFrequency(Double.NEGATIVE_INFINITY))
    }

    @Test
    fun aBassToneCarriesOvertonesAndAHighToneStaysPure() {
        val bass = referenceToneSamples(41.20)
        val fundamental = levelAt(bass, 41.20)

        assertEquals(1.0 / 2.0, levelAt(bass, 82.40) / fundamental, 0.05)
        assertEquals(1.0 / 3.0, levelAt(bass, 123.60) / fundamental, 0.04)
        assertEquals(1.0 / 4.0, levelAt(bass, 164.80) / fundamental, 0.03)
        assertTrue("between two overtones", levelAt(bass, 103.0) / fundamental < 0.02)

        val a4 = referenceToneSamples(440.0)
        assertTrue("A4 overtone", levelAt(a4, 880.0) / levelAt(a4, 440.0) < 0.01)
    }

    @Test
    fun aBassToneNeverClipsAndStartsAndEndsAtSilence() {
        val bass = referenceToneSamples(41.20)
        val peak = bass.maxOf { abs(it.toInt()) }

        assertTrue("peak $peak", peak <= (0.4 * Short.MAX_VALUE).toInt())
        assertTrue("peak $peak", peak > (0.3 * Short.MAX_VALUE).toInt())
        assertEquals(0, bass.first().toInt())
        assertTrue("last sample ${bass.last()}", abs(bass.last().toInt()) <= 8)
    }

    /** Amplitude of one frequency in the buffer, by correlating against a sine and a cosine. */
    private fun levelAt(samples: ShortArray, frequencyHz: Double): Double {
        var real = 0.0
        var imaginary = 0.0
        for (index in samples.indices) {
            val phase = 2.0 * PI * frequencyHz * index / ReferenceToneSampleRate
            real += samples[index] * cos(phase)
            imaginary += samples[index] * sin(phase)
        }
        return sqrt(real * real + imaginary * imaginary) / samples.size
    }
}
