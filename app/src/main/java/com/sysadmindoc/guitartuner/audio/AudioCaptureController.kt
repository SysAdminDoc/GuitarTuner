package com.sysadmindoc.guitartuner.audio

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioRecordingConfiguration
import android.media.AudioRouting
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.AudioEffect
import android.media.audiofx.AutomaticGainControl
import android.media.audiofx.NoiseSuppressor
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import com.sysadmindoc.guitartuner.R
import com.sysadmindoc.guitartuner.pitch.PhaseRefiner
import com.sysadmindoc.guitartuner.pitch.PitchDetectorConfig
import com.sysadmindoc.guitartuner.pitch.SignalStatus
import com.sysadmindoc.guitartuner.pitch.StrobeTracker
import com.sysadmindoc.guitartuner.pitch.YinPitchDetector
import com.sysadmindoc.guitartuner.tuning.GuitarString
import com.sysadmindoc.guitartuner.tuning.MeasurementFreeze
import com.sysadmindoc.guitartuner.tuning.StableMeasurementSmoother
import com.sysadmindoc.guitartuner.tuning.StandardGuitarTuning
import com.sysadmindoc.guitartuner.tuning.TuningAnalyzer
import com.sysadmindoc.guitartuner.tuning.TuningStatus
import com.sysadmindoc.guitartuner.tuning.TuningTargetSelection
import java.io.Closeable
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/** Samples between the start of one analysis frame and the next. */
internal const val AnalysisHopSize = 2_048

private const val ShortFrameSize = 4_096
private const val LongFrameSize = 8_192
private const val LongFrameBelowHz = 50.0

/**
 * Samples analyzed at a time. At 48 kHz the short frame holds about three and a half periods
 * of a bass low E and fewer of a low B, so a tuning with a string below 50 Hz gets the long one.
 */
internal fun analysisFrameSize(strings: List<GuitarString>): Int {
    val lowest = strings.minOfOrNull { it.frequencyHz } ?: return ShortFrameSize
    return if (lowest < LongFrameBelowHz) LongFrameSize else ShortFrameSize
}

