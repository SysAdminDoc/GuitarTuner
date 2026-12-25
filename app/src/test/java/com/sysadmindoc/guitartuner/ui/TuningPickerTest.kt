package com.sysadmindoc.guitartuner.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import com.sysadmindoc.guitartuner.tuning.GuitarTunings
import com.sysadmindoc.guitartuner.tuning.StandardGuitarTuning
import com.sysadmindoc.guitartuner.tuning.TuningDefinition
import com.sysadmindoc.guitartuner.tuning.TuningDirection
import com.sysadmindoc.guitartuner.tuning.TuningMeasurement
import com.sysadmindoc.guitartuner.ui.theme.GuitarTunerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h740dp-xhdpi")
class TuningPickerTest {

    @get:Rule(order = 0)
    val hostActivity = RegisterHostActivityRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    @Test
    fun presetsAreListedUnderTheirInstrument() {
        val mine = TuningDefinition(
            id = "mine",
            name = "Mine",
            strings = StandardGuitarTuning.strings,
            isBuiltIn = false,
        )
        compose.setContent {
            GuitarTunerTheme {
                Column {
                    TuningChoiceGrid(
                        tunings = GuitarTunings.builtIns + mine,
                        activeTuning = GuitarTunings.standard,
                        onTuningSelected = {},
                    )
                }
            }
        }

        val texts = compose.visibleTexts()
        val headings = listOf("Guitar", "Bass", "Ukulele", "Your tunings")

        assertEquals(headings, texts.filter { it in headings })
        assertEquals(
            listOf("Bass standard", "5-string bass", "Drop D bass"),
            texts.subList(texts.indexOf("Bass") + 1, texts.indexOf("Ukulele")),
        )
        assertEquals(
            listOf("Ukulele standard", "Baritone ukulele"),
            texts.subList(texts.indexOf("Ukulele") + 1, texts.indexOf("Your tunings")),
        )
    }

    @Test
    @Config(qualifiers = "de-w360dp-h740dp-xhdpi")
    fun aGermanPhoneShowsGermanPresetAndStringNames() {
        compose.setContent {
            GuitarTunerTheme {
                Column {
                    TuningChoiceGrid(
                        tunings = GuitarTunings.builtIns,
                        activeTuning = GuitarTunings.standard,
                        onTuningSelected = {},
                    )
                }
            }
        }

        val texts = compose.visibleTexts()
        val german = listOf("Halbton tiefer", "Offenes G", "Bass Standard", "Bariton-Ukulele", "Drop D")
        assertTrue(texts.toString(), texts.containsAll(german))
        assertFalse(texts.toString(), "Half-step down" in texts)

        val resources = RuntimeEnvironment.getApplication().resources
        val lowE = GuitarTunings.standard.strings.first()
        val spoken = tuningMeterAccessibility(
            TuningMeasurement.detected(
                target = lowE,
                frequencyHz = lowE.frequencyHz,
                cents = 0.0,
                confidence = 0.9,
                direction = TuningDirection.InTune,
            ),
            getString = { res, args -> resources.getString(res, *args) },
        )
        assertTrue(spoken.stateDescription, spoken.stateDescription.contains("Tiefes E"))
    }
}
