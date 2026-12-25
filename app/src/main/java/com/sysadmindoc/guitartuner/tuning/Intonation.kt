package com.sysadmindoc.guitartuner.tuning

import kotlin.math.abs
import kotlin.math.log2

/** Which way the saddle has to go so the fretted 12th matches the 12th-fret harmonic. */
enum class SaddleMove { None, TowardNeck, AwayFromNeck }

data class IntonationReading(
    /** Fretted 12th minus the harmonic. Positive means the fretted note is sharp. */
    val cents: Double,
    val move: SaddleMove,
)

object Intonation {
    /** Closer than this and the string doesn't need a saddle change. */
    const val ToleranceCents = 2.0

    /**
     * A fretted 12th that's sharp of the harmonic means the string is too short, so the saddle
     * moves away from the neck. Flat means it moves toward the neck.
     */
    fun compare(harmonicHz: Double, frettedHz: Double): IntonationReading {
        val cents = 1200.0 * log2(frettedHz / harmonicHz)
        val move = when {
            abs(cents) <= ToleranceCents -> SaddleMove.None
            cents > 0.0 -> SaddleMove.AwayFromNeck
            else -> SaddleMove.TowardNeck
        }
        return IntonationReading(cents, move)
    }

    /** The middle of a burst of readings, so one stray frame can't move the result. */
    fun median(frequencies: List<Double>): Double? {
        if (frequencies.isEmpty()) return null
        val sorted = frequencies.sorted()
        val middle = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[middle] else (sorted[middle - 1] + sorted[middle]) / 2.0
    }
}
