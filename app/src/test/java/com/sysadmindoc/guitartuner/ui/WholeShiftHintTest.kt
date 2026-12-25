package com.sysadmindoc.guitartuner.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import com.sysadmindoc.guitartuner.tuning.GuitarTunings
import com.sysadmindoc.guitartuner.tuning.TuningDirection
import com.sysadmindoc.guitartuner.tuning.TuningMeasurement
import kotlin.math.pow
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h740dp-xhdpi")
class WholeShiftHintTest {

    @get:Rule(order = 0)
    val hostActivity = RegisterHostActivityRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    @Test
    fun threeStringsAHalfStepFlatSayTheWholeGuitarIsLow() {
        val strings = GuitarTunings.standard.strings
        fun flat(stringNumber: Int): TuningMeasurement {
            val string = strings.first { it.stringNumber == stringNumber }
            return TuningMeasurement.detected(
                target = string,
                frequencyHz = string.frequencyHz * 2.0.pow(-100.0 / 1200.0),
                cents = -100.0,
                confidence = 0.9,
                direction = TuningDirection.TuneUp,
            )
        }
        var state by mutableStateOf(listeningState().copy(measurement = flat(6)))
        compose.setContent { TestTunerScreen(state = state) }

        state = state.copy(measurement = flat(5))
        compose.waitForIdle()
        assertFalse(compose.visibleTexts().contains(Hint))

        state = state.copy(measurement = flat(4))
        compose.waitForIdle()
        assertTrue(compose.visibleTexts().contains(Hint))
    }

    private companion object {
        const val Hint = "The whole guitar is 1 semitone low"
    }
}
