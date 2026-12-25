package com.sysadmindoc.guitartuner.pitch

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

class PhaseRefiner {
    private var previousPhase: Double = 0.0
    private var hasPrevious: Boolean = false
    private var previousFrequency: Double = 0.0

    /**
     * Sharpens a coarse pitch from how far the tone's phase moved since the previous frame.
     * [hopSamples] is the distance between the starts of the two frames.
     */
    fun refine(
        samples: FloatArray,
        coarseFrequencyHz: Double,
        sampleRate: Int,
        hopSamples: Int = samples.size / 2,
    ): Double {
        val phase = centerPhase(samples, coarseFrequencyHz, sampleRate)

        if (!hasPrevious || abs(coarseFrequencyHz - previousFrequency) > FrequencyJumpThreshold) {
            previousPhase = phase
            previousFrequency = coarseFrequencyHz
            hasPrevious = true
            return coarseFrequencyHz
        }

        val expectedAdvance = 2.0 * PI * coarseFrequencyHz * hopSamples / sampleRate
        val rawAdvance = phase - previousPhase
        val deviation = wrapToPi(rawAdvance - expectedAdvance)
        val correction = deviation * sampleRate / (2.0 * PI * hopSamples)

        previousPhase = phase
        previousFrequency = coarseFrequencyHz

        val refined = coarseFrequencyHz + correction
        return if (refined > 0 && abs(correction) < MaxCorrectionHz) refined else coarseFrequencyHz
    }

    fun reset() {
        hasPrevious = false
        previousPhase = 0.0
        previousFrequency = 0.0
    }

    private companion object {
        const val FrequencyJumpThreshold = 10.0
        const val MaxCorrectionHz = 5.0
    }
}

/**
 * Turns a strobe by the signal's own phase. Each frame's phase is compared with a reference
 * oscillator running at the target pitch, so the stripes stand still when the string is on
 * the target and drift at the beat rate when it isn't. One stripe is one turn.
 */
class StrobeTracker {
    private var previousPhase = 0.0
    private var previousReferenceHz = 0.0
    private var previousHarmonic = 0
    private var hasPrevious = false

    /** How far the stripes have turned in all, in stripes. Sharp turns it forward. */
    var turns: Double = 0.0
        private set

    /**
     * Takes one analysis frame. [harmonic] says which overtone of [targetHz] carries the tone
     * (2 for a string read through its octave), and its drift is scaled back to the fundamental.
     */
    fun update(samples: FloatArray, targetHz: Double, harmonic: Int, sampleRate: Int, hopSamples: Int): Double {
        val referenceHz = targetHz * harmonic
        val phase = centerPhase(samples, referenceHz, sampleRate)
        if (!hasPrevious || referenceHz != previousReferenceHz || harmonic != previousHarmonic) {
            previousPhase = phase
            previousReferenceHz = referenceHz
            previousHarmonic = harmonic
            hasPrevious = true
            return turns
        }
        val referenceAdvance = 2.0 * PI * referenceHz * hopSamples / sampleRate
        val drift = wrapToPi(phase - previousPhase - referenceAdvance)
        turns += drift / (2.0 * PI * harmonic)
        previousPhase = phase
        return turns
    }

    /** Forgets the last frame, so the next one starts a new comparison. The stripes stay put. */
    fun restart() {
        hasPrevious = false
    }
}

/**
 * Phase of the tone at the middle of the frame.
 *
 * The Hann window keeps a loud overtone from leaking into the fundamental's phase, which a
 * low string's second harmonic otherwise does. Measuring at the middle of the frame makes the
 * result independent of small changes in the coarse pitch between one frame and the next.
 */
private fun centerPhase(samples: FloatArray, frequencyHz: Double, sampleRate: Int): Double {
    val omega = 2.0 * PI * frequencyHz / sampleRate
    val center = (samples.size - 1) / 2.0
    val windowStep = 2.0 * PI / (samples.size - 1)
    var real = 0.0
    var imag = 0.0
    for (i in samples.indices) {
        val weighted = samples[i] * (0.5 - 0.5 * cos(windowStep * i))
        val angle = omega * (i - center)
        real += weighted * cos(angle)
        imag -= weighted * sin(angle)
    }
    return atan2(imag, real)
}

private fun wrapToPi(angle: Double): Double {
    var a = angle
    while (a > PI) a -= 2.0 * PI
    while (a < -PI) a += 2.0 * PI
    return a
}
