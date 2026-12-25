package com.sysadmindoc.guitartuner.tuning

import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChromaticNoteTest {
    @Test
    fun resolvesA4Exactly() {
        val result = ChromaticNote.resolve(440.0)
        assertEquals("A4", result.scientificPitch)
        assertTrue(abs(result.cents) < 0.001)
    }

    @Test
    fun resolvesMiddleC() {
        val result = ChromaticNote.resolve(261.63)
        assertEquals("C4", result.scientificPitch)
        assertTrue(abs(result.cents) < 1.0)
    }

    @Test
    fun resolvesLowE() {
        val result = ChromaticNote.resolve(82.41)
        assertEquals("E2", result.scientificPitch)
        assertTrue(abs(result.cents) < 1.0)
    }

    @Test
    fun resolvesSharpNote() {
        val result = ChromaticNote.resolve(450.0)
        assertEquals("A4", result.scientificPitch)
        assertTrue(result.cents > 0)
    }

    @Test
    fun resolvesFlatNote() {
        val result = ChromaticNote.resolve(430.0)
        assertEquals("A4", result.scientificPitch)
        assertTrue(result.cents < 0)
    }

    @Test
    fun spellsAccidentalsAsSharpsByDefaultAndAsFlatsWhenAsked() {
        assertEquals("A#4", ChromaticNote.resolve(466.16).scientificPitch)
        assertEquals("Bb4", ChromaticNote.resolve(466.16, useFlats = true).scientificPitch)
        assertEquals("E2", ChromaticNote.resolve(82.41, useFlats = true).scientificPitch)

        val chromatic = TuningAnalyzer(
            strings = StandardGuitarTuning.strings,
            targetSelection = TuningTargetSelection.chromatic(),
            useFlats = true,
        ).analyze(
            com.sysadmindoc.guitartuner.pitch.PitchEstimate(
                frequencyHz = 466.16,
                confidence = 0.95,
                rms = 0.25,
                clipping = false,
                status = com.sysadmindoc.guitartuner.pitch.SignalStatus.Detected,
            ),
        )
        assertEquals("Bb4", chromatic.target?.scientificPitch)
        assertEquals("Sib4", chromatic.target?.solfegePitch)
    }

    @Test
    fun usesCustomA4Calibration() {
        val result = ChromaticNote.resolve(442.0, a4Hz = 442.0)
        assertEquals("A4", result.scientificPitch)
        assertTrue(abs(result.cents) < 0.001)
    }
}
