package com.sysadmindoc.guitartuner.tuning

import com.sysadmindoc.guitartuner.pitch.PitchEstimate
import com.sysadmindoc.guitartuner.pitch.SignalStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class TwelveStringTest {
    private val twelve = GuitarTunings.twelveStringStandard

    @Test
    fun guidedWalksTheCoursesInOrderAndAutoKnowsTheOctaveG() {
        assertEquals(
            listOf("E2", "E3", "A2", "A3", "D3", "D4", "G3", "G4", "B3", "B3", "E4", "E4"),
            twelve.strings.guidedOrder().map { it.scientificPitch },
        )

        val auto = TuningAnalyzer(twelve.strings, TuningTargetSelection.auto())
        val octaveG = auto.analyze(
            PitchEstimate(frequencyHz = 392.0, confidence = 0.95, rms = 0.05, clipping = false, status = SignalStatus.Detected),
        )

        assertEquals(TuningStatus.InTune, octaveG.status)
        assertEquals("G4", octaveG.target?.scientificPitch)
        assertEquals(StringRegister.Octave, octaveG.target?.register)
    }
}
