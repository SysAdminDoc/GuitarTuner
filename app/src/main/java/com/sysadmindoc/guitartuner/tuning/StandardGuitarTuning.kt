package com.sysadmindoc.guitartuner.tuning

import kotlin.math.pow

object StandardGuitarTuning {
    val strings: List<GuitarString> = listOf(
        GuitarString(stringNumber = 6, name = "Low E", scientificPitch = "E2", frequencyHz = 82.41, register = StringRegister.Low),
        GuitarString(stringNumber = 5, name = "A", scientificPitch = "A2", frequencyHz = 110.00),
        GuitarString(stringNumber = 4, name = "D", scientificPitch = "D3", frequencyHz = 146.83),
        GuitarString(stringNumber = 3, name = "G", scientificPitch = "G3", frequencyHz = 196.00),
        GuitarString(stringNumber = 2, name = "B", scientificPitch = "B3", frequencyHz = 246.94),
        GuitarString(stringNumber = 1, name = "High E", scientificPitch = "E4", frequencyHz = 329.63, register = StringRegister.High),
    )
}

data class TuningDefinition(
    val id: String,
    val name: String,
    val strings: List<GuitarString>,
    val isBuiltIn: Boolean,
    val minFrequencyHz: Double = 70.0,
    val maxFrequencyHz: Double = 450.0,
    val instrument: Instrument = Instrument.Guitar,
)

/** What a built-in tuning is for. The picker groups presets by it. */
enum class Instrument { Guitar, Bass, Ukulele }

object GuitarTunings {
    const val StandardId = "standard"
    const val HalfStepDownId = "half_step_down"
    const val DropDId = "drop_d"
    const val OpenGId = "open_g"
    const val DadgadId = "dadgad"
    const val BassStandardId = "bass_standard"
    const val UkuleleStandardId = "ukulele_standard"
    private const val ReferenceA4Hz = 440.0

    // A string can read 300 cents flat before the meter gives up, and the too-tight warning
    // runs to 450 cents sharp. Both margins sit a little past those limits.
    private val FlatMarginRatio = 2.0.pow(-400.0 / 1200.0)
    private val SharpMarginRatio = 2.0.pow(500.0 / 1200.0)

    val standard: TuningDefinition = TuningDefinition(
        id = StandardId,
        name = "Standard",
        strings = StandardGuitarTuning.strings,
        isBuiltIn = true,
    )

    val halfStepDown: TuningDefinition = TuningDefinition(
        id = HalfStepDownId,
        name = "Half-step down",
        strings = listOf(
            GuitarString(
                stringNumber = 6, name = "Low Eb", scientificPitch = "Eb2", frequencyHz = 77.78,
                register = StringRegister.Low,
            ),
            GuitarString(stringNumber = 5, name = "Ab", scientificPitch = "Ab2", frequencyHz = 103.83),
            GuitarString(stringNumber = 4, name = "Db", scientificPitch = "Db3", frequencyHz = 138.59),
            GuitarString(stringNumber = 3, name = "Gb", scientificPitch = "Gb3", frequencyHz = 185.00),
            GuitarString(stringNumber = 2, name = "Bb", scientificPitch = "Bb3", frequencyHz = 233.08),
            GuitarString(
                stringNumber = 1, name = "High Eb", scientificPitch = "Eb4", frequencyHz = 311.13,
                register = StringRegister.High,
            ),
        ),
        isBuiltIn = true,
    )

    val dropD: TuningDefinition = TuningDefinition(
        id = DropDId,
        name = "Drop D",
        strings = listOf(
            GuitarString(stringNumber = 6, name = "D", scientificPitch = "D2", frequencyHz = 73.42),
            GuitarString(stringNumber = 5, name = "A", scientificPitch = "A2", frequencyHz = 110.00),
            GuitarString(stringNumber = 4, name = "D", scientificPitch = "D3", frequencyHz = 146.83),
            GuitarString(stringNumber = 3, name = "G", scientificPitch = "G3", frequencyHz = 196.00),
            GuitarString(stringNumber = 2, name = "B", scientificPitch = "B3", frequencyHz = 246.94),
            GuitarString(stringNumber = 1, name = "High E", scientificPitch = "E4", frequencyHz = 329.63, register = StringRegister.High),
        ),
        isBuiltIn = true,
    )

    val openG: TuningDefinition = TuningDefinition(
        id = OpenGId,
        name = "Open G",
        strings = listOf(
            GuitarString(stringNumber = 6, name = "D", scientificPitch = "D2", frequencyHz = 73.42),
            GuitarString(stringNumber = 5, name = "G", scientificPitch = "G2", frequencyHz = 98.00),
            GuitarString(stringNumber = 4, name = "D", scientificPitch = "D3", frequencyHz = 146.83),
            GuitarString(stringNumber = 3, name = "G", scientificPitch = "G3", frequencyHz = 196.00),
            GuitarString(stringNumber = 2, name = "B", scientificPitch = "B3", frequencyHz = 246.94),
            GuitarString(stringNumber = 1, name = "D", scientificPitch = "D4", frequencyHz = 293.66),
        ),
        isBuiltIn = true,
    )

