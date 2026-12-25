package com.sysadmindoc.guitartuner.ui

import androidx.compose.ui.test.junit4.createComposeRule
import com.sysadmindoc.guitartuner.audio.TunerSessionState
import com.sysadmindoc.guitartuner.tuning.TuningMeasurement
import com.sysadmindoc.guitartuner.tuning.TuningMode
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
class HarmonicHintTest {

    @get:Rule(order = 0)
    val hostActivity = RegisterHostActivityRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    @Test
    fun aLowStringWithSoundButNoReadingGetsTheHarmonicHintAfterFiveSeconds() {
        // Guided mode on low E: sound is there, but nothing settles into a reading.
        val state = TunerSessionState(
            isListening = true,
            measurement = TuningMeasurement.noStringDetected(frequencyHz = 97.0, confidence = 0.4),
        )
        compose.setContent { TestTunerScreen(state = state, tuningMode = TuningMode.Guided) }

        compose.mainClock.advanceTimeBy(2_000)
        assertFalse(compose.visibleTexts().contains(Hint))

        compose.mainClock.advanceTimeBy(4_000)
        assertTrue(compose.visibleTexts().contains(Hint))
    }

    private companion object {
        const val Hint = "Try the harmonic at the 12th fret"
    }
}
