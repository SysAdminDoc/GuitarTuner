package com.sysadmindoc.guitartuner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import android.os.Build
import android.view.HapticFeedbackConstants
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.sysadmindoc.guitartuner.audio.InputDeviceInfo
import com.sysadmindoc.guitartuner.audio.TunerSessionState
import com.sysadmindoc.guitartuner.settings.MeterStyle
import com.sysadmindoc.guitartuner.settings.PegTurnDirection
import com.sysadmindoc.guitartuner.settings.StartupTuningMode
import com.sysadmindoc.guitartuner.settings.StoredTunerPreferences
import com.sysadmindoc.guitartuner.settings.ThemeMode
import com.sysadmindoc.guitartuner.tuning.GuitarTunings
import com.sysadmindoc.guitartuner.tuning.TuningDefinition
import com.sysadmindoc.guitartuner.tuning.TuningMode
import com.sysadmindoc.guitartuner.tuning.TuningStatus
import com.sysadmindoc.guitartuner.tuning.guidedOrder
import com.sysadmindoc.guitartuner.tuning.guidedTuningStep
import com.sysadmindoc.guitartuner.tuning.nextGuidedStringNumber
import kotlinx.coroutines.delay
import com.sysadmindoc.guitartuner.ui.theme.GuitarTunerTheme

