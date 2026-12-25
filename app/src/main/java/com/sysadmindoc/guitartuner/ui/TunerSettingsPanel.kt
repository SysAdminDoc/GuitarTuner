package com.sysadmindoc.guitartuner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.sysadmindoc.guitartuner.audio.InputDeviceInfo
import com.sysadmindoc.guitartuner.settings.MeterStyle
import com.sysadmindoc.guitartuner.settings.PegTurnDirection
import com.sysadmindoc.guitartuner.settings.StartupTuningMode
import com.sysadmindoc.guitartuner.settings.StoredTunerPreferences
import com.sysadmindoc.guitartuner.settings.ThemeMode
import com.sysadmindoc.guitartuner.tuning.TuningDefinition
import com.sysadmindoc.guitartuner.tuning.TuningMode

@Composable
internal fun TunerSettingsPanel(
    activeTuning: TuningDefinition,
    tunings: List<TuningDefinition>,
    tuningMode: TuningMode,
    guidedStringNumber: Int,
    preferences: StoredTunerPreferences,
    stretchModeActive: Boolean,
    stretchPassNumber: Int,
    stretchMaxDrift: Double?,
    stretchSettled: Boolean,
    onStretchModeToggle: () -> Unit,
    onTuningModeSelected: (TuningMode) -> Unit,
    onGuidedStringSelected: (Int) -> Unit,
    onStartupModeSelected: (StartupTuningMode) -> Unit,
    onSetFavoriteTuning: () -> Unit,
    onThemeModeSelected: (ThemeMode) -> Unit,
    onFreezeAfterDecayChanged: (Boolean) -> Unit,
    onHapticEnabledChanged: (Boolean) -> Unit,
    onAutoAdvanceGuidedChanged: (Boolean) -> Unit,
    onSpokenFeedbackChanged: (Boolean) -> Unit,
    onLeftHandedChanged: (Boolean) -> Unit,
    onCapoFretChanged: (Int) -> Unit,
    onNoteNamingSelected: (com.sysadmindoc.guitartuner.settings.NoteNaming) -> Unit,
    onAccidentalsSelected: (com.sysadmindoc.guitartuner.settings.Accidentals) -> Unit = {},
    onShowOverLockScreenChanged: (Boolean) -> Unit = {},
    onCheckIntonation: () -> Unit = {},
    onSoundCuesChanged: (Boolean) -> Unit = {},
    onMeterStyleSelected: (MeterStyle) -> Unit,
    onMeasureA4: () -> Unit,
    onA4CalibrationChanged: (Double) -> Unit,
    onCentsToleranceChanged: (Double) -> Unit,
    onNoiseGateChanged: (Double) -> Unit,
    onPegTurnDirectionChanged: (Int, PegTurnDirection) -> Unit,
    onTuningSelected: (TuningDefinition) -> Unit,
    onCreateTuning: () -> Unit,
    onEditTuning: (TuningDefinition) -> Unit,
    onImportTunings: () -> Unit,
    onExportTunings: () -> Unit,
    inputDevices: List<InputDeviceInfo>,
    selectedDeviceId: Int?,
    onInputDeviceSelected: (Int?) -> Unit,
    onPlayTone: (Double) -> Unit,
    tuningFileMessage: TuningFileMessage?,
    onUndoImport: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val hasCustomTunings = tunings.any { !it.isBuiltIn }
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        TuningSection(
            activeTuning = activeTuning,
            tunings = tunings,
            onTuningSelected = onTuningSelected,
            onCreateTuning = onCreateTuning,
            onEditTuning = onEditTuning,
            onCheckIntonation = onCheckIntonation,
            capoFret = preferences.capoFret,
            onCapoFretChanged = onCapoFretChanged,
        )
        ModeSection(
            activeTuning = activeTuning,
            tuningMode = tuningMode,
            guidedStringNumber = guidedStringNumber,
            preferences = preferences,
            stretchModeActive = stretchModeActive,
            stretchPassNumber = stretchPassNumber,
            stretchMaxDrift = stretchMaxDrift,
            stretchSettled = stretchSettled,
            onStretchModeToggle = onStretchModeToggle,
            onTuningModeSelected = onTuningModeSelected,
            onGuidedStringSelected = onGuidedStringSelected,
            onPegTurnDirectionChanged = onPegTurnDirectionChanged,
            onPlayTone = onPlayTone,
        )
        DisplaySection(
            preferences = preferences,
            onThemeModeSelected = onThemeModeSelected,
            onNoteNamingSelected = onNoteNamingSelected,
            onAccidentalsSelected = onAccidentalsSelected,
            onMeterStyleSelected = onMeterStyleSelected,
            onLeftHandedChanged = onLeftHandedChanged,
        )
        FeedbackSection(
            preferences = preferences,
            onHapticEnabledChanged = onHapticEnabledChanged,
            onSpokenFeedbackChanged = onSpokenFeedbackChanged,
            onSoundCuesChanged = onSoundCuesChanged,
        )
        BehaviorSection(
            preferences = preferences,
            activeTuning = activeTuning,
            favoriteTuning = tunings.firstOrNull { it.id == preferences.favoriteTuningId },
            onStartupModeSelected = onStartupModeSelected,
            onSetFavoriteTuning = onSetFavoriteTuning,
            onAutoAdvanceGuidedChanged = onAutoAdvanceGuidedChanged,
            onFreezeAfterDecayChanged = onFreezeAfterDecayChanged,
            onShowOverLockScreenChanged = onShowOverLockScreenChanged,
        )
        PrecisionSection(
            preferences = preferences,
            onMeasureA4 = onMeasureA4,
            onA4CalibrationChanged = onA4CalibrationChanged,
            onCentsToleranceChanged = onCentsToleranceChanged,
            onNoiseGateChanged = onNoiseGateChanged,
        )
        if (inputDevices.isNotEmpty()) {
            InputDeviceSection(
                inputDevices = inputDevices,
                selectedDeviceId = selectedDeviceId,
                onInputDeviceSelected = onInputDeviceSelected,
            )
        }
        FilesSection(
            hasCustomTunings = hasCustomTunings,
            onImportTunings = onImportTunings,
            onExportTunings = onExportTunings,
            tuningFileMessage = tuningFileMessage,
            onUndoImport = onUndoImport,
        )
        AboutSection()
    }
}
