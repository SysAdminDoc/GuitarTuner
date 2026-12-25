package com.sysadmindoc.guitartuner.tuning

import com.sysadmindoc.guitartuner.pitch.PitchDetectorConfig
import com.sysadmindoc.guitartuner.pitch.YinPitchDetector
import kotlin.math.PI
import kotlin.math.pow
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Test

class IntonationTest {
    // The range the intonation screen listens over for a standard guitar.
    private val detector = YinPitchDetector(PitchDetectorConfig(minFrequencyHz = 70.0, maxFrequencyHz = 990.0))

    @Test
    fun aSharpFrettedTwelfthMovesTheSaddleAwayAndAFlatOneTowardTheNeck() {
        val harmonic = 2 * 329.63
        val harmonicHz = heard(harmonic)

        val sharp = Intonation.compare(harmonicHz, heard(harmonic * 2.0.pow(8.0 / 1200.0)))
        assertEquals(8.0, sharp.cents, 1.0)
        assertEquals(SaddleMove.AwayFromNeck, sharp.move)

        val flat = Intonation.compare(harmonicHz, heard(harmonic * 2.0.pow(-6.0 / 1200.0)))
        assertEquals(-6.0, flat.cents, 1.0)
        assertEquals(SaddleMove.TowardNeck, flat.move)

        assertEquals(SaddleMove.None, Intonation.compare(harmonicHz, heard(harmonic)).move)
    }

    private fun heard(frequencyHz: Double): Double {
        val sampleRate = 48_000
        val samples = FloatArray(8192) { index ->
            (0.5 * sin(2.0 * PI * frequencyHz * index / sampleRate)).toFloat()
        }
        return requireNotNull(detector.detect(samples, sampleRate).frequencyHz)
    }
}