class AudioCaptureController(
    private val scope: CoroutineScope,
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    initialPitchDetector: YinPitchDetector = YinPitchDetector(),
    initialStrings: List<GuitarString> = StandardGuitarTuning.strings,
    private val supportsUnprocessedSource: Boolean = false,
    private val audioManager: AudioManager? = null,
    private val context: Context? = null,
) : Closeable {
    private val _state = MutableStateFlow(TunerSessionState())
    val state: StateFlow<TunerSessionState> = _state.asStateFlow()

    @Volatile
    private var pitchDetector: YinPitchDetector = initialPitchDetector

    private var currentStrings: List<GuitarString> = initialStrings
    private var targetSelection: TuningTargetSelection = TuningTargetSelection.auto()
    private var centsTolerance: Double = 5.0
    private var a4Hz: Double = 440.0
    private var useFlats: Boolean = false

    @Volatile
    private var tuningAnalyzer: TuningAnalyzer = TuningAnalyzer(currentStrings, targetSelection)

    @Volatile
    private var frameSize: Int = analysisFrameSize(initialStrings)

    @Volatile
    private var freezeAfterDecay: Boolean = false

    @Volatile
    private var preferredDeviceId: Int? = null

    // What Android says about our recording on API 29 and newer: true while another app holds
    // the microphone and we only get silence. Null when Android hasn't said, or can't.
    @Volatile
    private var silencedByAndroid: Boolean? = null

    // The mic Android actually routed the recording to ("Bottom mic", "iRig HD 2"). Null until
    // Android reports a route; follows routing changes such as a headset plugged in mid-session.
    @Volatile
    private var routedInputLabel: String? = null

    /** Paused while the app's own speech or sound cues play, so it never measures itself. */
    val readingHold = ReadingHold()

    private val measurementFreeze = MeasurementFreeze()
    private val measurementSmoother = StableMeasurementSmoother()
    private val phaseRefiner = PhaseRefiner()
    private val strobe = StrobeTracker()

    private var captureJob: Job? = null

    @Volatile
    private var activeRecord: AudioRecord? = null

    /** Only the capture thread touches this. */
    private var voiceEffects: List<AudioEffect> = emptyList()

    private val _inputDevices = MutableStateFlow(availableInputDevices())

    /** The microphones Android offers right now. Follows devices being plugged in and removed. */
    val inputDevices: StateFlow<List<InputDeviceInfo>> = _inputDevices.asStateFlow()

    private val deviceCallback = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>) {
            _inputDevices.value = availableInputDevices()
        }

        override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>) {
            _inputDevices.value = availableInputDevices()
        }
    }

    init {
        audioManager?.registerAudioDeviceCallback(deviceCallback, null)
    }

    @Synchronized
    fun start() {
        if (captureJob?.isActive == true) return
        _state.update { it.copy(isListening = true) }
        val job = scope.launch(dispatcher) {
            runCaptureLoop()
        }
        captureJob = job
        job.invokeOnCompletion {
            if (captureJob === job) {
                captureJob = null
            }
        }
    }

    @Synchronized
    fun stop() {
        val job = captureJob
        captureJob = null
        job?.cancel()
        activeRecord?.safeStop()
        measurementSmoother.reset()
        measurementFreeze.reset()
        phaseRefiner.reset()
        _state.update { it.copy(isListening = false, micStolen = false) }
    }

    /**
     * Writes from the capture thread. A read that was already in flight when [stop] ran
     * returns afterwards, and its result must not bring the session back.
     */
    private inline fun updateWhileListening(transform: (TunerSessionState) -> TunerSessionState) {
        _state.update { current -> if (current.isListening) transform(current) else current }
    }

    fun notePermissionDenied() {
        _state.update {
            TunerSessionState(
                isListening = false,
                permissionError = true,
            )
        }
    }

    fun clearPermissionError() {
        _state.update { it.copy(permissionError = false) }
    }

    fun setTuning(strings: List<GuitarString>, minFrequencyHz: Double = 70.0, maxFrequencyHz: Double = 450.0) {
        currentStrings = strings
        frameSize = analysisFrameSize(strings)
        pitchDetector = YinPitchDetector(
            PitchDetectorConfig(
                silenceRms = pitchDetector.config.silenceRms,
                minFrequencyHz = minFrequencyHz,
                maxFrequencyHz = maxFrequencyHz,
            ),
        )
        rebuildAnalyzer()
    }

    fun setTargetSelection(selection: TuningTargetSelection) {
        targetSelection = selection
        rebuildAnalyzer()
    }

    fun setCentsTolerance(cents: Double) {
        centsTolerance = cents
        rebuildAnalyzer()
    }

    fun setNoiseGateRms(rms: Double) {
        pitchDetector = YinPitchDetector(
            pitchDetector.config.copy(silenceRms = rms),
        )
        _state.update { it.copy(inputLevel = it.inputLevel.copy(silenceThreshold = rms)) }
    }

    fun setA4Hz(hz: Double) {
        a4Hz = hz
        rebuildAnalyzer()
    }

    /** Chromatic mode names accidentals as flats (Bb) instead of sharps (A#). */
    fun setUseFlats(enabled: Boolean) {
        if (useFlats == enabled) return
        useFlats = enabled
        rebuildAnalyzer()
    }

    private fun rebuildAnalyzer() {
        tuningAnalyzer = TuningAnalyzer(
            strings = currentStrings,
            targetSelection = targetSelection,
            inTuneCents = centsTolerance,
            a4Hz = a4Hz,
            useFlats = useFlats,
        )
        measurementSmoother.reset()
        measurementFreeze.reset()
    }

    fun setFreezeAfterDecay(enabled: Boolean) {
        freezeAfterDecay = enabled
    }

    @Synchronized
    fun setPreferredDevice(deviceId: Int?) {
        if (preferredDeviceId == deviceId) return
        preferredDeviceId = deviceId
        if (captureJob?.isActive == true) {
            // A recorder takes its device when it's built, so a new choice needs a new recorder.
            stop()
            start()
        }
    }

    override fun close() {
        audioManager?.unregisterAudioDeviceCallback(deviceCallback)
        stop()
        activeRecord?.safeRelease()
        activeRecord = null
    }

    @SuppressLint("MissingPermission")
    private suspend fun runCaptureLoop() {
        val excludedSources = mutableSetOf<Int>()
        val captureContext = currentCoroutineContext()

        while (captureContext.isActive) {
            val recorder = try {
                buildAudioRecord(excludedSources)
            } catch (_: RuntimeException) {
                if (!captureContext.isActive) return
                _state.update {
                    TunerSessionState(
                        isListening = false,
                        audioError = AudioError.MicInitFailed,
                    )
                }
                return
            }
            activeRecord = recorder
            var retryWithNextSource = false
            var silencingWatch: AudioManager.AudioRecordingCallback? = null
            val routingWatch = AudioRouting.OnRoutingChangedListener { routing ->
                routedInputLabel = routing.routedDevice?.let(::routedDeviceLabel)
            }

            try {
                switchOffVoiceProcessing(recorder)
                recorder.addOnRoutingChangedListener(routingWatch, null)
                recorder.startRecording()
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) silencingWatch = watchSilencing(recorder)
                routedInputLabel = recorder.routedDevice?.let(::routedDeviceLabel)
                val recorderSampleRate = recorder.sampleRate.takeIf { it > 0 } ?: PreferredSampleRate
                val sourceLabel = recorder.audioSource.audioSourceLabel()
                updateWhileListening {
                    it.copy(
                        inputLevel = AudioInputLevel(
                            sourceLabel = routedInputLabel,
                            sampleRateHz = recorderSampleRate,
                            silenceThreshold = pitchDetector.config.silenceRms,
                        ),
                        audioError = null,
                    )
                }
                Log.i(
                    LogTag,
                    "Started microphone capture source=$sourceLabel input=$routedInputLabel " +
                        "sampleRate=$recorderSampleRate bufferFrames=${recorder.bufferSizeInFrames}",
                )
                retryWithNextSource = captureReadLoop(recorder, recorderSampleRate)
                if (retryWithNextSource) {
                    excludedSources.add(recorder.audioSource)
                    Log.w(LogTag, "Source $sourceLabel produced only zeros during startup, trying next source.")
                }
            } catch (_: RuntimeException) {
                if (!captureContext.isActive) return
                _state.update {
                    TunerSessionState(
                        isListening = false,
                        pitchEstimate = it.pitchEstimate.copy(status = SignalStatus.Unstable),
                        audioError = AudioError.CaptureStopped,
                    )
                }
                return
            } finally {
                silencingWatch?.let { audioManager?.unregisterAudioRecordingCallback(it) }
                recorder.removeOnRoutingChangedListener(routingWatch)
                routedInputLabel = null
                silencedByAndroid = null
                releaseVoiceEffects()
                recorder.safeStop()
                recorder.safeRelease()
                if (activeRecord === recorder) {
                    activeRecord = null
                }
            }

            if (!retryWithNextSource) {
                if (captureContext.isActive) {
                    _state.update { it.copy(isListening = false) }
                }
                return
            }
        }
    }

    /** Follows Android's own word on whether this recording is silenced. Returns the callback to unregister. */
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun watchSilencing(recorder: AudioRecord): AudioManager.AudioRecordingCallback? {
        val manager = audioManager ?: return null
        val session = recorder.audioSessionId
        fun follow(configs: List<AudioRecordingConfiguration>) {
            configs.firstOrNull { it.clientAudioSessionId == session }?.let {
                silencedByAndroid = it.isClientSilenced
            }
        }
        val callback = object : AudioManager.AudioRecordingCallback() {
            override fun onRecordingConfigChanged(configs: MutableList<AudioRecordingConfiguration>) {
                follow(configs)
            }
        }
        manager.registerAudioRecordingCallback(callback, null)
        follow(manager.activeRecordingConfigurations)
        return callback
    }

    private suspend fun captureReadLoop(
        recorder: AudioRecord,
        sampleRate: Int,
    ): Boolean {
        val captureContext = currentCoroutineContext()
        val readBuffer = ShortArray(ReadBufferSize)
        var frameBuffer = FloatArray(frameSize)
        var analysisBuffer = FloatArray(frameBuffer.size)
        var frameFill = 0
        var startupReads = 0
        var startupHasAudio = false
        var hadLiveAudio = false
        var consecutiveZeroReads = 0

        while (captureContext.isActive) {
            val read = recorder.read(readBuffer, 0, readBuffer.size, AudioRecord.READ_BLOCKING)
            if (read < 0) {
                throw IllegalStateException(readErrorMessage(read))
            }
            if (read == 0) continue

            val inputLevel = AudioInputLevel.fromPcmRead(
                samples = readBuffer,
                length = read,
                previous = _state.value.inputLevel,
                sourceLabel = routedInputLabel,
                sampleRateHz = sampleRate,
            )

            val isZeroRead = inputLevel.rms < ZeroFrameRms
            if (isZeroRead) {
                consecutiveZeroReads++
            } else {
                consecutiveZeroReads = 0
                hadLiveAudio = true
            }

            startupReads++
            if (!startupHasAudio && startupReads <= StartupCheckReads) {
                if (!isZeroRead) {
                    startupHasAudio = true
                } else if (startupReads == StartupCheckReads && silencedByAndroid != true) {
                    // Zeros from a source nobody else holds: try the next source.
                    return true
                }
            }

            // Below API 29, or before Android has said anything, a long run of silent reads stands in.
            val micStolen = silencedByAndroid ?: (hadLiveAudio && consecutiveZeroReads >= StolenMicZeroReads)

            updateWhileListening {
                it.copy(
                    // The noise gate can change between the read above and this write.
                    inputLevel = inputLevel.copy(silenceThreshold = it.inputLevel.silenceThreshold),
                    micStolen = micStolen,
                    audioError = null,
                )
            }

            // A tuning change can ask for a different frame length while capture runs.
            if (frameBuffer.size != frameSize) {
                frameBuffer = FloatArray(frameSize)
                analysisBuffer = FloatArray(frameBuffer.size)
                frameFill = 0
                phaseRefiner.reset()
            }

            for (index in 0 until read) {
                frameBuffer[frameFill] = readBuffer[index] / Short.MAX_VALUE.toFloat()
                frameFill += 1
                if (frameFill == frameBuffer.size) {
                    frameBuffer.copyInto(analysisBuffer)
                    analyzeFrame(analysisBuffer, sampleRate)
                    frameBuffer.copyInto(
                        destination = frameBuffer,
                        destinationOffset = 0,
                        startIndex = AnalysisHopSize,
                        endIndex = frameBuffer.size,
                    )
                    frameFill = frameBuffer.size - AnalysisHopSize
                }
            }
        }

        return false
    }

    private fun analyzeFrame(samples: FloatArray, sampleRate: Int) {
        if (readingHold.isHolding()) {
            // Whatever the microphone hears now is partly our own sound. Start clean after it.
            phaseRefiner.reset()
            measurementSmoother.reset()
            strobe.restart()
            return
        }
        val detector = pitchDetector
        val analyzer = tuningAnalyzer
        val freeze = freezeAfterDecay

        var estimate = detector.detect(samples, sampleRate)
        if (estimate.frequencyHz != null && estimate.status == SignalStatus.Detected) {
            val coarse = estimate.frequencyHz
            val refined = phaseRefiner.refine(samples, coarse, sampleRate, AnalysisHopSize)
            if (refined > 0 && refined < detector.config.maxFrequencyHz * 2) {
                estimate = estimate.copy(frequencyHz = refined)
            }
        } else {
            phaseRefiner.reset()
        }
        val measurement = measurementSmoother.apply(analyzer.analyze(estimate))
        val measurementFrame = measurementFreeze.apply(
            estimate = estimate,
            measurement = measurement,
            enabled = freeze,
        )
        val strobeTurns = strobeTurnsFor(samples, sampleRate, estimate.frequencyHz, measurementFrame.measurement, measurementFrame.isFrozen)
        updateWhileListening {
            it.copy(
                isFrozen = measurementFrame.isFrozen,
                pitchEstimate = measurementFrame.pitchEstimate,
                measurement = measurementFrame.measurement,
                strobeTurns = strobeTurns,
            )
        }
    }

    /** Moves the strobe by this frame's phase against the target, or holds it still. */
    private fun strobeTurnsFor(
        samples: FloatArray,
        sampleRate: Int,
        heardHz: Double?,
        measurement: com.sysadmindoc.guitartuner.tuning.TuningMeasurement,
        frozen: Boolean,
    ): Double {
        val target = measurement.target
        val reading = measurement.status == TuningStatus.InTune ||
            measurement.status == TuningStatus.TuneUp ||
            measurement.status == TuningStatus.TuneDown
        if (frozen || !reading || target == null || heardHz == null || target.targetFrequencyHz <= 0.0) {
            strobe.restart()
            return strobe.turns
        }
        // A string read through its octave is compared at that octave.
        val harmonic = (heardHz / target.targetFrequencyHz).roundToInt().coerceAtLeast(1)
        return strobe.update(samples, target.targetFrequencyHz, harmonic, sampleRate, AnalysisHopSize)
    }

    @SuppressLint("MissingPermission")
    private fun buildAudioRecord(excludedSources: Set<Int> = emptySet()): AudioRecord {
        val sampleRates = listOf(PreferredSampleRate, FallbackSampleRate)
        val sources = buildList {
            if (supportsUnprocessedSource && Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                add(MediaRecorder.AudioSource.UNPROCESSED)
            }
            add(MediaRecorder.AudioSource.MIC)
            add(MediaRecorder.AudioSource.VOICE_RECOGNITION)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaRecorder.AudioSource.VOICE_PERFORMANCE)
            }
        }.filter { it !in excludedSources }

        for (sampleRate in sampleRates) {
            val minimumBuffer = AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            if (minimumBuffer == AudioRecord.ERROR || minimumBuffer == AudioRecord.ERROR_BAD_VALUE) {
                continue
            }

            val bufferBytes = maxOf(minimumBuffer, ShortFrameSize * Short.SIZE_BYTES * 2)

            for (source in sources) {
                val recorder = try {
                    AudioRecord.Builder()
                        .setAudioSource(source)
                        .setAudioFormat(
                            AudioFormat.Builder()
                                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(AudioFormat.CHANNEL_IN_MONO)
                                .build(),
                        )
                        .setBufferSizeInBytes(bufferBytes)
                        .build()
                } catch (exception: RuntimeException) {
                    Log.w(LogTag, "Source ${source.audioSourceLabel()} at $sampleRate Hz failed.", exception)
                    null
                } ?: continue

                if (recorder.state == AudioRecord.STATE_INITIALIZED) {
                    applyPreferredDevice(recorder)
                    Log.i(LogTag, "Selected source ${source.audioSourceLabel()} at $sampleRate Hz.")
                    return recorder
                }
                recorder.safeRelease()
            }
        }

        throw IllegalStateException("Could not initialize the microphone.")
    }

    /**
     * Phones shape microphone audio for calls: they level the volume, strip steady noise and
     * cancel echo. Noise suppression in particular eats a held low note. The unprocessed source
     * skips all of it, and on every other source the effects are switched off here. The handles
     * stay open until the recorder is released, so the phone can't switch them back on.
     */
    private fun switchOffVoiceProcessing(recorder: AudioRecord) {
        if (recorder.audioSource == MediaRecorder.AudioSource.UNPROCESSED) return
        val session = recorder.audioSessionId
        try {
            voiceEffects = listOfNotNull(
                if (AutomaticGainControl.isAvailable()) AutomaticGainControl.create(session) else null,
                if (NoiseSuppressor.isAvailable()) NoiseSuppressor.create(session) else null,
                if (AcousticEchoCanceler.isAvailable()) AcousticEchoCanceler.create(session) else null,
            )
            for (effect in voiceEffects) {
                effect.setEnabled(false)
            }
        } catch (exception: RuntimeException) {
            // Capture works without this, it just hears what the phone's call processing leaves.
            Log.w(LogTag, "Could not switch off voice processing.", exception)
        }
    }

    private fun releaseVoiceEffects() {
        for (effect in voiceEffects) {
            try {
                effect.release()
            } catch (_: RuntimeException) {
            }
        }
        voiceEffects = emptyList()
    }

    fun availableInputDevices(): List<InputDeviceInfo> {
        val manager = audioManager ?: return emptyList()
        val devices = manager.getDevices(AudioManager.GET_DEVICES_INPUTS).map { it.toRawInputDevice() }
        return inputDeviceChoices(devices, label = ::inputDeviceLabel, typeLabel = ::deviceTypeLabel)
    }

    private fun inputDeviceLabel(device: RawInputDevice): String {
        if (device.type == AudioDeviceInfo.TYPE_BUILTIN_MIC) {
            return context?.getString(builtInMicLabelRes(device.address)) ?: "Built-in mic"
        }
        // An external device's product name ("iRig HD 2") beats a generic type label, unless it's
        // just the phone's own model name again.
        val name = device.productName.trim()
        return if (name.isNotEmpty() && !name.equals(Build.MODEL, ignoreCase = true)) name else deviceTypeLabel(device.type)
    }

    private fun routedDeviceLabel(device: AudioDeviceInfo): String = inputDeviceLabel(device.toRawInputDevice())

    private fun AudioDeviceInfo.toRawInputDevice() = RawInputDevice(
        id = id,
        type = type,
        productName = productName?.toString().orEmpty(),
        address = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) address.orEmpty() else "",
    )

    private fun applyPreferredDevice(recorder: AudioRecord) {
        val deviceId = preferredDeviceId ?: return
        val manager = audioManager ?: return
        val device = manager.getDevices(AudioManager.GET_DEVICES_INPUTS)
            .firstOrNull { it.id == deviceId }
        if (device != null) {
            recorder.setPreferredDevice(device)
            Log.i(LogTag, "Set preferred input device: ${device.productName} (id=$deviceId)")
        }
    }

    private fun deviceTypeLabel(type: Int): String {
        val ctx = context
        return when (type) {
            AudioDeviceInfo.TYPE_BUILTIN_MIC -> ctx?.getString(R.string.device_builtin_mic) ?: "Built-in mic"
            AudioDeviceInfo.TYPE_WIRED_HEADSET -> ctx?.getString(R.string.device_wired_headset) ?: "Wired headset"
            AudioDeviceInfo.TYPE_BLUETOOTH_SCO -> ctx?.getString(R.string.device_bluetooth_sco) ?: "Bluetooth headset"
            AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> ctx?.getString(R.string.device_bluetooth_a2dp) ?: "Bluetooth A2DP"
            AudioDeviceInfo.TYPE_USB_DEVICE -> ctx?.getString(R.string.device_usb) ?: "USB device"
            AudioDeviceInfo.TYPE_USB_HEADSET -> ctx?.getString(R.string.device_usb_headset) ?: "USB headset"
            else -> ctx?.getString(R.string.device_input_generic, type) ?: "Input $type"
        }
    }

    private fun AudioRecord.safeStop() {
        try {
            if (recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                stop()
            }
        } catch (_: IllegalStateException) {
        }
    }

    private fun AudioRecord.safeRelease() {
        try {
            release()
        } catch (_: RuntimeException) {
        }
    }

    private fun readErrorMessage(errorCode: Int): String = when (errorCode) {
        AudioRecord.ERROR_DEAD_OBJECT -> "Microphone capture stopped because Android invalidated the audio recorder."
        AudioRecord.ERROR_INVALID_OPERATION -> "Microphone read failed because the audio recorder is not recording."
        AudioRecord.ERROR_BAD_VALUE -> "Microphone read failed because Android rejected the read buffer."
        AudioRecord.ERROR -> "Microphone read failed with an unknown Android AudioRecord error."
        else -> "Microphone read failed with AudioRecord code $errorCode."
    }

    /** The audio source's name for the log. The screen names the mic instead. */
    private fun Int.audioSourceLabel(): String = when (this) {
        MediaRecorder.AudioSource.VOICE_PERFORMANCE -> "VoicePerformance"
        MediaRecorder.AudioSource.VOICE_RECOGNITION -> "VoiceRecognition"
        MediaRecorder.AudioSource.MIC -> "Mic"
        MediaRecorder.AudioSource.UNPROCESSED -> "Unprocessed"
        MediaRecorder.AudioSource.DEFAULT -> "Default"
        else -> "Source$this"
    }

    private companion object {
        const val LogTag = "GuitarTunerAudio"
        const val PreferredSampleRate = 48_000
        const val FallbackSampleRate = 44_100
        const val ReadBufferSize = 1_024
        const val ZeroFrameRms = 0.0001
        const val StartupCheckReads = 44
        const val StolenMicZeroReads = 88
    }
}
