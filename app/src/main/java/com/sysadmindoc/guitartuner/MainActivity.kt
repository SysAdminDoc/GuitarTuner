package com.sysadmindoc.guitartuner

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color as AndroidColor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sysadmindoc.guitartuner.audio.SoundCue
import com.sysadmindoc.guitartuner.audio.soundCueFor
import com.sysadmindoc.guitartuner.settings.Accidentals
import com.sysadmindoc.guitartuner.settings.StoredTunerPreferences
import com.sysadmindoc.guitartuner.tuning.GuitarTunings
import com.sysadmindoc.guitartuner.tuning.TuningMode
import com.sysadmindoc.guitartuner.tuning.TuningStatus
import com.sysadmindoc.guitartuner.ui.PrimaryAction
import com.sysadmindoc.guitartuner.ui.IntonationScreen
import com.sysadmindoc.guitartuner.ui.PrivacyScreen
import com.sysadmindoc.guitartuner.ui.TunerScreen
import com.sysadmindoc.guitartuner.ui.TuningEditorScreen
import com.sysadmindoc.guitartuner.ui.TunerStateHolder
import com.sysadmindoc.guitartuner.ui.TunerViewModel
import com.sysadmindoc.guitartuner.ui.TuningFileMessage
import com.sysadmindoc.guitartuner.ui.formatA4Hz
import com.sysadmindoc.guitartuner.ui.pitchLabel
import com.sysadmindoc.guitartuner.ui.theme.GuitarTunerTheme
import com.sysadmindoc.guitartuner.ui.theme.isDark
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val quickTune = intent?.action == QuickTuneAction
        setContent {
            TunerRoute(quickTune = quickTune)
        }
    }

    companion object {
        const val QuickTuneAction = "com.sysadmindoc.guitartuner.QUICK_TUNE"
    }
}

