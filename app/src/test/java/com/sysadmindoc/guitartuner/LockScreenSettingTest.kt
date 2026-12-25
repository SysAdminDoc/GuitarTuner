package com.sysadmindoc.guitartuner

import androidx.activity.ComponentActivity
import com.sysadmindoc.guitartuner.settings.StoredTunerPreferences
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

@RunWith(RobolectricTestRunner::class)
class LockScreenSettingTest {

    @Test
    fun theTunerShowsOverTheLockScreenOnlyWhenTheSettingIsOn() {
        assertFalse(StoredTunerPreferences().showOverLockScreen)
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()

        activity.showOverLockScreen(true)
        assertTrue(shadowOf(activity).showWhenLocked)

        activity.showOverLockScreen(false)
        assertFalse(shadowOf(activity).showWhenLocked)
    }
}
