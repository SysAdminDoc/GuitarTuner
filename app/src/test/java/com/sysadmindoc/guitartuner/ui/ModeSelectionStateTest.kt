package com.sysadmindoc.guitartuner.ui

import androidx.compose.runtime.snapshots.Snapshot
import androidx.lifecycle.SavedStateHandle
import com.sysadmindoc.guitartuner.tuning.TuningMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class ModeSelectionStateTest {

    @Test
    fun theScreenSeesAChosenModeAndItSurvivesProcessDeath() {
        val saved = SavedStateHandle()
        val vm = TunerViewModel(RuntimeEnvironment.getApplication(), saved)

        // Compose redraws only for state it read while drawing; record what a read touches.
        val reads = mutableSetOf<Any>()
        val snapshot = Snapshot.takeSnapshot(readObserver = { reads += it })
        snapshot.enter { vm.tuningMode }
        snapshot.dispose()
        assertTrue("reading the mode is tracked", reads.isNotEmpty())

        vm.tuningMode = TuningMode.Guided
        vm.guidedStringNumber = 3
        val restored = TunerViewModel(RuntimeEnvironment.getApplication(), saved)
        assertEquals(TuningMode.Guided, restored.tuningMode)
        assertEquals(3, restored.guidedStringNumber)
    }
}
