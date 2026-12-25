package com.sysadmindoc.guitartuner.pitch

import com.sysadmindoc.guitartuner.tuning.StandardGuitarTuning
import com.sysadmindoc.guitartuner.tuning.TuningAnalyzer
import com.sysadmindoc.guitartuner.tuning.TuningStatus
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class YinPitchDetectorTest {
    private val detector = YinPitchDetector()

    @Test
    fun detectsAllStandardGuitarStrings() {
        for (string in StandardGuitarTuning.strings) {
            val estimate = detector.detect(
                samples = guitarLikeSignal(frequencyHz = string.frequencyHz, secondHarmonicLevel = 0.18),
                sampleRate = SampleRate,
            )

            assertEquals("${string.scientificPitch} should be detected", SignalStatus.Detected, estimate.status)
            val frequencyHz = requireNotNull(estimate.frequencyHz)
            assertTrue(
                "${string.scientificPitch} expected ${string.frequencyHz}, got $frequencyHz",
                abs(frequencyHz - string.frequencyHz) < 1.5,
            )
        }
    }

    @Test
    fun detectsLowEWithSecondHarmonic() {
        val estimate = detector.detect(
            samples = guitarLikeSignal(frequencyHz = 82.41, secondHarmonicLevel = 0.32),
            sampleRate = SampleRate,
        )

        assertEquals(SignalStatus.Detected, estimate.status)
        assertNotNull(estimate.frequencyHz)
        assertTrue(abs(estimate.frequencyHz!! - 82.41) < 1.0)
    }

    @Test
    fun detectsNoisyLowE() {
        val estimate = detector.detect(
            samples = guitarLikeSignal(
                frequencyHz = 82.41,
                secondHarmonicLevel = 0.24,
                noiseLevel = 0.08,
            ),
            sampleRate = SampleRate,
        )

        assertEquals(SignalStatus.Detected, estimate.status)
        val frequencyHz = requireNotNull(estimate.frequencyHz)
        assertTrue(abs(frequencyHz - 82.41) < 1.25)
    }

    @Test
    fun detectsQuietPhoneDistanceAString() {
        val estimate = detector.detect(
            samples = guitarLikeSignal(
                frequencyHz = 110.0,
                secondHarmonicLevel = 0.006,
                noiseLevel = 0.001,
                fundamentalLevel = 0.012,
            ),
            sampleRate = SampleRate,
        )

        assertEquals(SignalStatus.Detected, estimate.status)
        val frequencyHz = requireNotNull(estimate.frequencyHz)
        assertTrue(abs(frequencyHz - 110.0) < 1.5)
    }

    @Test
    fun avoidsG3ToG4OctaveJumpWhenSecondHarmonicIsPresent() {
        val estimate = detector.detect(
            samples = guitarLikeSignal(frequencyHz = 196.0, secondHarmonicLevel = 0.40),
            sampleRate = SampleRate,
        )

        assertEquals(SignalStatus.Detected, estimate.status)
        assertNotNull(estimate.frequencyHz)
        assertTrue(abs(estimate.frequencyHz!! - 196.0) < 1.5)
        val frequencyHz = requireNotNull(estimate.frequencyHz)
        assertTrue(abs(frequencyHz - 392.0) > 100.0)
    }

    @Test
    fun analyzerCorrectsWeakLowEFundamentalWhenSecondHarmonicDominates() {
        val estimate = detector.detect(
            samples = guitarLikeSignal(
                frequencyHz = 82.41,
                fundamentalLevel = 0.18,
                secondHarmonicLevel = 1.0,
                noiseLevel = 0.02,
            ),
            sampleRate = SampleRate,
        )

        val measurement = TuningAnalyzer(StandardGuitarTuning.strings).analyze(estimate)

        assertEquals(TuningStatus.InTune, measurement.status)
        assertEquals("Low E", measurement.target?.name)
        assertNotNull(measurement.frequencyHz)
        assertTrue(abs(measurement.frequencyHz!! - 82.41) < 1.5)
    }

    @Test
    fun reportsSilenceForQuietInput() {
        val estimate = detector.detect(FloatArray(4096), SampleRate)

        assertEquals(SignalStatus.Silence, estimate.status)
        assertEquals(null, estimate.frequencyHz)
    }

    @Test
    fun honorsConfiguredNoiseGate() {
        val quietSignal = guitarLikeSignal(
            frequencyHz = 110.0,
            secondHarmonicLevel = 0.0,
            fundamentalLevel = 0.03,
        )
        val gatedDetector = YinPitchDetector(PitchDetectorConfig(silenceRms = 0.05))

        val estimate = gatedDetector.detect(quietSignal, SampleRate)

        assertEquals(SignalStatus.Silence, estimate.status)
    }

    @Test
    fun detectsAllStandardStringsAt48kHz() {
        for (string in StandardGuitarTuning.strings) {
            val estimate = detector.detect(
                samples = guitarLikeSignal(
                    frequencyHz = string.frequencyHz,
                    secondHarmonicLevel = 0.18,
                    sampleRate = SampleRate48k,
                ),
                sampleRate = SampleRate48k,
            )

            assertEquals("${string.scientificPitch} at 48kHz", SignalStatus.Detected, estimate.status)
            val frequencyHz = requireNotNull(estimate.frequencyHz)
            assertTrue(
                "${string.scientificPitch} at 48kHz expected ${string.frequencyHz}, got $frequencyHz",
                abs(frequencyHz - string.frequencyHz) < 1.5,
            )
        }
    }

    @Test
    fun lowStringsReadWithinHalfACentOnTheFirstFrame() {
        // Low E on guitar in a 4,096-sample frame, and low E and low B on bass in 8,192.
        for ((frequencyHz, frameSize, minHz) in listOf(
            Triple(82.41, 4_096, 70.0),
            Triple(41.20, 8_192, 25.0),
            Triple(30.87, 8_192, 25.0),
        )) {
            val estimate = YinPitchDetector(PitchDetectorConfig(minFrequencyHz = minHz, maxFrequencyHz = 450.0))
                .detect(
                    guitarLikeSignal(
                        frequencyHz,
                        secondHarmonicLevel = 0.64,
                        fundamentalLevel = 0.4,
                        sampleRate = SampleRate48k,
                    )
                        .copyOf(frameSize),
                    SampleRate48k,
                )

            val cents = 1200.0 * kotlin.math.ln(requireNotNull(estimate.frequencyHz) / frequencyHz) / kotlin.math.ln(2.0)
            assertTrue("$frequencyHz Hz read ${estimate.frequencyHz} ($cents cents)", abs(cents) < 0.5)
        }
    }

    @Test
    fun detectsBassLowEWithExtendedRange() {
        val bassDetector = YinPitchDetector(PitchDetectorConfig(minFrequencyHz = 35.0, maxFrequencyHz = 200.0))
        val estimate = bassDetector.detect(
            samples = guitarLikeSignal(frequencyHz = 41.2, secondHarmonicLevel = 0.15, sampleRate = SampleRate48k),
            sampleRate = SampleRate48k,
        )

        assertEquals(SignalStatus.Detected, estimate.status)
        val frequencyHz = requireNotNull(estimate.frequencyHz)
        assertTrue("Bass E1 expected 41.2, got $frequencyHz", abs(frequencyHz - 41.2) < 2.0)
    }

    @Test
    fun detectsUkuleleHighAWithNarrowRange() {
        val ukeDetector = YinPitchDetector(PitchDetectorConfig(minFrequencyHz = 200.0, maxFrequencyHz = 520.0))
        val estimate = ukeDetector.detect(
            samples = guitarLikeSignal(frequencyHz = 440.0, secondHarmonicLevel = 0.1),
            sampleRate = SampleRate,
        )

        assertEquals(SignalStatus.Detected, estimate.status)
        val frequencyHz = requireNotNull(estimate.frequencyHz)
        assertTrue("Ukulele A4 expected 440, got $frequencyHz", abs(frequencyHz - 440.0) < 1.5)
    }

    @Test
    fun reportsHighNoiseForLoudUnpitchedInput() {
        val random = Random(11)
        val noise = FloatArray(4096) {
            ((random.nextDouble() * 2.0 - 1.0) * 0.35).toFloat()
        }

        val estimate = detector.detect(noise, SampleRate)

        assertEquals(SignalStatus.HighNoise, estimate.status)
        assertEquals(null, estimate.frequencyHz)
    }

    private fun guitarLikeSignal(
        frequencyHz: Double,
        secondHarmonicLevel: Double,
        noiseLevel: Double = 0.0,
        fundamentalLevel: Double = 1.0,
        sampleRate: Int = SampleRate,
    ): FloatArray {
        val length = (sampleRate * 0.35).toInt()
        val random = Random(7)
        return FloatArray(length) { index ->
            val time = index / sampleRate.toDouble()
            val fundamental = sin(2.0 * PI * frequencyHz * time) * fundamentalLevel
            val harmonic = sin(2.0 * PI * frequencyHz * 2.0 * time) * secondHarmonicLevel
            val noise = (random.nextDouble() * 2.0 - 1.0) * noiseLevel
            ((fundamental + harmonic + noise) * 0.58).toFloat()
        }
    }

    private companion object {
        const val SampleRate = 44_100
        const val SampleRate48k = 48_000
    }
}
