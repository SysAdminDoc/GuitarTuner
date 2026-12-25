package com.sysadmindoc.guitartuner.tuning

import kotlin.math.pow

data class GuitarString(
    val stringNumber: Int,
    val name: String,
    val scientificPitch: String,
    val frequencyHz: Double,
    /** Cents added to the nominal pitch, for players who sweeten a tuning. */
    val centsOffset: Double = 0.0,
    /** Set on built-in strings named "Low E" or "High E", so the name can be translated. */
    val register: StringRegister? = null,
) {
    init {
        require(frequencyHz.isFinite() && frequencyHz > 0.0) {
            "GuitarString frequency must be a positive finite value."
        }
        require(centsOffset.isFinite()) { "GuitarString offset must be finite." }
    }

    /** The pitch the meter calls in tune: the nominal frequency moved by the offset. */
    val targetFrequencyHz: Double
        get() = if (centsOffset == 0.0) frequencyHz else frequencyHz * 2.0.pow(centsOffset / 1200.0)

    val displayName: String = "$stringNumber - $scientificPitch"

    /** The note without its octave, like "E" or "Eb". */
    val noteLetter: String
        get() = scientificPitch.dropLastWhile { it.isDigit() }

    val solfegePitch: String
        get() {
            val octaveSuffix = scientificPitch.takeLastWhile { it.isDigit() }
            val notePart = scientificPitch.removeSuffix(octaveSuffix)
            val solfege = SolfegeMap[notePart] ?: notePart
            return "$solfege$octaveSuffix"
        }

    companion object {
        private val SolfegeMap = mapOf(
            "C" to "Do", "C#" to "Do#", "Cb" to "Dob",
            "D" to "Re", "D#" to "Re#", "Db" to "Reb",
            "E" to "Mi", "Eb" to "Mib",
            "F" to "Fa", "F#" to "Fa#",
            "G" to "Sol", "G#" to "Sol#", "Gb" to "Solb",
            "A" to "La", "A#" to "La#", "Ab" to "Lab",
            "B" to "Si", "Bb" to "Sib",
        )
    }
}

/**
 * Whether a built-in string is the low or the high one of two that share a note, or the
 * octave string of a 12-string course.
 */
enum class StringRegister { Low, High, Octave }