@Composable
fun TunerScreen(
    state: TunerSessionState,
    hasAudioPermission: Boolean,
    permissionPermanentlyDenied: Boolean,
    activeTuning: TuningDefinition,
    tunings: List<TuningDefinition>,
    tuningMode: TuningMode,
    guidedStringNumber: Int,
    preferences: StoredTunerPreferences,
    onPrimaryAction: () -> Unit,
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
    onEditTuning: (com.sysadmindoc.guitartuner.tuning.TuningDefinition) -> Unit,
    onImportTunings: () -> Unit,
    onExportTunings: () -> Unit,
    tuningFileMessage: TuningFileMessage?,
    onUndoImport: () -> Unit = {},
    inputDevices: List<InputDeviceInfo>,
    selectedDeviceId: Int?,
    onInputDeviceSelected: (Int?) -> Unit,
    onPlayTone: (Double) -> Unit,
    onShowPrivacy: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    var previousInTune by remember { mutableStateOf(false) }
    val currentlyInTune = state.measurement.status == TuningStatus.InTune
    LaunchedEffect(currentlyInTune) {
        if (currentlyInTune && !previousInTune && preferences.hapticEnabled) {
            view.performHapticFeedback(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                else HapticFeedbackConstants.LONG_PRESS,
            )
        }
        previousInTune = currentlyInTune
    }

    var sessionResults by remember { mutableStateOf(emptyMap<Int, Double>()) }

    // Auto mode remembers which strings held in tune, until listening stops or the tuning changes.
    var autoTunedStrings by remember { mutableStateOf(emptySet<Int>()) }
    val heardString = state.measurement.target?.stringNumber
    LaunchedEffect(currentlyInTune, heardString, tuningMode) {
        if (!currentlyInTune || heardString == null || tuningMode != TuningMode.Auto) return@LaunchedEffect
        delay(AutoTickHoldMillis)
        autoTunedStrings = autoTunedStrings + heardString
    }
    LaunchedEffect(state.isListening, tuningMode) {
        if (!state.isListening || tuningMode != TuningMode.Auto) autoTunedStrings = emptySet()
    }
    LaunchedEffect(activeTuning.id) {
        autoTunedStrings = emptySet()
    }
    var showSessionSummary by remember { mutableStateOf(false) }

    var stretchModeActive by remember { mutableStateOf(false) }
    var stretchPassNumber by remember { mutableStateOf(0) }
    var stretchPreviousCents by remember { mutableStateOf(emptyMap<Int, Double>()) }
    var stretchCurrentCents by remember { mutableStateOf(emptyMap<Int, Double>()) }
    val stretchMaxDrift = if (stretchPassNumber >= 2 && stretchPreviousCents.isNotEmpty()) {
        stretchPreviousCents.maxOfOrNull { (stringNum, prevCents) ->
            val curCents = stretchCurrentCents[stringNum] ?: prevCents
            kotlin.math.abs(curCents - prevCents)
        } ?: 0.0
    } else {
        null
    }
    val stretchSettled = stretchMaxDrift != null && stretchMaxDrift <= preferences.centsTolerance
    val onStretchModeToggle: () -> Unit = {
        if (stretchModeActive) {
            stretchModeActive = false
            stretchPassNumber = 0
            stretchPreviousCents = emptyMap()
            stretchCurrentCents = emptyMap()
        } else {
            stretchModeActive = true
            stretchPassNumber = 1
            stretchPreviousCents = emptyMap()
            stretchCurrentCents = emptyMap()
        }
    }

    LaunchedEffect(currentlyInTune, tuningMode, guidedStringNumber) {
        if (!currentlyInTune || tuningMode != TuningMode.Guided || !preferences.autoAdvanceGuided) return@LaunchedEffect
        val step = guidedTuningStep(activeTuning.strings, guidedStringNumber) ?: return@LaunchedEffect

        val cents = state.measurement.cents ?: 0.0
        sessionResults = sessionResults + (guidedStringNumber to cents)

        if (stretchModeActive) {
            stretchCurrentCents = stretchCurrentCents + (guidedStringNumber to cents)
        }

        val isLastStep = step.index >= step.total - 1
        if (isLastStep && !stretchModeActive) {
            showSessionSummary = true
            return@LaunchedEffect
        }

        delay(1500)
        if (preferences.hapticEnabled) {
            view.performHapticFeedback(
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM
                else HapticFeedbackConstants.LONG_PRESS,
            )
        }
        if (isLastStep && stretchModeActive) {
            stretchPreviousCents = stretchCurrentCents
            stretchCurrentCents = emptyMap()
            stretchPassNumber += 1
            val firstString = activeTuning.strings.guidedOrder().firstOrNull()?.stringNumber ?: return@LaunchedEffect
            onGuidedStringSelected(firstString)
        } else {
            val nextString = nextGuidedStringNumber(activeTuning.strings, guidedStringNumber)
            onGuidedStringSelected(nextString)
        }
    }

    LaunchedEffect(tuningMode, activeTuning.id) {
        sessionResults = emptyMap()
        showSessionSummary = false
    }

    if (state.isListening) {
        KeepScreenOn()
    }

    var fullscreenMode by remember { mutableStateOf(false) }

    if (fullscreenMode && state.isListening) {
        FullscreenTunerView(
            state = state,
            noteNaming = preferences.noteNaming,
            onExit = { fullscreenMode = false },
        )
        return
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding(),
        ) {
            val wideLayout = maxWidth >= 720.dp
            val mobileActionReserve = if (wideLayout) 0.dp else 96.dp
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 24.dp)
                    .padding(bottom = mobileActionReserve),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                TunerHeader(
                    state = state,
                    hasAudioPermission = hasAudioPermission,
                    activeTuning = activeTuning,
                    tuningMode = tuningMode,
                )

                if (wideLayout) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            TunerActionButtons(
                                state = state,
                                hasAudioPermission = hasAudioPermission,
                                permissionPermanentlyDenied = permissionPermanentlyDenied,
                                onPrimaryAction = onPrimaryAction,
                                onFullscreen = { fullscreenMode = true },
                            )
                            TunerMeterPanel(
                                state = state,
                                hasAudioPermission = hasAudioPermission,
                                permissionPermanentlyDenied = permissionPermanentlyDenied,
                                activeTuning = activeTuning,
                                tuningMode = tuningMode,
                                guidedStringNumber = guidedStringNumber,
                                pegTurnDirections = preferences.pegTurnDirections,
                                noteNaming = preferences.noteNaming,
                                meterStyle = preferences.meterStyle,
                                tunedStrings = autoTunedStrings,
                                centsTolerance = preferences.centsTolerance,
                                onShowPrivacy = onShowPrivacy,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            if (showSessionSummary) {
                                SessionSummaryCard(
                                    strings = activeTuning.strings,
                                    results = sessionResults,
                                    noteNaming = preferences.noteNaming,
                                    centsTolerance = preferences.centsTolerance,
                                    onDismiss = {
                                        showSessionSummary = false
                                        sessionResults = emptyMap()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                        TunerSettingsPanel(
                            activeTuning = activeTuning,
                            tunings = tunings,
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
                            onStartupModeSelected = onStartupModeSelected,
                            onSetFavoriteTuning = onSetFavoriteTuning,
                            onThemeModeSelected = onThemeModeSelected,
                            onFreezeAfterDecayChanged = onFreezeAfterDecayChanged,
                            onHapticEnabledChanged = onHapticEnabledChanged,
                            onAutoAdvanceGuidedChanged = onAutoAdvanceGuidedChanged,
                            onSpokenFeedbackChanged = onSpokenFeedbackChanged,
                            onLeftHandedChanged = onLeftHandedChanged,
                            onCapoFretChanged = onCapoFretChanged,
                            onNoteNamingSelected = onNoteNamingSelected,
                            onAccidentalsSelected = onAccidentalsSelected,
                            onShowOverLockScreenChanged = onShowOverLockScreenChanged,
                            onCheckIntonation = onCheckIntonation,
                            onSoundCuesChanged = onSoundCuesChanged,
                            onMeterStyleSelected = onMeterStyleSelected,
                            onMeasureA4 = onMeasureA4,
                            onA4CalibrationChanged = onA4CalibrationChanged,
                            onCentsToleranceChanged = onCentsToleranceChanged,
                            onNoiseGateChanged = onNoiseGateChanged,
                            onPegTurnDirectionChanged = onPegTurnDirectionChanged,
                            onTuningSelected = onTuningSelected,
                            onCreateTuning = onCreateTuning,
                            onEditTuning = onEditTuning,
                            onImportTunings = onImportTunings,
                            onExportTunings = onExportTunings,
                            inputDevices = inputDevices,
                            selectedDeviceId = selectedDeviceId,
                            onInputDeviceSelected = onInputDeviceSelected,
                            onPlayTone = onPlayTone,
                            tuningFileMessage = tuningFileMessage,
                            onUndoImport = onUndoImport,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    TunerMeterPanel(
                        state = state,
                        hasAudioPermission = hasAudioPermission,
                        permissionPermanentlyDenied = permissionPermanentlyDenied,
                        activeTuning = activeTuning,
                        tuningMode = tuningMode,
                        guidedStringNumber = guidedStringNumber,
                        pegTurnDirections = preferences.pegTurnDirections,
                        noteNaming = preferences.noteNaming,
                        meterStyle = preferences.meterStyle,
                        tunedStrings = autoTunedStrings,
                        centsTolerance = preferences.centsTolerance,
                        onShowPrivacy = onShowPrivacy,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (showSessionSummary) {
                        SessionSummaryCard(
                            strings = activeTuning.strings,
                            results = sessionResults,
                            noteNaming = preferences.noteNaming,
                            centsTolerance = preferences.centsTolerance,
                            onDismiss = {
                                showSessionSummary = false
                                sessionResults = emptyMap()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    TunerSettingsPanel(
                        activeTuning = activeTuning,
                        tunings = tunings,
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
                        onStartupModeSelected = onStartupModeSelected,
                        onSetFavoriteTuning = onSetFavoriteTuning,
                        onThemeModeSelected = onThemeModeSelected,
                        onFreezeAfterDecayChanged = onFreezeAfterDecayChanged,
                        onHapticEnabledChanged = onHapticEnabledChanged,
                        onAutoAdvanceGuidedChanged = onAutoAdvanceGuidedChanged,
                        onSpokenFeedbackChanged = onSpokenFeedbackChanged,
                        onLeftHandedChanged = onLeftHandedChanged,
                        onCapoFretChanged = onCapoFretChanged,
                        onNoteNamingSelected = onNoteNamingSelected,
                        onAccidentalsSelected = onAccidentalsSelected,
                        onShowOverLockScreenChanged = onShowOverLockScreenChanged,
                        onCheckIntonation = onCheckIntonation,
                        onSoundCuesChanged = onSoundCuesChanged,
                        onMeterStyleSelected = onMeterStyleSelected,
                        onMeasureA4 = onMeasureA4,
                        onA4CalibrationChanged = onA4CalibrationChanged,
                        onCentsToleranceChanged = onCentsToleranceChanged,
                        onNoiseGateChanged = onNoiseGateChanged,
                        onPegTurnDirectionChanged = onPegTurnDirectionChanged,
                        onTuningSelected = onTuningSelected,
                        onCreateTuning = onCreateTuning,
                        onEditTuning = onEditTuning,
                        onImportTunings = onImportTunings,
                        onExportTunings = onExportTunings,
                        inputDevices = inputDevices,
                        selectedDeviceId = selectedDeviceId,
                        onInputDeviceSelected = onInputDeviceSelected,
                        onPlayTone = onPlayTone,
                        tuningFileMessage = tuningFileMessage,
                        onUndoImport = onUndoImport,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
            if (!wideLayout) {
                MobileActionDock(
                    state = state,
                    hasAudioPermission = hasAudioPermission,
                    permissionPermanentlyDenied = permissionPermanentlyDenied,
                    onPrimaryAction = onPrimaryAction,
                    onFullscreen = { fullscreenMode = true },
                )
            }
        }
    }
}

@Preview(name = "Phone portrait", widthDp = 360, heightDp = 740)
@Preview(name = "Phone landscape", widthDp = 840, heightDp = 360)
@Preview(name = "Split screen", widthDp = 320, heightDp = 600)
@Preview(name = "Tablet", widthDp = 900, heightDp = 1100)
@Preview(name = "Foldable", widthDp = 673, heightDp = 841)
@Composable
private fun TunerScreenPreview() {
    GuitarTunerTheme {
        TunerScreen(
            state = TunerSessionState(),
            hasAudioPermission = true,
            permissionPermanentlyDenied = false,
            activeTuning = GuitarTunings.standard,
            tunings = GuitarTunings.builtIns,
            tuningMode = TuningMode.Auto,
            guidedStringNumber = 6,
            preferences = StoredTunerPreferences(),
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

@Composable
private fun BoxScope.MobileActionDock(
    state: TunerSessionState,
    hasAudioPermission: Boolean,
    permissionPermanentlyDenied: Boolean,
    onPrimaryAction: () -> Unit,
    onFullscreen: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth(),
        color = MaterialTheme.colorScheme.background,
        shadowElevation = 8.dp,
    ) {
        Column {
            // A shadow doesn't show on AMOLED black, so a hairline marks where the dock starts.
            HorizontalDivider(thickness = PanelBorderWidth, color = MaterialTheme.colorScheme.outlineVariant)
            TunerActionButtons(
                state = state,
                hasAudioPermission = hasAudioPermission,
                permissionPermanentlyDenied = permissionPermanentlyDenied,
                onPrimaryAction = onPrimaryAction,
                onFullscreen = onFullscreen,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp),
            )
        }
    }
}

/** How long a string has to stay in tune before Auto mode ticks it. */
private const val AutoTickHoldMillis = 600L
