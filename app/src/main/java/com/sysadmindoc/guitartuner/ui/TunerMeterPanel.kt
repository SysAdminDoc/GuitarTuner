package com.sysadmindoc.guitartuner.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sysadmindoc.guitartuner.R
import com.sysadmindoc.guitartuner.audio.TunerSessionState
import com.sysadmindoc.guitartuner.settings.MeterStyle
import com.sysadmindoc.guitartuner.settings.NoteNaming
import com.sysadmindoc.guitartuner.settings.PegTurnDirection
import com.sysadmindoc.guitartuner.tuning.GuitarString
import com.sysadmindoc.guitartuner.tuning.TuningDefinition
import com.sysadmindoc.guitartuner.tuning.TuningMeasurement
import com.sysadmindoc.guitartuner.tuning.TuningMode
import com.sysadmindoc.guitartuner.tuning.TuningStatus
import com.sysadmindoc.guitartuner.tuning.WholeGuitarShiftTracker
import kotlin.math.log2

@Composable
internal fun TunerMeterPanel(
    state: TunerSessionState,
    hasAudioPermission: Boolean,
    permissionPermanentlyDenied: Boolean,
    activeTuning: TuningDefinition,
    tuningMode: TuningMode,
    guidedStringNumber: Int,
    pegTurnDirections: Map<Int, PegTurnDirection>,
    noteNaming: NoteNaming,
    meterStyle: MeterStyle = MeterStyle.Normal,
    tunedStrings: Set<Int> = emptySet(),
    centsTolerance: Double = DefaultZoneCents,
    onShowPrivacy: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val guidedTarget = if (tuningMode == TuningMode.Guided) {
        activeTuning.strings.firstOrNull { it.stringNumber == guidedStringNumber }
    } else {
        null
    }
    val shiftTracker = remember(activeTuning.id, tuningMode) { WholeGuitarShiftTracker() }
    var wholeShift by remember(activeTuning.id, tuningMode) { mutableStateOf<Int?>(null) }
    LaunchedEffect(state.measurement, state.isListening, shiftTracker) {
        if (!state.isListening) {
            shiftTracker.reset()
            wholeShift = null
            return@LaunchedEffect
        }
        val (stringNumber, cents) = shiftReading(state.measurement, guidedTarget) ?: return@LaunchedEffect
        wholeShift = shiftTracker.offer(stringNumber, cents)
    }
    Surface(
        modifier = modifier,
        shape = PanelShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(PanelBorderWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            TargetString(
                state = state,
                guidedTarget = guidedTarget,
                activeTuning = activeTuning,
                tuningMode = tuningMode,
                noteNaming = noteNaming,
            )
            if (tuningMode == TuningMode.Auto) {
                AutoTunedStrings(
                    strings = activeTuning.strings,
                    tunedStrings = tunedStrings,
                    noteNaming = noteNaming,
                    modifier = Modifier.fillMaxWidth(),
                    heardString = state.measurement.target?.stringNumber,
                )
            }
            when (meterStyle) {
                MeterStyle.Normal -> CentsMeter(state, noteNaming, centsTolerance)
                MeterStyle.Strobe -> StrobeMeter(state, noteNaming)
            }
            PitchHistoryTimeline(state, centsTolerance)
            FrequencyReadout(
                state = state,
                hasAudioPermission = hasAudioPermission,
                permissionPermanentlyDenied = permissionPermanentlyDenied,
                pegTurnDirections = pegTurnDirections,
                guidedTarget = guidedTarget,
                noteNaming = noteNaming,
                wholeShiftSemitones = wholeShift,
            )
            TrustSignal(onClick = onShowPrivacy)
        }
    }
}

