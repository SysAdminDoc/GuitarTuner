package com.sysadmindoc.guitartuner.audio

import com.sysadmindoc.guitartuner.pitch.PhaseRefiner
import com.sysadmindoc.guitartuner.pitch.PitchDetectorConfig
import com.sysadmindoc.guitartuner.pitch.SignalStatus
import com.sysadmindoc.guitartuner.pitch.YinPitchDetector
import com.sysadmindoc.guitartuner.tuning.GuitarString
import com.sysadmindoc.guitartuner.tuning.GuitarTunings
import com.sysadmindoc.guitartuner.tuning.TuningDefinition
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LowStringAnalysisTest {
    @Test
    fun frameLengthFollowsTheLowestStringInPlay() {
        assertEquals(8_192, analysisFrameSize(GuitarTunings.bassStandard.strings))
        assertEquals(8_192, analysisFrameSize(fiveStringBass.strings))
        assertEquals(4_096, analysisFrameSize(GuitarTunings.standard.strings))
        assertEquals(4_096, analysisFrameSize(GuitarTunings.dropD.strings))
        assertEquals(4_096, analysisFrameSize(GuitarTunings.ukuleleStandard.strings))
    }

    @Test
    fun bassStringsWithALoudSecondHarmonicReadWithinTwoCents() {
        val tuning = GuitarTunings.catalog(listOf(fiveStringBass)).find(fiveStringBass.id)
        val frameSize = analysisFrameSize(tuning.strings)

        for (frequencyHz in listOf(41.20, 30.87)) {
            val detector = YinPitchDetector(
                PitchDetectorConfig(
                    minFrequencyHz = tuning.minFrequencyHz,
                    maxFrequencyHz = tuning.maxFrequencyHz,
                ),
            )
            val refiner = PhaseRefiner()
            val frames = 8
            val signal = FloatArray(frameSize + AnalysisHopSize * frames) { index ->
                val phase = 2.0 * PI * frequencyHz * index / SampleRate
                ((0.25 * sin(phase) + 0.40 * sin(2.0 * phase + 0.7)) * 0.9).toFloat()
            }

            for (frame in 0..frames) {
                val start = frame * AnalysisHopSize
                val samples = signal.copyOfRange(start, start + frameSize)
                val estimate = detector.detect(samples, SampleRate)
                assertEquals("$frequencyHz Hz frame $frame", SignalStatus.Detected, estimate.status)
                val refined = refiner.refine(
                    samples,
                    requireNotNull(estimate.frequencyHz),
                    SampleRate,
                    AnalysisHopSize,
                )
                val cents = 1200.0 * ln(refined / frequencyHz) / ln(2.0)
                assertTrue("$frequencyHz Hz frame $frame read $refined ($cents cents)", abs(cents) < 2.0)
            }
        }
    }

    private val fiveStringBass = TuningDefinition(
        id = "five_string_bass",
        name = "5-string bass",
        strings = listOf(
            GuitarString(stringNumber = 5, name = "B", scientificPitch = "B0", frequencyHz = 30.87),
            GuitarString(stringNumber = 4, name = "E", scientificPitch = "E1", frequencyHz = 41.20),
            GuitarString(stringNumber = 3, name = "A", scientificPitch = "A1", frequencyHz = 55.00),
            GuitarString(stringNumber = 2, name = "D", scientificPitch = "D2", frequencyHz = 73.42),
            GuitarString(stringNumber = 1, name = "G", scientificPitch = "G2", frequencyHz = 98.00),
        ),
        isBuiltIn = false,
    )

    private companion object {
        const val SampleRate = 48_000
    }
}
