package com.sysadmindoc.guitartuner.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import com.sysadmindoc.guitartuner.tuning.GuitarTunings
import com.sysadmindoc.guitartuner.tuning.TuningDirection
import com.sysadmindoc.guitartuner.tuning.TuningMeasurement
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h740dp-xhdpi")
class AutoTickTest {

    @get:Rule(order = 0)
    val hostActivity = RegisterHostActivityRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    @Test
    fun aStringThatHeldInTuneKeepsItsTickUntilListeningStops() {
        val strings = GuitarTunings.standard.strings
        val lowE = strings.first { it.stringNumber == 6 }
        val a = strings.first { it.stringNumber == 5 }
        var state by mutableStateOf(
            listeningState().copy(
                measurement = TuningMeasurement.detected(lowE, 82.43, 0.4, 0.95, TuningDirection.InTune),
            ),
        )
        compose.setContent { TestTunerScreen(state = state) }
        compose.mainClock.advanceTimeBy(1_000)

        // The next string sounds flat. Low E keeps its tick.
        state = state.copy(
            measurement = TuningMeasurement.detected(a, 108.0, -30.0, 0.9, TuningDirection.TuneUp),
        )
        compose.waitForIdle()
        compose.onNodeWithContentDescription("string 6, Low E, E2, in tune").assertExists()

        state = state.copy(isListening = false)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("string 6, Low E, E2, in tune").assertDoesNotExist()
        compose.onNodeWithContentDescription("string 6, Low E, E2").assertExists()
    }
}