@Composable
private fun TunerRoute(quickTune: Boolean = false) {
    val vm: TunerViewModel = viewModel()
    val context = androidx.compose.ui.platform.LocalContext.current
    // Follows language changes, unlike context.resources.
    val appResources = androidx.compose.ui.platform.LocalResources.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val controller = vm.controller
    val stateHolder = vm.stateHolder
    val tonePlayer = vm.tonePlayer
    val spokenFeedback = vm.spokenFeedback
    val cuePlayer = vm.cuePlayer

    var showPrivacy by rememberSaveable { mutableStateOf(false) }
    var showIntonation by rememberSaveable { mutableStateOf(false) }
    var editingTuning by remember { mutableStateOf<com.sysadmindoc.guitartuner.tuning.TuningDefinition?>(null) }
    var showCreateEditor by remember { mutableStateOf(false) }
    var tuningFileMessage by remember { mutableStateOf<TuningFileMessage?>(null) }

    val preferences by vm.preferencesRepository.preferences.collectAsStateWithLifecycle(
        initialValue = StoredTunerPreferences(),
    )
    val customTunings by vm.customTuningRepository.customTunings.collectAsStateWithLifecycle(
        initialValue = emptyList(),
    )
    val uncalibratedTuningCatalog = remember(customTunings) {
        GuitarTunings.catalog(customTunings)
    }
    val tuningCatalog = remember(customTunings, preferences.a4Hz, preferences.capoFret) {
        GuitarTunings.catalog(customTunings, preferences.a4Hz, preferences.capoFret)
    }
    val inputDevices by controller.inputDevices.collectAsStateWithLifecycle()
    val startupTuningId = preferences.startupTuningId()
    val activeTuning = remember(tuningCatalog, vm.selectedTuningId, startupTuningId) {
        tuningCatalog.find(vm.selectedTuningId ?: startupTuningId)
    }
    val state by controller.state.collectAsStateWithLifecycle()
    var hasAudioPermission by remember { mutableStateOf(context.hasAudioPermission()) }

    LaunchedEffect(startupTuningId, tuningCatalog) {
        if (vm.selectedTuningId == null || tuningCatalog.tunings.none { it.id == vm.selectedTuningId }) {
            vm.selectedTuningId = startupTuningId
        }
    }

    LaunchedEffect(activeTuning, showIntonation) {
        // The intonation check listens an octave up, past the tuning's own top string.
        val maxFrequencyHz = activeTuning.maxFrequencyHz * if (showIntonation) IntonationRangeFactor else 1.0
        controller.setTuning(activeTuning.strings, activeTuning.minFrequencyHz, maxFrequencyHz)
        vm.preferencesRepository.rememberLastUsedTuning(activeTuning.id)
        if (activeTuning.strings.none { it.stringNumber == vm.guidedStringNumber }) {
            vm.guidedStringNumber = activeTuning.strings.firstOrNull()?.stringNumber ?: vm.guidedStringNumber
        }
    }

    LaunchedEffect(activeTuning.id, vm.tuningMode, vm.guidedStringNumber) {
        vm.updateTargetSelection()
    }

    LaunchedEffect(inputDevices) {
        // An unplugged microphone can't stay selected, and a restored choice has to reach the recorder.
        val selected = vm.selectedDeviceId
        if (selected != null && inputDevices.none { it.id == selected }) {
            vm.selectedDeviceId = null
            controller.setPreferredDevice(null)
        } else {
            controller.setPreferredDevice(selected)
        }
    }

    LaunchedEffect(preferences.a4Hz) {
        controller.setA4Hz(preferences.a4Hz)
    }

    LaunchedEffect(preferences.accidentals) {
        controller.setUseFlats(preferences.accidentals == Accidentals.Flats)
    }

    LaunchedEffect(preferences.showOverLockScreen) {
        (context as? Activity)?.showOverLockScreen(preferences.showOverLockScreen)
    }

    LaunchedEffect(preferences.freezeAfterDecay) {
        controller.setFreezeAfterDecay(preferences.freezeAfterDecay)
    }

    LaunchedEffect(preferences.centsTolerance) {
        controller.setCentsTolerance(preferences.centsTolerance)
    }

    LaunchedEffect(preferences.noiseGateRms) {
        controller.setNoiseGateRms(preferences.noiseGateRms)
    }

    val ttsResources = appResources
    LaunchedEffect(state.measurement, preferences.spokenFeedback, preferences.noteNaming, state.isListening) {
        if (!preferences.spokenFeedback || !state.isListening) {
            spokenFeedback.stop()
            return@LaunchedEffect
        }
        val measurement = state.measurement
        val target = measurement.target ?: return@LaunchedEffect
        val note = target.pitchLabel(preferences.noteNaming)
        val cents = kotlin.math.abs(measurement.cents ?: 0.0).let {
            String.format(java.util.Locale.US, "%.0f", it)
        }
        val text = when (measurement.status) {
            TuningStatus.InTune -> ttsResources.getString(R.string.tts_in_tune, note)
            TuningStatus.TuneUp -> ttsResources.getString(R.string.tts_tune_up, note, cents)
            TuningStatus.TuneDown -> ttsResources.getString(R.string.tts_tune_down, note, cents)
            else -> return@LaunchedEffect
        }
        spokenFeedback.speak(text)
    }

    var lastCue by remember { mutableStateOf<SoundCue?>(null) }
    var lastCueAtMillis by remember { mutableLongStateOf(0L) }
    LaunchedEffect(state.measurement, preferences.soundCues, state.isListening) {
        if (!preferences.soundCues || !state.isListening) {
            lastCue = null
            return@LaunchedEffect
        }
        val cue = soundCueFor(state.measurement.status) ?: return@LaunchedEffect
        val now = SystemClock.uptimeMillis()
        if (cue == lastCue && now - lastCueAtMillis < SameCueIntervalMillis) return@LaunchedEffect
        lastCue = cue
        lastCueAtMillis = now
        controller.readingHold.pause()
        cuePlayer.playCue(cue) { controller.readingHold.resume() }
    }

    val scope = androidx.compose.runtime.rememberCoroutineScope()

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            tuningFileMessage = try {
                val source = context.readTextFromUri(uri, TunerStateHolder.MaxImportFileSize)
                stateHolder.processImport(source)
            } catch (_: TuningFileTooLargeException) {
                TuningFileMessage.FileTooLarge
            } catch (_: Exception) {
                TuningFileMessage.ReadError
            }
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json"),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            try {
                val result = stateHolder.buildExportJson(uncalibratedTuningCatalog)
                if (result == null) {
                    tuningFileMessage = TuningFileMessage.NoCustomTunings
                } else {
                    context.writeTextToUri(uri, result.first)
                    tuningFileMessage = result.second
                }
            } catch (_: Exception) {
                tuningFileMessage = TuningFileMessage.WriteError
            }
        }
    }

    val activity = context as? ComponentActivity
    var permanentlyDenied by rememberSaveable { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasAudioPermission = granted
        if (granted) {
            permanentlyDenied = false
            controller.clearPermissionError()
            controller.start()
        } else {
            val shouldShowRationale = activity?.shouldShowRequestPermissionRationale(
                Manifest.permission.RECORD_AUDIO,
            ) ?: false
            permanentlyDenied = !shouldShowRationale
            controller.notePermissionDenied()
        }
    }

    DisposableEffect(lifecycleOwner) {
        val lifecycle = lifecycleOwner.lifecycle
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val nowGranted = context.hasAudioPermission()
                    hasAudioPermission = nowGranted
                    if (nowGranted && state.permissionError) {
                        permanentlyDenied = false
                        controller.clearPermissionError()
                    }
                }
                Lifecycle.Event.ON_PAUSE,
                Lifecycle.Event.ON_STOP,
                Lifecycle.Event.ON_DESTROY,
                -> controller.stop()

                else -> Unit
            }
        }
        lifecycle.addObserver(observer)
        onDispose {
            lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(quickTune) {
        if (!quickTune) return@LaunchedEffect
        if (hasAudioPermission) {
            controller.start()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Status and navigation bar icons follow the app's own theme, not the phone's, so they stay
    // readable when someone picks Light on a dark phone or the other way round.
    val darkTheme = preferences.themeMode.isDark()
    DisposableEffect(darkTheme, activity) {
        val bars = if (darkTheme) {
            SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        } else {
            SystemBarStyle.light(AndroidColor.TRANSPARENT, AndroidColor.TRANSPARENT)
        }
        activity?.enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
        onDispose {}
    }

    val requestMicrophone: () -> Unit = {
        when (TunerStateHolder.determinePrimaryAction(hasAudioPermission, permanentlyDenied, false)) {
            PrimaryAction.OpenSettings -> context.openAppSettings()
            PrimaryAction.RequestPermission -> permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            PrimaryAction.Stop,
            PrimaryAction.Start,
            -> controller.start()
        }
    }

    GuitarTunerTheme(themeMode = preferences.themeMode) {
        if (showPrivacy) {
            PrivacyScreen(onBack = { showPrivacy = false })
        } else if (showIntonation) {
            LaunchedEffect(Unit) {
                if (hasAudioPermission && !state.isListening) controller.start()
            }
            IntonationScreen(
                state = state,
                strings = activeTuning.strings,
                noteNaming = preferences.noteNaming,
                onBack = { showIntonation = false },
                onTurnOnMic = requestMicrophone,
            )
        } else if (showCreateEditor || editingTuning != null) {
            val deletedMessage = editingTuning?.let { stringResource(R.string.tuning_deleted, it.name) }
            TuningEditorScreen(
                existingTuning = editingTuning,
                onSave = { tuning ->
                    stateHolder.saveTuning(tuning)
                    editingTuning = null
                    showCreateEditor = false
                },
                onDelete = if (editingTuning != null) { id ->
                    stateHolder.deleteTuning(id)
                    if (vm.selectedTuningId == id) vm.selectedTuningId = null
                    editingTuning = null
                    if (deletedMessage != null) Toast.makeText(context, deletedMessage, Toast.LENGTH_SHORT).show()
                } else null,
                onBack = {
                    editingTuning = null
                    showCreateEditor = false
                },
            )
        } else {
            TunerScreen(
                state = state,
                hasAudioPermission = hasAudioPermission,
                permissionPermanentlyDenied = permanentlyDenied,
                activeTuning = activeTuning,
                tunings = tuningCatalog.tunings,
                tuningMode = vm.tuningMode,
                guidedStringNumber = vm.guidedStringNumber,
                preferences = preferences,
                onPrimaryAction = {
                    when (TunerStateHolder.determinePrimaryAction(
                        hasAudioPermission, permanentlyDenied, state.isListening,
                    )) {
                        PrimaryAction.OpenSettings -> context.openAppSettings()
                        PrimaryAction.RequestPermission ->
                            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        PrimaryAction.Stop -> controller.stop()
                        PrimaryAction.Start -> controller.start()
                    }
                },
                onTuningModeSelected = { mode -> vm.tuningMode = mode },
                onGuidedStringSelected = { stringNumber -> vm.guidedStringNumber = stringNumber },
                onStartupModeSelected = { mode ->
                    vm.selectedTuningId = stateHolder.setStartupMode(mode, preferences)
                },
                onSetFavoriteTuning = { stateHolder.setFavoriteTuning(activeTuning.id) },
                onThemeModeSelected = { mode -> stateHolder.setThemeMode(mode) },
                onFreezeAfterDecayChanged = { enabled -> stateHolder.setFreezeAfterDecay(enabled) },
                onHapticEnabledChanged = { enabled -> stateHolder.setHapticEnabled(enabled) },
                onAutoAdvanceGuidedChanged = { enabled -> stateHolder.setAutoAdvanceGuided(enabled) },
                onSpokenFeedbackChanged = { enabled -> stateHolder.setSpokenFeedback(enabled) },
                onLeftHandedChanged = { enabled -> stateHolder.setLeftHanded(enabled) },
                onCapoFretChanged = { fret -> stateHolder.setCapoFret(fret) },
                onNoteNamingSelected = { naming -> stateHolder.setNoteNaming(naming) },
                onAccidentalsSelected = { spelling -> stateHolder.setAccidentals(spelling) },
                onShowOverLockScreenChanged = { enabled -> stateHolder.setShowOverLockScreen(enabled) },
                onCheckIntonation = { showIntonation = true },
                onSoundCuesChanged = { enabled -> stateHolder.setSoundCues(enabled) },
                onMeterStyleSelected = { style -> stateHolder.setMeterStyle(style) },
                onMeasureA4 = {
                    val measured = TunerStateHolder.measureA4FromLive(
                        state.pitchEstimate.frequencyHz, state.pitchEstimate.confidence,
                    )
                    // A tap that finds no A says so, instead of doing nothing.
                    val message = if (measured != null) {
                        stateHolder.setA4Hz(measured)
                        appResources.getString(R.string.a4_measured, formatA4Hz(measured))
                    } else {
                        appResources.getString(R.string.a4_measure_failed)
                    }
                    Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                },
                onA4CalibrationChanged = { a4Hz -> stateHolder.setA4Hz(a4Hz) },
                onCentsToleranceChanged = { cents -> stateHolder.setCentsTolerance(cents) },
                onNoiseGateChanged = { rms -> stateHolder.setNoiseGateRms(rms) },
                onPegTurnDirectionChanged = { stringNumber, direction ->
                    stateHolder.setPegTurnDirection(stringNumber, direction)
                },
                onTuningSelected = { tuning ->
                    vm.selectedTuningId = tuning.id
                    stateHolder.selectTuning(tuning)
                },
                onCreateTuning = { showCreateEditor = true },
                onEditTuning = { tuning -> editingTuning = tuning },
                onImportTunings = {
                    importLauncher.launch(arrayOf("application/json", "text/json", "text/plain"))
                },
                onExportTunings = {
                    exportLauncher.launch("guitartuner-custom-tunings.json")
                },
                inputDevices = inputDevices,
                selectedDeviceId = vm.selectedDeviceId,
                onInputDeviceSelected = { deviceId ->
                    vm.selectedDeviceId = deviceId
                    controller.setPreferredDevice(deviceId)
                },
                onPlayTone = { frequencyHz ->
                    controller.stop()
                    tonePlayer.play(frequencyHz)
                },
                tuningFileMessage = tuningFileMessage,
                onUndoImport = {
                    (tuningFileMessage as? TuningFileMessage.Imported)?.let { imported ->
                        scope.launch { tuningFileMessage = stateHolder.undoImport(imported) }
                    }
                },
                onShowPrivacy = { showPrivacy = true },
            )
        }
    }
}

private fun Context.hasAudioPermission(): Boolean =
    checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

/** Android's page for this app, where a microphone permission that was refused for good can be turned back on. */
private fun Context.openAppSettings() {
    startActivity(
        Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", packageName, null),
        ),
    )
}

private suspend fun Context.readTextFromUri(uri: Uri, maxChars: Int): String = withContext(Dispatchers.IO) {
    contentResolver.openInputStream(uri)?.bufferedReader().use { reader ->
        val input = reader ?: throw IOException("Could not open selected tuning file.")
        val text = StringBuilder()
        val buffer = CharArray(8_192)
        while (true) {
            val read = input.read(buffer)
            if (read == -1) break
            if (text.length + read > maxChars) throw TuningFileTooLargeException()
            text.append(buffer, 0, read)
        }
        text.toString()
    }
}

private suspend fun Context.writeTextToUri(uri: Uri, text: String) = withContext(Dispatchers.IO) {
    contentResolver.openOutputStream(uri)?.bufferedWriter().use { writer ->
        val output = writer ?: throw IOException("Could not open export destination.")
        output.write(text)
    }
}

private class TuningFileTooLargeException : IOException()

/** Lets the tuner show over the lock screen while it's in front. The rest of the phone stays locked. */
internal fun Activity.showOverLockScreen(enabled: Boolean) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
        setShowWhenLocked(enabled)
    } else if (enabled) {
        @Suppress("DEPRECATION")
        window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
    } else {
        @Suppress("DEPRECATION")
        window.clearFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
    }
}

/** An octave and a little more: the high E's 12th fret is 659 Hz. */
private const val IntonationRangeFactor = 2.2

/** The same cue repeats at most this often while the string stays where it is. */
private const val SameCueIntervalMillis = 1_500L
