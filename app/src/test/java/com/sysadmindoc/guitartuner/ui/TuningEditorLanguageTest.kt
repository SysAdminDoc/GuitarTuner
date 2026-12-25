package com.sysadmindoc.guitartuner.ui

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.sysadmindoc.guitartuner.tuning.GuitarTunings
import com.sysadmindoc.guitartuner.tuning.TuningDefinition
import com.sysadmindoc.guitartuner.ui.theme.GuitarTunerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "de-w360dp-h740dp-xhdpi")
class TuningEditorLanguageTest {

    @get:Rule(order = 0)
    val hostActivity = RegisterHostActivityRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    @Test
    fun anInvalidTuningGetsAGermanMessage() {
        compose.setContent {
            GuitarTunerTheme {
                TuningEditorScreen(existingTuning = null, onSave = {}, onDelete = null, onBack = {})
            }
        }

        compose.onNodeWithText("Stimmung speichern").performScrollTo().performClick()

        // Once under the ID field, once above Save where the field may be scrolled out of sight.
        compose.onAllNodesWithText("Die ID braucht mindestens 2 Zeichen.").assertCountEquals(2)
    }

    @Test
    fun aFrequencyTypedWithACommaSaves() {
        var saved: TuningDefinition? = null
        val mine = GuitarTunings.standard.copy(id = "my_tuning", name = "Meine", isBuiltIn = false)
        compose.setContent {
            GuitarTunerTheme {
                TuningEditorScreen(existingTuning = mine, onSave = { saved = it }, onDelete = null, onBack = {})
            }
        }

        compose.onNodeWithText("82.41").performScrollTo().performTextReplacement("82,41")
        compose.onNodeWithText("Stimmung speichern").performScrollTo().performClick()

        val lowE = saved?.strings?.first { it.stringNumber == 6 }
        assertEquals(82.41, lowE?.frequencyHz ?: 0.0, 0.0001)
    }

    @Test
    fun aBadFrequencyNamesTheCardItIsOn() {
        val mine = GuitarTunings.standard.copy(id = "my_tuning", name = "Meine", isBuiltIn = false)
        compose.setContent {
            GuitarTunerTheme {
                TuningEditorScreen(existingTuning = mine, onSave = {}, onDelete = null, onBack = {})
            }
        }

        // The low E sits on the card labeled "Saite 6", so the message has to say string 6.
        compose.onNodeWithText("82.41").performScrollTo().performTextReplacement("5")
        compose.onNodeWithText("Stimmung speichern").performScrollTo().performClick()

        // On the card and again above Save.
        compose.onAllNodesWithText("Saite 6: Name, Tonhöhe und Frequenz prüfen (20 bis 1.400 Hz).").assertCountEquals(2)
    }
}
