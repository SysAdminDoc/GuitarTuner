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

        /**
         * Phase of the tone at the middle of the frame.
         *
         * The Hann window keeps a loud overtone from leaking into the fundamental's phase,
         * which a low string's second harmonic otherwise does. Measuring at the middle of
         * the frame makes the result independent of small changes in the coarse pitch
         * between one frame and the next.
         */
        fun centerPhase(samples: FloatArray, frequencyHz: Double, sampleRate: Int): Double {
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

        fun wrapToPi(angle: Double): Double {
            var a = angle
            while (a > PI) a -= 2.0 * PI
            while (a < -PI) a += 2.0 * PI
            return a
        }
    }
}
