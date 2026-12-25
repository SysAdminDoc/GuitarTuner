package com.sysadmindoc.guitartuner.ui

import android.content.Intent
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.sysadmindoc.guitartuner.ui.theme.GuitarTunerTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h740dp-xhdpi")
class AboutSectionTest {

    @get:Rule(order = 0)
    val hostActivity = RegisterHostActivityRule()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    @Test
    fun showsTheInstalledVersionAndOpensTheReleasesPage() {
        val app = RuntimeEnvironment.getApplication()
        @Suppress("DEPRECATION")
        val installed = app.packageManager.getPackageInfo(app.packageName, 0).versionName.orEmpty()
        assertTrue("no versionName in the test manifest", installed.isNotBlank())

        compose.setContent {
            GuitarTunerTheme {
                Column { AboutSection() }
            }
        }

        compose.onNodeWithText("Version $installed").assertExists()
        compose.onNodeWithText("Check for updates").performClick()

        val opened = shadowOf(app).nextStartedActivity
        assertEquals(Intent.ACTION_VIEW, opened.action)
        assertEquals(ReleasesUrl, opened.dataString)
    }
}
