package com.sysadmindoc.guitartuner.audio

import com.sysadmindoc.guitartuner.tuning.TuningStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SoundCuesTest {

    @Test
    fun flatIsOneLowBeepSharpIsOneHighBeepAndInTuneIsTwo() {
        val flat = soundCueBeeps(soundCueFor(TuningStatus.TuneUp)!!)
        val sharp = soundCueBeeps(soundCueFor(TuningStatus.TuneDown)!!)
        val inTune = soundCueBeeps(soundCueFor(TuningStatus.InTune)!!)

        assertEquals(1, flat.size)
        assertEquals(1, sharp.size)
        assertTrue(flat.single() < sharp.single())
        assertEquals(2, inTune.size)
        assertTrue(soundCueSamples(SoundCue.InTune).size > soundCueSamples(SoundCue.Flat).size)
    }

    @Test
    fun readingsStopWhileSoundPlaysAndFor400MillisecondsAfter() {
        var now = 10_000L
        val hold = ReadingHold { now }
        assertFalse(hold.isHolding())

        hold.pause()
        now += 1_500
        assertTrue("speech is still playing", hold.isHolding())

        hold.resume()
        now += 399
        assertTrue("still inside the 400 ms tail", hold.isHolding())
        now += 1
        assertFalse(hold.isHolding())
    }
}
