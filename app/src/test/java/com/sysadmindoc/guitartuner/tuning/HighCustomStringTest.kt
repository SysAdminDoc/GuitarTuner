package com.sysadmindoc.guitartuner.tuning

import com.sysadmindoc.guitartuner.pitch.PitchDetectorConfig
import com.sysadmindoc.guitartuner.pitch.SignalStatus
import com.sysadmindoc.guitartuner.pitch.YinPitchDetector
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HighCustomStringTest {
    // Mandolin, high string first in the file: E5 A4 D4 G3.
    private val mandolin = TuningDefinition(
        id = "mandolin",
        name = "Mandolin",
        strings = listOf(
            GuitarString(stringNumber = 4, name = "G", scientificPitch = "G3", frequencyHz = 196.00),
            GuitarString(stringNumber = 3, name = "D", scientificPitch = "D4", frequencyHz = 293.66),
            GuitarString(stringNumber = 2, name = "A", scientificPitch = "A4", frequencyHz = 440.00),
            GuitarString(stringNumber = 1, name = "E", scientificPitch = "E5", frequencyHz = 659.26),
        ),
        isBuiltIn = false,
    )

    @Test
    fun aStringUpTo1400HzSavesAndImportsAndAMandolinE5ReadsInTune() {
        val highest = mandolin.copy(
            strings = mandolin.strings.map {
                if (it.stringNumber == 1) it.copy(scientificPitch = "F6", frequencyHz = 1_396.91) else it
            },
        )
        val roundTripped = CustomTuningJsonCodec.decode(CustomTuningJsonCodec.encode(listOf(highest)))
        assertTrue(roundTripped.errors.toString(), roundTripped.errors.isEmpty())
        assertEquals(listOf(highest), roundTripped.tunings)

        val tooHigh = highest.copy(
            strings = highest.strings.map { if (it.stringNumber == 1) it.copy(frequencyHz = 1_400.5) else it },
        )
        assertTrue(CustomTuningJsonCodec.decode(CustomTuningJsonCodec.encode(listOf(tooHigh))).tunings.isEmpty())

        val tuning = GuitarTunings.catalog(listOf(mandolin)).find(mandolin.id)
        val detector = YinPitchDetector(
            PitchDetectorConfig(minFrequencyHz = tuning.minFrequencyHz, maxFrequencyHz = tuning.maxFrequencyHz),
        )
        val frame = FloatArray(4_096) { index ->
            val phase = 2.0 * PI * 659.26 * index / SampleRate
            ((0.5 * sin(phase) + 0.2 * sin(2.0 * phase)) * 0.8).toFloat()
        }
        val estimate = detector.detect(frame, SampleRate)
        assertEquals(SignalStatus.Detected, estimate.status)

        val measurement = TuningAnalyzer(tuning.strings).analyze(estimate)
        assertEquals(1, measurement.target?.stringNumber)
        assertTrue("read ${estimate.frequencyHz} (${measurement.cents} cents)", abs(measurement.cents ?: 99.0) < 2.0)
        assertEquals(TuningStatus.InTune, measurement.status)
    }

    private companion object {
        const val SampleRate = 48_000
    }
}