    val dadgad: TuningDefinition = TuningDefinition(
        id = DadgadId,
        name = "DADGAD",
        strings = listOf(
            GuitarString(stringNumber = 6, name = "D", scientificPitch = "D2", frequencyHz = 73.42),
            GuitarString(stringNumber = 5, name = "A", scientificPitch = "A2", frequencyHz = 110.00),
            GuitarString(stringNumber = 4, name = "D", scientificPitch = "D3", frequencyHz = 146.83),
            GuitarString(stringNumber = 3, name = "G", scientificPitch = "G3", frequencyHz = 196.00),
            GuitarString(stringNumber = 2, name = "A", scientificPitch = "A3", frequencyHz = 220.00),
            GuitarString(stringNumber = 1, name = "D", scientificPitch = "D4", frequencyHz = 293.66),
        ),
        isBuiltIn = true,
    )

    val bassStandard: TuningDefinition = TuningDefinition(
        id = BassStandardId,
        name = "Bass standard",
        strings = listOf(
            GuitarString(stringNumber = 4, name = "E", scientificPitch = "E1", frequencyHz = 41.20),
            GuitarString(stringNumber = 3, name = "A", scientificPitch = "A1", frequencyHz = 55.00),
            GuitarString(stringNumber = 2, name = "D", scientificPitch = "D2", frequencyHz = 73.42),
            GuitarString(stringNumber = 1, name = "G", scientificPitch = "G2", frequencyHz = 98.00),
        ),
        isBuiltIn = true,
        minFrequencyHz = 35.0,
        maxFrequencyHz = 200.0,
        instrument = Instrument.Bass,
    )

    val ukuleleStandard: TuningDefinition = TuningDefinition(
        id = UkuleleStandardId,
        name = "Ukulele standard",
        strings = listOf(
            GuitarString(stringNumber = 4, name = "G", scientificPitch = "G4", frequencyHz = 392.00),
            GuitarString(stringNumber = 3, name = "C", scientificPitch = "C4", frequencyHz = 261.63),
            GuitarString(stringNumber = 2, name = "E", scientificPitch = "E4", frequencyHz = 329.63),
            GuitarString(stringNumber = 1, name = "A", scientificPitch = "A4", frequencyHz = 440.00),
        ),
        isBuiltIn = true,
        minFrequencyHz = 200.0,
        maxFrequencyHz = 520.0,
        instrument = Instrument.Ukulele,
    )

    // The presets below carry a "preset_" id. Custom tunings pick their own ids, and a plain
    // id like "open_d" could already belong to one a user saved before these existed.
    val fullStepDown: TuningDefinition = preset(
        "preset_full_step_down", "Full step down", Instrument.Guitar,
        "D2" to 73.42, "G2" to 98.00, "C3" to 130.81, "F3" to 174.61, "A3" to 220.00, "D4" to 293.66,
    )

    val dropC: TuningDefinition = preset(
        "preset_drop_c", "Drop C", Instrument.Guitar,
        "C2" to 65.41, "G2" to 98.00, "C3" to 130.81, "F3" to 174.61, "A3" to 220.00, "D4" to 293.66,
    )

    val doubleDropD: TuningDefinition = preset(
        "preset_double_drop_d", "Double drop D", Instrument.Guitar,
        "D2" to 73.42, "A2" to 110.00, "D3" to 146.83, "G3" to 196.00, "B3" to 246.94, "D4" to 293.66,
    )

    val openD: TuningDefinition = preset(
        "preset_open_d", "Open D", Instrument.Guitar,
        "D2" to 73.42, "A2" to 110.00, "D3" to 146.83, "F#3" to 185.00, "A3" to 220.00, "D4" to 293.66,
    )

    val openE: TuningDefinition = preset(
        "preset_open_e", "Open E", Instrument.Guitar,
        "E2" to 82.41, "B2" to 123.47, "E3" to 164.81, "G#3" to 207.65, "B3" to 246.94, "E4" to 329.63,
    )

    val openA: TuningDefinition = preset(
        "preset_open_a", "Open A", Instrument.Guitar,
        "E2" to 82.41, "A2" to 110.00, "E3" to 164.81, "A3" to 220.00, "C#4" to 277.18, "E4" to 329.63,
    )

    val sevenStringStandard: TuningDefinition = preset(
        "preset_seven_string", "7-string standard", Instrument.Guitar,
        "B1" to 61.74, "E2" to 82.41, "A2" to 110.00, "D3" to 146.83, "G3" to 196.00, "B3" to 246.94,
        "E4" to 329.63,
    )

    val bassFiveString: TuningDefinition = preset(
        "preset_bass_five_string", "5-string bass", Instrument.Bass,
        "B0" to 30.87, "E1" to 41.20, "A1" to 55.00, "D2" to 73.42, "G2" to 98.00,
    )

    val bassDropD: TuningDefinition = preset(
        "preset_bass_drop_d", "Drop D bass", Instrument.Bass,
        "D1" to 36.71, "A1" to 55.00, "D2" to 73.42, "G2" to 98.00,
    )

