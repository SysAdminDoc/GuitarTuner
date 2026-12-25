package com.sysadmindoc.guitartuner.ui

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import com.sysadmindoc.guitartuner.settings.NoteNaming
import com.sysadmindoc.guitartuner.ui.theme.GuitarTunerTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LargeTextLayoutTest {

    @get:Rule(order = 0)
    val hostActivity = RegisterHostActivityRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = "w360dp-h740dp-xhdpi")
    fun nothingOnTheTunerIsClippedAtTwiceTheFontSize() {
        RuntimeEnvironment.setFontScale(2.0f)
        compose.setContent { TestTunerScreen(state = listeningState()) }

        assertEquals(emptyList<String>(), compose.clippedTexts())
    }

    @Test
    @Config(qualifiers = "w360dp-h640dp-xhdpi")
    fun fullscreenFitsASmallPhoneAtTwiceTheFontSize() {
        RuntimeEnvironment.setFontScale(2.0f)
        compose.setContent { FullscreenUnderTest() }

        assertEquals(emptyList<String>(), compose.clippedTexts())
    }

    @Test
    @Config(qualifiers = "w840dp-h1200dp-mdpi")
    fun fullscreenFitsATablet() {
        compose.setContent { FullscreenUnderTest() }

        assertEquals(emptyList<String>(), compose.clippedTexts())
    }

    @androidx.compose.runtime.Composable
    private fun FullscreenUnderTest() {
        GuitarTunerTheme {
            FullscreenTunerView(state = listeningState(), noteNaming = NoteNaming.Scientific, onExit = {})
        }
    }

    /**
     * Every piece of text that ran out of lines. Wrapping text only loses words that way.
     * hasVisualOverflow isn't used: Robolectric's text measurement flags wrap-content text as
     * a fraction of a pixel too wide even when nothing is cut.
     */
    private fun ComposeContentTestRule.clippedTexts(): List<String> =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
            .fetchSemanticsNodes()
            .mapNotNull { node ->
                val layouts = mutableListOf<TextLayoutResult>()
                node.config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
                layouts.firstOrNull()?.takeIf { it.didOverflowHeight }?.layoutInput?.text?.text
            }
}
