package com.sysadmindoc.guitartuner.tuning

import com.sysadmindoc.guitartuner.pitch.PitchEstimate
import com.sysadmindoc.guitartuner.pitch.SignalStatus
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TuningAnalyzerTest {
    private val analyzer = TuningAnalyzer(StandardGuitarTuning.strings)

    @Test
    fun mapsEveryStandardStringToItself() {
        for (string in StandardGuitarTuning.strings) {
            val measurement = analyzer.analyze(detectedPitch(string.frequencyHz))

            assertEquals("${string.scientificPitch} should be in tune", TuningStatus.InTune, measurement.status)
            assertEquals(string, measurement.target)
            assertTrue(kotlin.math.abs(measurement.cents ?: 99.0) < 0.5)
        }
    }

    @Test
    fun mapsDetectedLowEToInTuneString() {
        val measurement = analyzer.analyze(detectedPitch(82.41))

        assertEquals(TuningStatus.InTune, measurement.status)
        assertEquals("Low E", measurement.target?.name)
        assertTrue(kotlin.math.abs(measurement.cents ?: 99.0) < 0.5)
    }

    @Test
    fun correctsLowESecondHarmonicToFundamental() {
        val measurement = analyzer.analyze(detectedPitch(164.82))

        assertEquals(TuningStatus.InTune, measurement.status)
        assertEquals("Low E", measurement.target?.name)
        assertTrue(kotlin.math.abs((measurement.frequencyHz ?: 0.0) - 82.41) < 0.01)
        assertTrue(kotlin.math.abs(measurement.cents ?: 99.0) < 0.5)
    }

    @Test
    fun correctsASecondHarmonicToFundamental() {
        val measurement = analyzer.analyze(detectedPitch(220.0))

        assertEquals(TuningStatus.InTune, measurement.status)
        assertEquals("A", measurement.target?.name)
        assertTrue(kotlin.math.abs((measurement.frequencyHz ?: 0.0) - 110.0) < 0.01)
        assertTrue(kotlin.math.abs(measurement.cents ?: 99.0) < 0.5)
    }

    @Test
    fun guidedModeLocksOntoSelectedString() {
        val guidedLowE = TuningAnalyzer(
            strings = StandardGuitarTuning.strings,
            targetSelection = TuningTargetSelection.guided(6),
        )

        val measurement = guidedLowE.analyze(detectedPitch(80.0))

        assertEquals(TuningStatus.TuneUp, measurement.status)
        assertEquals("Low E", measurement.target?.name)
    }

    @Test
    fun guidedHarmonicAtTwiceTheTargetReadsAsThatStringInTune() {
        val guidedLowE = TuningAnalyzer(
            strings = StandardGuitarTuning.strings,
            targetSelection = TuningTargetSelection.guided(6),
        )

        val measurement = guidedLowE.analyze(detectedPitch(2 * 82.41))

        assertEquals(TuningStatus.InTune, measurement.status)
        assertEquals(6, measurement.target?.stringNumber)
    }

    @Test
    fun guidedModeRejectsWrongOpenString() {
        val guidedLowE = TuningAnalyzer(
            strings = StandardGuitarTuning.strings,
            targetSelection = TuningTargetSelection.guided(6),
        )

        val measurement = guidedLowE.analyze(detectedPitch(110.0))

        assertEquals(TuningStatus.NoStringDetected, measurement.status)
        assertEquals(null, measurement.target)
    }

    @Test
    fun autoModeSelectsNearestStrummedString() {
        val measurement = analyzer.analyze(detectedPitch(110.0))

        assertEquals(TuningStatus.InTune, measurement.status)
        assertEquals("A", measurement.target?.name)
    }

    @Test
    fun keepsTrueDStringAtFundamental() {
        val measurement = analyzer.analyze(detectedPitch(146.83))

        assertEquals(TuningStatus.InTune, measurement.status)
        assertEquals("D", measurement.target?.name)
        assertTrue(kotlin.math.abs((measurement.frequencyHz ?: 0.0) - 146.83) < 0.01)
        assertTrue(kotlin.math.abs(measurement.cents ?: 99.0) < 0.5)
    }

    @Test
    fun reportsTuneUpWhenStringIsFlat() {
        val measurement = analyzer.analyze(detectedPitch(80.0))

        assertEquals(TuningStatus.TuneUp, measurement.status)
        assertEquals("Low E", measurement.target?.name)
    }

    @Test
    fun reportsTuneDownWhenStringIsSharp() {
        val measurement = analyzer.analyze(detectedPitch(85.0))

        assertEquals(TuningStatus.TuneDown, measurement.status)
        assertEquals("Low E", measurement.target?.name)
    }

    @Test
    fun usesConfiguredCentsToleranceForInTuneWindow() {
        val strict = TuningAnalyzer(StandardGuitarTuning.strings, inTuneCents = 5.0)
        val relaxed = TuningAnalyzer(StandardGuitarTuning.strings, inTuneCents = 10.0)
        val eightCentsSharp = frequencyWithCents(StandardGuitarTuning.strings.first().frequencyHz, 8.0)

        assertEquals(TuningStatus.TuneDown, strict.analyze(detectedPitch(eightCentsSharp)).status)
        assertEquals(TuningStatus.InTune, relaxed.analyze(detectedPitch(eightCentsSharp)).status)
    }

    @Test
    fun chromaticModeResolvesAnyPitch() {
        val chromatic = TuningAnalyzer(
            strings = StandardGuitarTuning.strings,
            targetSelection = TuningTargetSelection.chromatic(),
        )
        val measurement = chromatic.analyze(detectedPitch(261.63))

        assertEquals(TuningStatus.InTune, measurement.status)
        assertEquals("C4", measurement.target?.scientificPitch)
        assertTrue(kotlin.math.abs(measurement.cents ?: 99.0) < 1.0)
    }

    @Test
    fun chromaticModeReportsSharpNote() {
        val chromatic = TuningAnalyzer(
            strings = StandardGuitarTuning.strings,
            targetSelection = TuningTargetSelection.chromatic(),
        )
        val measurement = chromatic.analyze(detectedPitch(450.0))

        assertEquals(TuningStatus.TuneDown, measurement.status)
        assertEquals("A4", measurement.target?.scientificPitch)
    }

    @Test
    fun dropDTuningMapsLowDCorrectly() {
        val dropD = TuningAnalyzer(GuitarTunings.dropD.strings)
        val measurement = dropD.analyze(detectedPitch(73.42))

        assertEquals(TuningStatus.InTune, measurement.status)
        assertEquals("D", measurement.target?.name)
    }

    @Test
    fun bassStandardMapsLowECorrectly() {
        val bass = TuningAnalyzer(
            strings = GuitarTunings.bassStandard.strings,
            inTuneCents = 5.0,
        )
        val measurement = bass.analyze(detectedPitch(41.2))

        assertEquals(TuningStatus.InTune, measurement.status)
        assertEquals("E", measurement.target?.name)
    }

    @Test
    fun ukuleleStandardMapsHighACorrectly() {
        val uke = TuningAnalyzer(GuitarTunings.ukuleleStandard.strings)
        val measurement = uke.analyze(detectedPitch(440.0))

        assertEquals(TuningStatus.InTune, measurement.status)
        assertEquals("A", measurement.target?.name)
    }

    @Test
    fun overshootDetectedWhenFarAboveGuidedTarget() {
        val guidedHighE = TuningAnalyzer(
            strings = StandardGuitarTuning.strings,
            targetSelection = TuningTargetSelection.guided(1),
            overshootWarningCents = 300.0,
        )
        val measurement = guidedHighE.analyze(detectedPitch(400.0))

        assertEquals(TuningStatus.Overshoot, measurement.status)
        assertEquals("High E", measurement.target?.name)
    }

    @Test
    fun mapsHighNoiseEstimateToHighNoiseState() {
        val measurement = analyzer.analyze(
            PitchEstimate(
                frequencyHz = null,
                confidence = 0.0,
                rms = 0.2,
                clipping = false,
                status = SignalStatus.HighNoise,
            ),
        )

        assertEquals(TuningStatus.HighNoise, measurement.status)
    }

    @Test
    fun rejectsInvalidPitchFrequenciesWithoutCrashing() {
        listOf(0.0, -82.41, Double.NaN, Double.POSITIVE_INFINITY).forEach { invalidFrequency ->
            val measurement = analyzer.analyze(detectedPitch(invalidFrequency))

            assertEquals("frequency=$invalidFrequency", TuningStatus.NoStringDetected, measurement.status)
        }
    }

    @Test
    fun octaveHysteresisResistsShortG3G4Flips() {
        val hysteresisAnalyzer = TuningAnalyzer(StandardGuitarTuning.strings)
        val g3Hz = 196.0
        val g4Hz = 392.0

        val firstResult = hysteresisAnalyzer.analyze(detectedPitch(g4Hz))
        assertEquals("G", firstResult.target?.name)

        var flipCount = 0
        val sequence = listOf(g4Hz, g3Hz * 2.01, g4Hz, g3Hz * 1.99, g4Hz, g4Hz, g4Hz, g4Hz)
        var previousTarget: String? = firstResult.target?.name
        for (freq in sequence) {
            val result = hysteresisAnalyzer.analyze(detectedPitch(freq))
            if (result.target?.name != previousTarget) {
                flipCount++
            }
            previousTarget = result.target?.name
        }

        assertTrue(
            "Octave hysteresis should suppress most G3/G4 flips (got $flipCount)",
            flipCount <= 1,
        )
    }

    @Test
    fun emptyStringSetReturnsNoStringDetected() {
        val measurement = TuningAnalyzer(emptyList()).analyze(detectedPitch(110.0))

        assertEquals(TuningStatus.NoStringDetected, measurement.status)
        assertEquals(110.0, measurement.frequencyHz ?: 0.0, 0.0)
    }

    @Test
    fun aStringWithAnOffsetIsInTuneAtItsShiftedPitch() {
        val strings = StandardGuitarTuning.strings.map {
            if (it.stringNumber == 6) it.copy(centsOffset = -12.0) else it
        }
        val sweetened = TuningAnalyzer(strings)

        val shifted = sweetened.analyze(detectedPitch(frequencyWithCents(82.41, -12.0)))
        assertEquals(TuningStatus.InTune, shifted.status)
        assertEquals(6, shifted.target?.stringNumber)
        assertEquals(0.0, shifted.cents ?: 99.0, 0.5)

        val nominal = sweetened.analyze(detectedPitch(82.41))
        assertEquals(TuningStatus.TuneDown, nominal.status)
        assertEquals(12.0, nominal.cents ?: 99.0, 0.5)
    }

    private fun detectedPitch(frequencyHz: Double): PitchEstimate = PitchEstimate(
        frequencyHz = frequencyHz,
        confidence = 0.95,
        rms = 0.25,
        clipping = false,
        status = SignalStatus.Detected,
    )

    private fun frequencyWithCents(frequencyHz: Double, cents: Double): Double =
        frequencyHz * 2.0.pow(cents / 1200.0)
}
