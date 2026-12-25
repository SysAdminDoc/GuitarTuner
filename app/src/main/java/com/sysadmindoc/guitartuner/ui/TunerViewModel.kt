package com.sysadmindoc.guitartuner.ui

import android.app.Application
import android.content.Context
import android.media.AudioManager
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.sysadmindoc.guitartuner.audio.AudioCaptureController
import com.sysadmindoc.guitartuner.audio.SpokenFeedbackController
import com.sysadmindoc.guitartuner.audio.TonePlayer
import com.sysadmindoc.guitartuner.settings.CustomTuningRepository
import com.sysadmindoc.guitartuner.settings.TunerPreferencesRepository
import com.sysadmindoc.guitartuner.settings.tunerPreferencesDataStore
import com.sysadmindoc.guitartuner.tuning.GuitarTunings
import com.sysadmindoc.guitartuner.tuning.TuningMode
import com.sysadmindoc.guitartuner.tuning.TuningTargetSelection
import kotlin.properties.ReadWriteProperty
import kotlin.reflect.KProperty

class TunerViewModel(
    application: Application,
    private val savedState: SavedStateHandle,
) : AndroidViewModel(application) {

    private val context: Context = application.applicationContext

    val preferencesRepository = TunerPreferencesRepository(context.tunerPreferencesDataStore)
    val customTuningRepository = CustomTuningRepository(context.tunerPreferencesDataStore)
    val stateHolder = TunerStateHolder(preferencesRepository, customTuningRepository, viewModelScope)

    val controller: AudioCaptureController = run {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val supportsUnprocessed = audioManager.getProperty(
            AudioManager.PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED,
        ) == "true"
        AudioCaptureController(
            scope = viewModelScope,
            supportsUnprocessedSource = supportsUnprocessed,
            audioManager = audioManager,
            context = context,
        )
    }

    val tonePlayer = TonePlayer()

    // Cues get their own player so a reference tone and a cue never cut each other off.
    val cuePlayer = TonePlayer()
    val spokenFeedback = SpokenFeedbackController(context) { speaking ->
        if (speaking) controller.readingHold.pause() else controller.readingHold.resume()
    }

    // The screen reads these while it draws, so each one is snapshot state. A plain
    // SavedStateHandle read isn't observed, and a chip tapped while the tuner sat idle
    // changed nothing on screen until something else redrew it.
    var selectedTuningId: String? by SavedSnapshotState(savedState, "selectedTuningId", null)
    var tuningMode: TuningMode by SavedSnapshotState(savedState, "tuningMode", TuningMode.Auto)
    var guidedStringNumber: Int by SavedSnapshotState(savedState, "guidedStringNumber", 6)
    var selectedDeviceId: Int? by SavedSnapshotState(savedState, "selectedDeviceId", null)

    fun updateTargetSelection() {
        controller.setTargetSelection(
            when (tuningMode) {
                TuningMode.Auto -> TuningTargetSelection.auto()
                TuningMode.Guided -> TuningTargetSelection.guided(guidedStringNumber)
                TuningMode.Chromatic -> TuningTargetSelection.chromatic()
            },
        )
    }

    override fun onCleared() {
        controller.close()
        tonePlayer.stop()
        cuePlayer.stop()
        spokenFeedback.close()
    }
}

/** Snapshot state Compose observes, copied into [handle] under [key] so it survives process death. */
private class SavedSnapshotState<T>(
    private val handle: SavedStateHandle,
    private val key: String,
    default: T,
) : ReadWriteProperty<Any?, T> {
    private var current by mutableStateOf(handle.get<T>(key) ?: default)

    override fun getValue(thisRef: Any?, property: KProperty<*>): T = current

    override fun setValue(thisRef: Any?, property: KProperty<*>, value: T) {
        current = value
        handle[key] = value
    }
}
