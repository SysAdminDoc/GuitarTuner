package com.sysadmindoc.guitartuner.tuning

import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class GuitarTuningsTest {
    @Test
    fun catalogContainsBuiltInTuningsAndCustomTunings() {
        val custom = TuningDefinition(
            id = "custom",
            name = "Custom",
            strings = StandardGuitarTuning.strings,
            isBuiltIn = false,
        )
        val ids = GuitarTunings.catalog(listOf(custom)).tunings.map { it.id }

        assertEquals(
            listOf(
                GuitarTunings.StandardId,
                GuitarTunings.HalfStepDownId,
                "preset_full_step_down",
                GuitarTunings.DropDId,
                "preset_drop_c",
                "preset_double_drop_d",
                GuitarTunings.OpenGId,
                "preset_open_d",
                "preset_open_e",
                "preset_open_a",
                GuitarTunings.DadgadId,
                "preset_seven_string",
                "preset_twelve_string",
                GuitarTunings.BassStandardId,
                "preset_bass_five_string",
                "preset_bass_drop_d",
                GuitarTunings.UkuleleStandardId,
                "preset_ukulele_baritone",
                "custom",
            ),
            ids,
        )
    }

    @Test
    fun builtInTuningsUseExpectedOpenStringTargets() {
        assertEquals(77.78, GuitarTunings.halfStepDown.string(6).frequencyHz, 0.001)
        assertEquals("Eb2", GuitarTunings.halfStepDown.string(6).scientificPitch)
        assertEquals(73.42, GuitarTunings.dropD.string(6).frequencyHz, 0.001)
        assertEquals(98.00, GuitarTunings.openG.string(5).frequencyHz, 0.001)
        assertEquals(220.00, GuitarTunings.dadgad.string(2).frequencyHz, 0.001)
    }

    @Test
    fun catalogScalesBuiltInFrequenciesWithA4Calibration() {
        val standard = GuitarTunings.catalog(emptyList(), a4Hz = 442.0).find(GuitarTunings.StandardId)
        val lowE = standard.strings.first { it.scientificPitch == "E2" }

        assertEquals(82.41 * 442.0 / 440.0, lowE.frequencyHz, 0.0001)
    }

    @Test
    fun catalogScalesCustomFrequenciesWithA4Calibration() {
        val custom = TuningDefinition(
            id = "custom",
            name = "Custom",
            strings = listOf(
                GuitarString(stringNumber = 6, name = "D", scientificPitch = "D2", frequencyHz = 73.42),
            ),
            isBuiltIn = false,
        )

        val calibrated = GuitarTunings.catalog(listOf(custom), a4Hz = 438.0).find("custom")

        assertEquals(73.42 * 438.0 / 440.0, calibrated.strings.first().frequencyHz, 0.0001)
    }

    @Test
    fun everyBuiltInStringSitsOnTheNoteItIsNamedAfter() {
        val semitonesAboveC = mapOf("C" to 0, "D" to 2, "E" to 4, "F" to 5, "G" to 7, "A" to 9, "B" to 11)
        for (tuning in GuitarTunings.builtIns) {
            for (string in tuning.strings) {
                val pitch = string.scientificPitch
                val octave = pitch.takeLastWhile { it.isDigit() }.toInt()
                val accidental = when (pitch.drop(1).dropLastWhile { it.isDigit() }) {
                    "#" -> 1
                    "b" -> -1
                    else -> 0
                }
                val midiNote = 12 * (octave + 1) + semitonesAboveC.getValue(pitch.take(1)) + accidental
                val expectedHz = 440.0 * 2.0.pow((midiNote - 69) / 12.0)

                assertEquals("${tuning.id} $pitch", expectedHz, string.frequencyHz, 0.05)
            }
        }
    }

    @Test
    fun detectionRangeCoversEveryStringAtAnyCapoAndCalibration() {
        val threeSemitones = 2.0.pow(300.0 / 1200.0)
        for (capo in 0..12) {
            for (a4 in listOf(400.0, 415.0, 432.0, 440.0, 466.0, 480.0)) {
                for (tuning in GuitarTunings.catalog(emptyList(), a4Hz = a4, capoFret = capo).tunings) {
                    for (string in tuning.strings) {
                        val where = "${tuning.id} capo $capo A4 $a4 string ${string.stringNumber}"
                        assertTrue(
                            "$where: floor ${tuning.minFrequencyHz} for ${string.frequencyHz}",
                            tuning.minFrequencyHz <= string.frequencyHz / threeSemitones,
                        )
                        assertTrue(
                            "$where: ceiling ${tuning.maxFrequencyHz} for ${string.frequencyHz}",
                            tuning.maxFrequencyHz >= string.frequencyHz * threeSemitones,
                        )
                    }
                }
            }
        }
    }

    @Test
    fun customTuningWithALowStringGetsAFloorBelowIt() {
        val custom = TuningDefinition(
            id = "custom",
            name = "Custom",
            strings = listOf(
                GuitarString(stringNumber = 7, name = "B", scientificPitch = "B1", frequencyHz = 61.74),
            ) + StandardGuitarTuning.strings,
            isBuiltIn = false,
        )

        val inPlay = GuitarTunings.catalog(listOf(custom)).find("custom")

        assertTrue(
            "floor ${inPlay.minFrequencyHz}",
            inPlay.minFrequencyHz <= 61.74 / 2.0.pow(300.0 / 1200.0),
        )
    }

    private fun TuningDefinition.string(stringNumber: Int): GuitarString =
        strings.first { it.stringNumber == stringNumber }
}
