package com.sysadmindoc.guitartuner.ui

import android.content.ComponentName
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import com.sysadmindoc.guitartuner.audio.AudioInputLevel
import com.sysadmindoc.guitartuner.audio.TunerSessionState
import com.sysadmindoc.guitartuner.pitch.PitchEstimate
import com.sysadmindoc.guitartuner.pitch.SignalStatus
import com.sysadmindoc.guitartuner.settings.StoredTunerPreferences
import com.sysadmindoc.guitartuner.tuning.GuitarTunings
import com.sysadmindoc.guitartuner.tuning.TuningDirection
import com.sysadmindoc.guitartuner.tuning.TuningMeasurement
import com.sysadmindoc.guitartuner.tuning.TuningMode
import com.sysadmindoc.guitartuner.ui.theme.GuitarTunerTheme
import org.junit.rules.TestWatcher
import org.junit.runner.Description
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf

/**
 * Compose tests launch a plain ComponentActivity. Registering it here keeps
 * ui-test-manifest, and the extra activity it declares, out of the debug APK.
 */
class RegisterHostActivityRule : TestWatcher() {
    override fun starting(description: Description) {
        val app = RuntimeEnvironment.getApplication()
        shadowOf(app.packageManager).addActivityIfNotPresent(
            ComponentName(app.packageName, ComponentActivity::class.java.name),
        )
    }
}

/** A session that hears the low E string a third of a semitone flat. */
internal fun listeningState(): TunerSessionState {
    val lowE = GuitarTunings.standard.strings.first { it.stringNumber == 6 }
    return TunerSessionState(
        isListening = true,
        pitchEstimate = PitchEstimate(
            frequencyHz = 80.9,
            confidence = 0.93,
            rms = 0.08,
            clipping = false,
            status = SignalStatus.Detected,
        ),
        measurement = TuningMeasurement.detected(
            target = lowE,
            frequencyHz = 80.9,
            cents = -32.0,
            confidence = 0.93,
            direction = TuningDirection.TuneUp,
        ),
        inputLevel = AudioInputLevel(
            rms = 0.08,
            peak = 0.21,
            readCount = 40,
            sourceLabel = "Unprocessed",
            sampleRateHz = 48000,
        ),
    )
}

@Composable
internal fun TestTunerScreen(
    state: TunerSessionState = TunerSessionState(),
    tuningMode: TuningMode = TuningMode.Auto,
    preferences: StoredTunerPreferences = StoredTunerPreferences(),
) {
    GuitarTunerTheme {
        TunerScreen(
            state = state,
            hasAudioPermission = true,
            permissionPermanentlyDenied = false,
            activeTuning = GuitarTunings.standard,
            tunings = GuitarTunings.builtIns,
            tuningMode = tuningMode,
            guidedStringNumber = 6,
            preferences = preferences,
            onPrimaryAction = {},
            onTuningModeSelected = {},
            onGuidedStringSelected = {},
            onStartupModeSelected = {},
            onSetFavoriteTuning = {},
            onThemeModeSelected = {},
            onFreezeAfterDecayChanged = {},
            onHapticEnabledChanged = {},
            onAutoAdvanceGuidedChanged = {},
            onSpokenFeedbackChanged = {},
            onLeftHandedChanged = {},
            onCapoFretChanged = {},
            onNoteNamingSelected = {},
            onMeterStyleSelected = {},
            onMeasureA4 = {},
            onA4CalibrationChanged = {},
            onCentsToleranceChanged = {},
            onNoiseGateChanged = {},
            onPegTurnDirectionChanged = { _, _ -> },
            onTuningSelected = {},
            onCreateTuning = {},
            onEditTuning = {},
            onImportTunings = {},
            onExportTunings = {},
            inputDevices = emptyList(),
            selectedDeviceId = null,
            onInputDeviceSelected = {},
            onPlayTone = {},
            tuningFileMessage = null,
            onShowPrivacy = {},
        )
    }
}

/** Every string the screen shows as text, on screen or scrolled off. */
internal fun ComposeContentTestRule.visibleTexts(): List<String> =
    onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
        .fetchSemanticsNodes()
        .flatMap { node -> node.config[SemanticsProperties.Text].map { it.text } }
