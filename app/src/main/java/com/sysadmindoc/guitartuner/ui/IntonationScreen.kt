package com.sysadmindoc.guitartuner.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sysadmindoc.guitartuner.R
import com.sysadmindoc.guitartuner.audio.TunerSessionState
import com.sysadmindoc.guitartuner.pitch.SignalStatus
import com.sysadmindoc.guitartuner.settings.NoteNaming
import com.sysadmindoc.guitartuner.tuning.GuitarString
import com.sysadmindoc.guitartuner.tuning.Intonation
import com.sysadmindoc.guitartuner.tuning.IntonationReading
import com.sysadmindoc.guitartuner.tuning.SaddleMove
import com.sysadmindoc.guitartuner.tuning.guidedOrder
import kotlin.math.abs
import kotlinx.coroutines.delay

/**
 * Walks the strings one at a time: record the 12th-fret harmonic, then the fretted 12th, and
 * say how far apart they are and which way the saddle goes.
 */
@Composable
fun IntonationScreen(
    state: TunerSessionState,
    strings: List<GuitarString>,
    noteNaming: NoteNaming,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val ordered = remember(strings) { strings.guidedOrder() }
    var index by rememberSaveable { mutableIntStateOf(0) }
    val string = ordered.getOrNull(index) ?: ordered.firstOrNull() ?: return

    var harmonicHz by remember(index) { mutableStateOf<Double?>(null) }
    var reading by remember(index) { mutableStateOf<IntonationReading?>(null) }
    var noReading by remember(index) { mutableStateOf(false) }
    var recording by remember(index) { mutableStateOf(false) }
    val heard = remember(index) { mutableListOf<Double>() }

    LaunchedEffect(state.pitchEstimate, recording) {
        val estimate = state.pitchEstimate
        val hz = estimate.frequencyHz
        if (recording && estimate.status == SignalStatus.Detected && hz != null && estimate.confidence >= MinConfidence) {
            heard += hz
        }
    }
    LaunchedEffect(recording) {
        if (!recording) return@LaunchedEffect
        delay(RecordWindowMillis)
        val hz = Intonation.median(heard)
        heard.clear()
        recording = false
        noReading = hz == null
        if (hz == null) return@LaunchedEffect
        val harmonic = harmonicHz
        if (harmonic == null) harmonicHz = hz else reading = Intonation.compare(harmonic, hz)
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                text = stringResource(R.string.intonation_title),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = stringResource(R.string.intonation_intro),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = PanelShape,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(PanelBorderWidth, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.intonation_string, string.stringNumber, string.walkthroughLabel(noteNaming)),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    val result = reading
                    Text(
                        text = when {
                            !state.isListening -> stringResource(R.string.intonation_mic_off)
                            result != null -> resultText(result)
                            harmonicHz == null -> stringResource(R.string.intonation_step_harmonic)
                            else -> stringResource(R.string.intonation_step_fretted)
                        },
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = if (result != null) FontWeight.SemiBold else FontWeight.Normal,
                    )
                    if (noReading) {
                        Text(
                            text = stringResource(R.string.intonation_no_reading),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                    if (result == null) {
                        Button(
                            onClick = { recording = true },
                            enabled = state.isListening && !recording,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = MinTouchTarget),
                            shape = PanelShape,
                        ) {
                            Text(
                                stringResource(if (recording) R.string.intonation_listening else R.string.action_record),
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                harmonicHz = null
                                reading = null
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = MinTouchTarget),
                            shape = PanelShape,
                        ) {
                            Text(stringResource(R.string.action_measure_again))
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { index -= 1 },
                            enabled = index > 0,
                            modifier = Modifier.weight(1f),
                            shape = PanelShape,
                        ) {
                            Text(stringResource(R.string.action_previous_string))
                        }
                        OutlinedButton(
                            onClick = { index += 1 },
                            enabled = index < ordered.lastIndex,
                            modifier = Modifier.weight(1f),
                            shape = PanelShape,
                        ) {
                            Text(stringResource(R.string.action_next_string))
                        }
                    }
                }
            }
            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth(),
                shape = PanelShape,
            ) {
                Text(stringResource(R.string.privacy_done))
            }
        }
    }
}

@Composable
private fun resultText(reading: IntonationReading): String {
    val cents = formatOneDecimal(abs(reading.cents))
    return when (reading.move) {
        SaddleMove.AwayFromNeck -> stringResource(R.string.intonation_result_sharp, cents)
        SaddleMove.TowardNeck -> stringResource(R.string.intonation_result_flat, cents)
        SaddleMove.None -> stringResource(R.string.intonation_result_good, formatOneDecimal(Intonation.ToleranceCents))
    }
}

/** Long enough to catch a few frames of a ringing string, short enough not to outlast it. */
private const val RecordWindowMillis = 1_200L
private const val MinConfidence = 0.8