    /**
     * Six courses of two. Strings are numbered 12 to 1 in the order Guided mode walks them,
     * low course first and the fundamental before its octave string.
     */
    val twelveStringStandard: TuningDefinition = TuningDefinition(
        id = "preset_twelve_string",
        name = "12-string standard",
        strings = listOf(
            GuitarString(12, "Low E", "E2", 82.41, register = StringRegister.Low),
            GuitarString(11, "Octave E", "E3", 164.81, register = StringRegister.Octave),
            GuitarString(10, "A", "A2", 110.00),
            GuitarString(9, "Octave A", "A3", 220.00, register = StringRegister.Octave),
            GuitarString(8, "D", "D3", 146.83),
            GuitarString(7, "Octave D", "D4", 293.66, register = StringRegister.Octave),
            GuitarString(6, "G", "G3", 196.00),
            GuitarString(5, "Octave G", "G4", 392.00, register = StringRegister.Octave),
            GuitarString(4, "B", "B3", 246.94),
            GuitarString(3, "B", "B3", 246.94),
            GuitarString(2, "High E", "E4", 329.63, register = StringRegister.High),
            GuitarString(1, "High E", "E4", 329.63, register = StringRegister.High),
        ),
        isBuiltIn = true,
    )

    val ukuleleBaritone: TuningDefinition = preset(
        "preset_ukulele_baritone", "Baritone ukulele", Instrument.Ukulele,
        "D3" to 146.83, "G3" to 196.00, "B3" to 246.94, "E4" to 329.63,
    )

    val builtIns: List<TuningDefinition> = listOf(
        standard,
        halfStepDown,
        fullStepDown,
        dropD,
        dropC,
        doubleDropD,
        openG,
        openD,
        openE,
        openA,
        dadgad,
        sevenStringStandard,
        twelveStringStandard,
        bassStandard,
        bassFiveString,
        bassDropD,
        ukuleleStandard,
        ukuleleBaritone,
    )

    /**
     * A built-in tuning from its notes, lowest string first. Strings are numbered the usual
     * way, with 1 as the highest, and each one is named after its note.
     */
    private fun preset(
        id: String,
        name: String,
        instrument: Instrument,
        vararg notes: Pair<String, Double>,
    ): TuningDefinition = TuningDefinition(
        id = id,
        name = name,
        strings = notes.mapIndexed { index, (pitch, frequencyHz) ->
            GuitarString(
                stringNumber = notes.size - index,
                name = pitch.dropLastWhile { it.isDigit() },
                scientificPitch = pitch,
                frequencyHz = frequencyHz,
            )
        },
        isBuiltIn = true,
        // The bass range matches Bass standard. The catalog widens it where a string needs more.
        minFrequencyHz = if (instrument == Instrument.Bass) 35.0 else 70.0,
        maxFrequencyHz = if (instrument == Instrument.Bass) 200.0 else 450.0,
        instrument = instrument,
    )

    fun catalog(
        customTunings: List<TuningDefinition>,
        a4Hz: Double = ReferenceA4Hz,
        capoFret: Int = 0,
    ): TuningCatalog =
        TuningCatalog(
            (builtIns + customTunings.filterNot { custom ->
                builtIns.any { builtIn -> builtIn.id == custom.id }
            }).map { tuning ->
                tuning.withA4Calibration(a4Hz).withCapo(capoFret).withRangeCoveringStrings()
            },
        )

    /**
     * The capo, the A4 setting and custom tunings all move the strings, so the detector's
     * search range has to move with them. It only ever gets wider than the tuning's own range.
     */
    private fun TuningDefinition.withRangeCoveringStrings(): TuningDefinition {
        if (strings.isEmpty()) return this
        val floor = strings.minOf { it.frequencyHz } * FlatMarginRatio
        val ceiling = strings.maxOf { it.frequencyHz } * SharpMarginRatio
        if (floor >= minFrequencyHz && ceiling <= maxFrequencyHz) return this
        return copy(
            minFrequencyHz = minOf(minFrequencyHz, floor),
            maxFrequencyHz = maxOf(maxFrequencyHz, ceiling),
        )
    }

    private fun TuningDefinition.withCapo(fret: Int): TuningDefinition {
        if (fret <= 0) return this
        val ratio = 2.0.pow(fret / 12.0)
        return copy(
            strings = strings.map { string ->
                string.copy(frequencyHz = string.frequencyHz * ratio)
            },
        )
    }

    private fun TuningDefinition.withA4Calibration(a4Hz: Double): TuningDefinition {
        val ratio = a4Hz / ReferenceA4Hz
        if (ratio == 1.0) return this
        return copy(
            strings = strings.map { string ->
                string.copy(frequencyHz = string.frequencyHz * ratio)
            },
        )
    }
}

data class TuningCatalog(
    val tunings: List<TuningDefinition>,
) {
    fun find(id: String): TuningDefinition =
        tunings.firstOrNull { it.id == id } ?: GuitarTunings.standard
}
