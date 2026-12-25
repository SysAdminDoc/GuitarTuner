package com.sysadmindoc.guitartuner.ui

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.sysadmindoc.guitartuner.settings.NoteNaming
import com.sysadmindoc.guitartuner.settings.StoredTunerPreferences
import com.sysadmindoc.guitartuner.tuning.TuningMode
import com.sysadmindoc.guitartuner.ui.theme.GuitarTunerTheme
import org.junit.Assert.assertEquals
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
class NoteNamingScreenTest {

    @get:Rule(order = 0)
    val hostActivity = RegisterHostActivityRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    @Test
    fun solfegeNamesEveryNoteOnThePhoneLayout() {
        compose.setContent {
            TestTunerScreen(
                tuningMode = TuningMode.Guided,
                preferences = StoredTunerPreferences(noteNaming = NoteNaming.Solfege),
            )
        }

        val texts = compose.visibleTexts()
        val standardPitches = Regex("""\b(E2|A2|D3|G3|B3|E4)\b""")

        assertTrue("Expected the low E string as Mi2 in $texts", texts.any { "Mi2" in it })
        assertEquals(emptyList<String>(), texts.filter { standardPitches.containsMatchIn(it) })
    }

    @Test
    fun fullscreenShowsTheSolfegeName() {
        compose.setContent {
            GuitarTunerTheme {
                FullscreenTunerView(
                    state = listeningState(),
                    noteNaming = NoteNaming.Solfege,
                    onExit = {},
                )
            }
        }

        compose.onNodeWithText("Mi2").assertExists()
    }
}
