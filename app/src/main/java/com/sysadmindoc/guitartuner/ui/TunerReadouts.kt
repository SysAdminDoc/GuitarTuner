package com.sysadmindoc.guitartuner.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sysadmindoc.guitartuner.R
import com.sysadmindoc.guitartuner.audio.AudioError
import com.sysadmindoc.guitartuner.audio.TunerSessionState
import com.sysadmindoc.guitartuner.settings.NoteNaming
import com.sysadmindoc.guitartuner.settings.PegTurnDirection
import com.sysadmindoc.guitartuner.settings.opposite
import com.sysadmindoc.guitartuner.tuning.GuitarString
import com.sysadmindoc.guitartuner.tuning.TuningDirection
import com.sysadmindoc.guitartuner.tuning.TuningStatus
import com.sysadmindoc.guitartuner.ui.theme.tabularNumbers
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
internal fun FrequencyReadout(
    state: TunerSessionState,
    hasAudioPermission: Boolean,
    permissionPermanentlyDenied: Boolean,
    pegTurnDirections: Map<Int, PegTurnDirection>,
    guidedTarget: GuitarString?,
    noteNaming: NoteNaming,
    wholeShiftSemitones: Int? = null,
) {
    val measurement = state.measurement
    val pitchResult = state.pitchResult
    val cents = pitchResult.centsOffset
    val frequency = pitchResult.frequencyHz
    val confidence = pitchResult.confidence
    val inputLevel = state.inputLevel

    // A low string that keeps making sound without giving a reading usually comes through as
    // its 12th-fret harmonic, which the analyzer folds back onto the string.
    val status = measurement.status
    val searchingLowString = state.isListening &&
        guidedTarget != null &&
        guidedTarget.frequencyHz < HarmonicHintMaxHz &&
        status !in ReadingStatuses
    var heardWithoutReading by remember(guidedTarget?.stringNumber) { mutableStateOf(false) }
    var searchedLongEnough by remember(guidedTarget?.stringNumber) { mutableStateOf(false) }
    LaunchedEffect(status, searchingLowString) {
        if (searchingLowString && (status == TuningStatus.NoStringDetected || status == TuningStatus.HighNoise)) {
            heardWithoutReading = true
        }
    }
    LaunchedEffect(searchingLowString, guidedTarget?.stringNumber) {
        searchedLongEnough = false
        if (!searchingLowString) {
            heardWithoutReading = false
            return@LaunchedEffect
        }
        delay(HarmonicHintDelayMillis)
        searchedLongEnough = true
    }

    val guidanceColor by animateColorAsState(
        targetValue = if (state.audioError != null) {
            MaterialTheme.colorScheme.error
        } else {
            statusColor(measurement.status)
        },
        animationSpec = tween(StateChangeMillis),
        label = "guidanceColor",
    )
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val guidance = guidanceLabel(
            state = state,
            hasAudioPermission = hasAudioPermission,
            permissionPermanentlyDenied = permissionPermanentlyDenied,
            turnDirection = measurement.turnDirection(pegTurnDirections),
            guidedTarget = guidedTarget,
            noteNaming = noteNaming,
            suggestHarmonic = searchingLowString && heardWithoutReading && searchedLongEnough,
            wholeShiftSemitones = wholeShiftSemitones,
        )
        Text(
            text = guidance.text,
            modifier = Modifier.fillMaxWidth(),
            style = if (guidance.isDirection) {
                MaterialTheme.typography.headlineSmall
            } else {
                MaterialTheme.typography.titleMedium
            },
            fontWeight = FontWeight.SemiBold,
            color = guidanceColor,
            textAlign = TextAlign.Center,
        )
        ReadoutMetrics(
            frequency = frequency,
            cents = cents,
            confidence = confidence,
            isListening = state.isListening,
            inputRms = inputLevel.rms,
        )
        InputLevelStrip(
            rms = inputLevel.rms,
            peak = inputLevel.peak,
            isListening = state.isListening,
        )
        if (state.isListening) {
            val sourceText = if (inputLevel.sourceLabel != null && inputLevel.sampleRateHz != null) {
                stringResource(
                    R.string.input_source_value,
                    inputLevel.sourceLabel,
                    formatKilohertz(inputLevel.sampleRateHz),
                )
            } else {
                " "
            }
            Text(
                text = sourceText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ReadoutMetrics(
    frequency: Double?,
    cents: Double?,
    confidence: Double,
    isListening: Boolean,
    inputRms: Double,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        ReadoutMetric(
            label = stringResource(R.string.metric_frequency),
            value = frequency?.let { stringResource(R.string.frequency_value, formatOneDecimal(it)) }
                ?: stringResource(R.string.frequency_placeholder),
            modifier = Modifier.weight(1f),
        )
        // The label already says cents, so the value is the bare number and stays on one line.
        ReadoutMetric(
            label = stringResource(R.string.metric_cents),
            value = cents?.let { formatSignedOneDecimal(it) } ?: stringResource(R.string.value_placeholder),
            modifier = Modifier.weight(1f),
        )
        ReadoutMetric(
            label = stringResource(R.string.metric_confidence),
            value = frequency?.let { formatPercent(confidence) } ?: stringResource(R.string.value_placeholder),
            modifier = Modifier.weight(1f),
        )
        ReadoutMetric(
            label = stringResource(R.string.metric_input),
            value = if (isListening) {
                formatLevelPercent(inputRms)
            } else {
                stringResource(R.string.value_placeholder)
            },
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ReadoutMetric(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.tabularNumbers,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun InputLevelStrip(
    rms: Double,
    peak: Double,
    isListening: Boolean,
) {
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val rmsColor = MaterialTheme.colorScheme.primary
    val peakColor = MaterialTheme.colorScheme.tertiary
    val inputDescription = stringResource(R.string.metric_input)
    // Whole percents only: the raw level changes on every audio frame, and passing it straight to
    // semantics floods accessibility services with change events even in a silent room.
    val rmsPercent = wholePercent(rms)
    val inputState = if (isListening) {
        stringResource(R.string.input_level_value, "$rmsPercent%", "${wholePercent(peak)}%")
    } else {
        stringResource(R.string.input_level_placeholder)
    }
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .semantics {
                contentDescription = inputDescription
                stateDescription = inputState
                progressBarRangeInfo = ProgressBarRangeInfo(rmsPercent / 100f, 0f..1f)
            },
    ) {
        val trackHeight = 4.dp.toPx()
        val y = (size.height - trackHeight) / 2f
        val radius = CornerRadius(trackHeight / 2f)
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, y),
            size = Size(size.width, trackHeight),
            cornerRadius = radius,
        )
        if (isListening) {
            drawRoundRect(
                color = rmsColor,
                topLeft = Offset(0f, y),
                size = Size(size.width * rms.coerceIn(0.0, 1.0).toFloat(), trackHeight),
                cornerRadius = radius,
            )
            drawRect(
                color = peakColor,
                topLeft = Offset(size.width * peak.coerceIn(0.0, 1.0).toFloat(), 0f),
                size = Size(3.dp.toPx(), size.height),
            )
        }
    }
}

/** "Audio stays on this device", and the way into the privacy page. */
@Composable
internal fun TrustSignal(onClick: () -> Unit = {}) {
    val detailsLabel = stringResource(R.string.action_privacy)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = PanelShape,
        color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        border = BorderStroke(PanelBorderWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier
                .clickable(onClickLabel = detailsLabel, role = Role.Button, onClick = onClick)
                .defaultMinSize(minHeight = MinTouchTarget)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = TunerIcons.Shield,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = stringResource(R.string.privacy_inline_note),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = stringResource(R.string.action_privacy_short),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            Icon(
                imageVector = TunerIcons.ChevronRight,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
        }
    }
}

@Composable
internal fun statusColor(status: TuningStatus): Color = when (status) {
    TuningStatus.InTune -> MaterialTheme.colorScheme.primary
    TuningStatus.TuneUp,
    TuningStatus.TuneDown,
    TuningStatus.SignalClipping,
    TuningStatus.HighNoise,
    -> MaterialTheme.colorScheme.tertiary

    TuningStatus.Overshoot -> MaterialTheme.colorScheme.error
    else -> MaterialTheme.colorScheme.onSurfaceVariant
}

@Composable
private fun guidanceLabel(
    state: TunerSessionState,
    hasAudioPermission: Boolean,
    permissionPermanentlyDenied: Boolean,
    turnDirection: PegTurnDirection?,
    guidedTarget: GuitarString?,
    noteNaming: NoteNaming,
    suggestHarmonic: Boolean = false,
    wholeShiftSemitones: Int? = null,
): Guidance {
    if (!hasAudioPermission && permissionPermanentlyDenied) return Guidance.hint(stringResource(R.string.guidance_open_settings))
    if (!hasAudioPermission) return Guidance.hint(stringResource(R.string.guidance_allow_mic))
    when (state.audioError) {
        AudioError.MicInitFailed -> return Guidance.hint(stringResource(R.string.error_mic_init))
        AudioError.CaptureStopped -> return Guidance.hint(stringResource(R.string.error_capture_stopped))
        null -> Unit
    }
    if (!state.isListening) return Guidance.hint(stringResource(R.string.guidance_start_listening))
    if (state.micStolen) {
        return Guidance.hint(stringResource(R.string.guidance_mic_stolen))
    }
    if (
        state.inputLevel.isEffectivelySilent &&
        state.measurement.status == TuningStatus.WaitingForSignal
    ) {
        return Guidance.hint(stringResource(R.string.guidance_check_mic_input))
    }
    if (suggestHarmonic) return Guidance.hint(stringResource(R.string.guidance_try_harmonic))
    if (wholeShiftSemitones != null && state.measurement.status in ShiftHintStatuses) {
        val size = kotlin.math.abs(wholeShiftSemitones)
        return Guidance.hint(
            when {
                wholeShiftSemitones < 0 && size == 1 -> stringResource(R.string.guidance_shift_low_one)
                wholeShiftSemitones < 0 -> stringResource(R.string.guidance_shift_low_many, size)
                size == 1 -> stringResource(R.string.guidance_shift_high_one)
                else -> stringResource(R.string.guidance_shift_high_many, size)
            },
        )
    }

    val status = state.measurement.status
    val base = when (status) {
        TuningStatus.WaitingForSignal -> guidedTarget?.let {
            stringResource(R.string.guidance_strum_guided, it.walkthroughLabel(noteNaming))
        } ?: stringResource(R.string.guidance_strum_open_string)
        TuningStatus.SignalClipping -> stringResource(R.string.guidance_play_softer)
        TuningStatus.HighNoise -> stringResource(R.string.guidance_reduce_noise)
        TuningStatus.NoStringDetected -> stringResource(R.string.guidance_try_one_string)
        TuningStatus.TuneUp -> stringResource(R.string.guidance_tune_up)
        TuningStatus.TuneDown -> stringResource(R.string.guidance_tune_down)
        TuningStatus.InTune -> stringResource(R.string.guidance_in_tune)
        TuningStatus.Overshoot -> stringResource(R.string.guidance_overshoot)
    }
    val text = if (
        turnDirection == null ||
        status != TuningStatus.TuneUp && status != TuningStatus.TuneDown && status != TuningStatus.Overshoot
    ) {
        base
    } else {
        val turnLabel = when (turnDirection) {
            PegTurnDirection.Left -> stringResource(R.string.turn_left)
            PegTurnDirection.Right -> stringResource(R.string.turn_right)
        }
        stringResource(R.string.guidance_with_turn, base, turnLabel)
    }
    return Guidance(text, isDirection = status in DirectionStatuses)
}

/**
 * What the tuner tells the player. Directions (tune up, tune down, in tune, stop) are a few words
 * and get headline size; hints are full sentences, so they use a smaller style and stay on two
 * lines instead of pushing the privacy row and readings down the screen.
 */
private class Guidance(val text: String, val isDirection: Boolean) {
    companion object {
        fun hint(text: String) = Guidance(text, isDirection = false)
    }
}

private val DirectionStatuses = setOf(
    TuningStatus.TuneUp,
    TuningStatus.TuneDown,
    TuningStatus.InTune,
    TuningStatus.Overshoot,
)

private fun com.sysadmindoc.guitartuner.tuning.TuningMeasurement.turnDirection(
    pegTurnDirections: Map<Int, PegTurnDirection>,
): PegTurnDirection? {
    val tuneUpDirection = target?.let { pegTurnDirections[it.stringNumber] } ?: return null
    return when (direction) {
        TuningDirection.TuneUp -> tuneUpDirection
        TuningDirection.TuneDown -> tuneUpDirection.opposite()
        TuningDirection.InTune,
        null,
        -> null
    }
}

internal fun formatOneDecimal(value: Double): String =
    String.format(Locale.US, "%.1f", value)

/** Signed with a real minus sign, which lines up with the plus sign in tabular figures. */
internal fun formatSignedOneDecimal(value: Double): String =
    String.format(Locale.US, "%+.1f", value).replace("-", MinusSign)

internal fun formatA4Hz(value: Double): String =
    if (value == kotlin.math.floor(value)) String.format(Locale.US, "%.0f Hz", value)
    else String.format(Locale.US, "%.1f Hz", value)

/** A4 moved by [tenths] tenths of a hertz, kept on the 0.1 Hz grid and within 400 to 480 Hz. */
internal fun stepA4Hz(current: Double, tenths: Int): Double =
    ((kotlin.math.round(current * 10.0) + tenths) / 10.0).coerceIn(400.0, 480.0)

/** How far an A4 setting sits from 440 Hz, in cents. */
internal fun centsFrom440(a4Hz: Double): Double =
    1200.0 * kotlin.math.ln(a4Hz / 440.0) / kotlin.math.ln(2.0)

/** 48000 reads "48", 44100 reads "44.1". */
internal fun formatKilohertz(hz: Int): String =
    if (hz % 1000 == 0) (hz / 1000).toString() else formatOneDecimal(hz / 1000.0)

internal fun formatWholeNumber(value: Double): String =
    String.format(Locale.US, "%.0f", value)

internal fun formatFourDecimals(value: Double): String =
    String.format(Locale.US, "%.4f", value)

internal fun formatPercent(value: Double): String =
    String.format(Locale.US, "%.0f%%", value.coerceIn(0.0, 1.0) * 100.0)

internal fun formatLevelPercent(value: Double): String =
    String.format(Locale.US, "%.1f%%", value.coerceIn(0.0, 1.0) * 100.0)

private fun wholePercent(value: Double): Int = kotlin.math.round(value.coerceIn(0.0, 1.0) * 100.0).toInt()

private val ReadingStatuses = setOf(
    TuningStatus.TuneUp,
    TuningStatus.TuneDown,
    TuningStatus.InTune,
    TuningStatus.Overshoot,
)

/** Readings where a whole-guitar shift explains more than "tune up" or "tune down" does. */
private val ShiftHintStatuses = setOf(
    TuningStatus.TuneUp,
    TuningStatus.TuneDown,
    TuningStatus.NoStringDetected,
    TuningStatus.Overshoot,
)

/** Strings below this (low E and lower) get the 12th-fret harmonic hint. */
private const val HarmonicHintMaxHz = 100.0
private const val HarmonicHintDelayMillis = 5_000L
