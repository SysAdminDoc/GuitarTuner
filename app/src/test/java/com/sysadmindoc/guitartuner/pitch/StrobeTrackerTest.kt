package com.sysadmindoc.guitartuner.pitch

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StrobeTrackerTest {

    @Test
    fun oneCentSharpDriftsAtTheBeatRateAndInTuneStandsStill() {
        val target = 110.0

        val sharp = turnsAfterFiveSeconds(target * 2.0.pow(1.0 / 1200.0), target)
        val beatHz = target * (2.0.pow(1.0 / 1200.0) - 1.0)
        assertEquals(beatHz * Seconds, sharp, beatHz * Seconds * 0.05)

        val inTune = turnsAfterFiveSeconds(target, target)
        assertTrue("drifted $inTune of a stripe", abs(inTune) < 0.1)
    }

    /** Runs a steady tone through the tracker the way the capture loop does, frame by frame. */
    private fun turnsAfterFiveSeconds(toneHz: Double, targetHz: Double): Double {
        val signal = FloatArray(SampleRate * Seconds + FrameSize) { index ->
            (0.5 * sin(2.0 * PI * toneHz * index / SampleRate)).toFloat()
        }
        val tracker = StrobeTracker()
        var start = 0
        while (start + FrameSize <= signal.size) {
            tracker.update(signal.copyOfRange(start, start + FrameSize), targetHz, 1, SampleRate, Hop)
            start += Hop
        }
        return tracker.turns
    }

    private companion object {
        const val SampleRate = 48_000
        const val FrameSize = 4_096
        const val Hop = 2_048
        const val Seconds = 5
    }
}
