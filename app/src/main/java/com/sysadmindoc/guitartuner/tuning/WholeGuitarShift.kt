package com.sysadmindoc.guitartuner.tuning

import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Spots a guitar that's shifted as a whole, the way a guitar tuned a fourth low reads as six
 * wrong strings: three different strings in a row each reading the same whole number of
 * semitones off their own targets.
 */
class WholeGuitarShiftTracker {
    private val recent = ArrayDeque<Pair<Int, Int>>()

    /**
     * Takes one reading of [stringNumber], [centsFromTarget] off its target. Returns the shared
     * shift in semitones (negative is low) once three strings agree, otherwise null.
     */
    fun offer(stringNumber: Int, centsFromTarget: Double): Int? {
        val semitones = (centsFromTarget / CentsPerSemitone).roundToInt()
        // Between whole semitones the string is just out of tune, so it neither counts nor clears.
        if (abs(centsFromTarget - semitones * CentsPerSemitone) > WholeSemitoneToleranceCents) return shift()
        if (semitones == 0) {
            recent.clear()
            return null
        }
        if (recent.lastOrNull()?.first == stringNumber) recent.removeLast()
        recent.addLast(stringNumber to semitones)
        while (recent.size > StringsToAgree) recent.removeFirst()
        return shift()
    }

    fun reset() {
        recent.clear()
    }

    private fun shift(): Int? {
        if (recent.size < StringsToAgree) return null
        val first = recent.first().second
        val sameShift = recent.all { it.second == first }
        val differentStrings = recent.map { it.first }.distinct().size == StringsToAgree
        return if (sameShift && differentStrings) first else null
    }

    private companion object {
        const val CentsPerSemitone = 100.0
        const val WholeSemitoneToleranceCents = 20.0
        const val StringsToAgree = 3
    }
}