@Composable
private fun TargetString(
    state: TunerSessionState,
    guidedTarget: GuitarString?,
    activeTuning: TuningDefinition,
    tuningMode: TuningMode,
    noteNaming: NoteNaming,
) {
    val measurement = state.measurement
    val target = measurement.target ?: guidedTarget
    val displayPitch = target?.pitchLabel(noteNaming)
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Text(
            text = tuningMode.label(),
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
        // The placeholder dims so a heard note is the only bright thing in the panel.
        val noteColor by animateColorAsState(
            targetValue = if (displayPitch == null) {
                MaterialTheme.colorScheme.outline
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            animationSpec = tween(StateChangeMillis),
            label = "noteColor",
        )
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val density = LocalDensity.current
            val noteMaxSp = with(density) { (maxWidth / 3).toSp() }
            val noteFontSize = if (noteMaxSp < 92.sp) noteMaxSp else 92.sp
            Text(
                text = displayPitch ?: stringResource(R.string.target_auto_detect_short),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.displayLarge,
                color = noteColor,
                fontWeight = FontWeight.Bold,
                fontSize = noteFontSize,
                lineHeight = noteFontSize * 1.05f,
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
        Text(
            text = when {
                measurement.target != null && measurement.target.centsOffset != 0.0 -> stringResource(
                    R.string.target_detected_summary_offset,
                    measurement.target.stringNumber,
                    measurement.target.localizedName(),
                    formatOneDecimal(measurement.target.targetFrequencyHz),
                    formatSignedOneDecimal(measurement.target.centsOffset),
                )
                measurement.target != null -> stringResource(
                    R.string.target_detected_summary,
                    measurement.target.stringNumber,
                    measurement.target.localizedName(),
                    formatOneDecimal(measurement.target.frequencyHz),
                )
                guidedTarget != null -> stringResource(
                    R.string.target_guided_prompt,
                    guidedTarget.stringNumber,
                    guidedTarget.pitchLabel(noteNaming),
                )
                else -> activeTuning.localizedName()
            },
            modifier = Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CentsMeter(state: TunerSessionState, noteNaming: NoteNaming, centsTolerance: Double) {
    val cents = state.measurement.cents
    val boundedCents = (cents ?: 0.0).coerceIn(-50.0, 50.0)
    val resources = androidx.compose.ui.platform.LocalResources.current
    val accessibility = tuningMeterAccessibility(
        measurement = state.measurement,
        getString = { resId, args ->
            if (args.isEmpty()) resources.getString(resId) else resources.getString(resId, *args)
        },
        noteNaming = noteNaming,
    )
    val inTune = state.measurement.status == TuningStatus.InTune
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val centerColor = MaterialTheme.colorScheme.primary
    val tickColor = MaterialTheme.colorScheme.onSurfaceVariant
    // The needle glides between readings instead of jumping 23 times a second, and fades out
    // when there's nothing to point at so it never rests on "in tune" by accident.
    val markerFraction by animateFloatAsState(
        targetValue = (boundedCents / 50.0).toFloat(),
        animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        label = "meterNeedle",
    )
    val markerAlpha by animateFloatAsState(
        targetValue = if (cents == null) 0f else 1f,
        animationSpec = tween(StateChangeMillis),
        label = "meterNeedleAlpha",
    )
    val markerColor by animateColorAsState(
        targetValue = statusColor(state.measurement.status),
        animationSpec = tween(StateChangeMillis),
        label = "meterNeedleColor",
    )
    val zoneAlpha by animateFloatAsState(
        targetValue = if (inTune) 0.30f else 0.12f,
        animationSpec = tween(StateChangeMillis),
        label = "meterZone",
    )
    val zoneHalfFraction = (centsTolerance.coerceIn(1.0, 50.0) / 50.0).toFloat()

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                .semantics {
                    contentDescription = accessibility.contentDescription
                    stateDescription = accessibility.stateDescription
                    progressBarRangeInfo = ProgressBarRangeInfo(accessibility.progressCents, -50f..50f)
                    liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val y = size.height / 2f
                val left = 16.dp.toPx()
                val right = size.width - 16.dp.toPx()
                val centerX = size.width / 2f
                val halfWidth = (right - left) / 2f
                // The in-tune zone is as wide as the cents tolerance, so you can see the target.
                val zoneHalf = zoneHalfFraction * halfWidth
                drawRoundRect(
                    color = centerColor.copy(alpha = zoneAlpha),
                    topLeft = Offset(centerX - zoneHalf, y - 34.dp.toPx()),
                    size = Size(zoneHalf * 2f, 68.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
                drawLine(
                    color = trackColor,
                    start = Offset(left, y),
                    end = Offset(right, y),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                for (tick in -50..50 step 5) {
                    if (tick == 0) continue
                    val fraction = (tick + 50) / 100f
                    val x = left + fraction * (right - left)
                    val isMajor = tick % 10 == 0
                    val tickHeight = if (isMajor) 26.dp.toPx() else 14.dp.toPx()
                    drawLine(
                        color = tickColor.copy(alpha = if (isMajor) 0.6f else 0.32f),
                        start = Offset(x, y - tickHeight / 2f),
                        end = Offset(x, y + tickHeight / 2f),
                        strokeWidth = if (isMajor) 2.dp.toPx() else 1.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
                drawLine(
                    color = centerColor,
                    start = Offset(centerX, y - 38.dp.toPx()),
                    end = Offset(centerX, y + 38.dp.toPx()),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                if (markerAlpha > 0f) {
                    val markerX = centerX + markerFraction * halfWidth
                    drawLine(
                        color = markerColor.copy(alpha = markerColor.alpha * markerAlpha),
                        start = Offset(markerX, y - 31.dp.toPx()),
                        end = Offset(markerX, y + 31.dp.toPx()),
                        strokeWidth = 7.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            }
        }
        MeterScaleLabels()
    }
}

/** Flat and sharp stay neutral, so green on the meter only ever means in tune. */
@Composable
private fun MeterScaleLabels() {
    // Three equal cells keep "In tune" under the center line whatever the side labels' widths.
    Row(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.meter_flat),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Start,
        )
        Text(
            text = stringResource(R.string.meter_in_tune),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.meter_sharp),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun StrobeMeter(state: TunerSessionState, noteNaming: NoteNaming) {
    val hasDetection = state.measurement.status == TuningStatus.InTune ||
        state.measurement.status == TuningStatus.TuneUp ||
        state.measurement.status == TuningStatus.TuneDown

    // The stripes follow the signal's measured phase, eased toward each new frame so the
    // 23 frames a second the capture gives still move smoothly.
    val measuredTurns = rememberUpdatedState(state.strobeTurns)
    val shownTurns = remember { mutableDoubleStateOf(state.strobeTurns) }
    val bandColor by animateColorAsState(
        targetValue = statusColor(state.measurement.status),
        animationSpec = tween(StateChangeMillis),
        label = "strobeBands",
    )

    LaunchedEffect(hasDetection) {
        if (!hasDetection) return@LaunchedEffect
        while (true) {
            withFrameNanos {
                shownTurns.doubleValue += (measuredTurns.value - shownTurns.doubleValue) * StrobeEasing
            }
        }
    }

    val resources = androidx.compose.ui.platform.LocalResources.current
    val accessibility = tuningMeterAccessibility(
        measurement = state.measurement,
        getString = { resId, args ->
            if (args.isEmpty()) resources.getString(resId) else resources.getString(resId, *args)
        },
        noteNaming = noteNaming,
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(104.dp)
                // The bands are drawn past both ends so they scroll in smoothly. The clip keeps
                // them inside the meter instead of running over the panel's border.
                .clip(ChipShape)
                .semantics {
                    contentDescription = accessibility.contentDescription
                    stateDescription = accessibility.stateDescription
                    progressBarRangeInfo = ProgressBarRangeInfo(accessibility.progressCents, -50f..50f)
                    liveRegion = androidx.compose.ui.semantics.LiveRegionMode.Polite
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val bandWidth = 24.dp.toPx()
                val numBands = (size.width / bandWidth).toInt() + 2
                val fraction = ((shownTurns.doubleValue % 1.0) + 1.0) % 1.0
                val phaseOffset = fraction.toFloat() * bandWidth
                for (i in -1..numBands) {
                    val x = i * bandWidth + phaseOffset
                    val brightness = (kotlin.math.cos(
                        2.0 * Math.PI * (x / bandWidth),
                    ).toFloat() + 1f) / 2f
                    drawRect(
                        color = bandColor.copy(alpha = brightness * 0.7f),
                        topLeft = Offset(x, 0f),
                        size = Size(bandWidth / 2f, size.height),
                    )
                }
            }
        }
        MeterScaleLabels()
    }
}

private const val StrobeEasing = 0.35

@Composable
private fun PitchHistoryTimeline(state: TunerSessionState, centsTolerance: Double) {
    val buffer = remember { FloatArray(HistoryMaxSamples) }
    val head = remember { mutableIntStateOf(0) }
    val count = remember { mutableIntStateOf(0) }
    val cents = state.measurement.cents
    val hasDetection = state.measurement.status == TuningStatus.InTune ||
        state.measurement.status == TuningStatus.TuneUp ||
        state.measurement.status == TuningStatus.TuneDown ||
        state.measurement.status == TuningStatus.Overshoot

    LaunchedEffect(cents, hasDetection) {
        if (hasDetection && cents != null) {
            val writeIndex = (head.intValue + count.intValue) % HistoryMaxSamples
            buffer[writeIndex] = cents.coerceIn(-50.0, 50.0).toFloat()
            if (count.intValue < HistoryMaxSamples) {
                count.intValue++
            } else {
                head.intValue = (head.intValue + 1) % HistoryMaxSamples
            }
        }
    }

    LaunchedEffect(state.isListening) {
        if (!state.isListening) {
            head.intValue = 0
            count.intValue = 0
        }
    }

    if (count.intValue < 2) return

    val lineColor = MaterialTheme.colorScheme.primary
    val zeroColor = MaterialTheme.colorScheme.outlineVariant
    val zoneColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)
    val zoneFraction = (centsTolerance.coerceIn(1.0, 50.0) / 50.0).toFloat()

    val lastIndex = (head.intValue + count.intValue - 1) % HistoryMaxSamples
    val lastCents = buffer[lastIndex]
    val trendDescription = stringResource(
        when {
            kotlin.math.abs(lastCents) <= 5f -> R.string.a11y_in_tune
            lastCents < 0f -> R.string.a11y_pitch_flat
            else -> R.string.a11y_pitch_sharp
        },
    )

    val currentHead = head.intValue
    val currentCount = count.intValue

    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .semantics {
                contentDescription = trendDescription
            },
    ) {
        val pad = 8.dp.toPx()
        val left = pad
        val right = size.width - pad
        val top = 2.dp.toPx()
        val bottom = size.height - 2.dp.toPx()
        val centerY = (top + bottom) / 2f
        val width = right - left
        val height = bottom - top

        val zoneHalf = zoneFraction * (height / 2f)
        drawRect(
            color = zoneColor,
            topLeft = Offset(left, centerY - zoneHalf),
            size = Size(width, zoneHalf * 2f),
        )
        drawLine(
            color = zeroColor,
            start = Offset(left, centerY),
            end = Offset(right, centerY),
            strokeWidth = 1.dp.toPx(),
        )

        val path = Path()
        for (i in 0 until currentCount) {
            val bufferIndex = (currentHead + i) % HistoryMaxSamples
            val x = left + (i.toFloat() / (HistoryMaxSamples - 1)) * width
            val y = centerY - (buffer[bufferIndex] / 50f) * (height / 2f)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
        )
    }
}

private const val HistoryMaxSamples = 120

/** The in-tune zone's half width when no tolerance is passed in, the app's default. */
private const val DefaultZoneCents = 5.0

/** Which string a reading belongs to and how many cents it sits from that string's target. */
private fun shiftReading(measurement: TuningMeasurement, guidedTarget: GuitarString?): Pair<Int, Double>? {
    val frequency = measurement.frequencyHz?.takeIf { it > 0.0 } ?: return null
    val target = measurement.target
    return when {
        // Guided mode knows which string is meant even when the pitch is too far off to read.
        guidedTarget != null -> guidedTarget.stringNumber to 1200.0 * log2(frequency / guidedTarget.targetFrequencyHz)
        target != null && target.stringNumber > 0 && measurement.cents != null -> target.stringNumber to measurement.cents
        else -> null
    }
}
