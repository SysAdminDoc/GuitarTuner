package com.sysadmindoc.guitartuner.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.sysadmindoc.guitartuner.R
import com.sysadmindoc.guitartuner.audio.TunerSessionState
import com.sysadmindoc.guitartuner.settings.NoteNaming
import com.sysadmindoc.guitartuner.tuning.TuningStatus
import com.sysadmindoc.guitartuner.ui.theme.tabularNumbers

@Composable
internal fun FullscreenTunerView(
    state: TunerSessionState,
    noteNaming: NoteNaming,
    onExit: () -> Unit,
) {
    BackHandler(onBack = onExit)

    val measurement = state.measurement
    val note = measurement.target?.pitchLabel(noteNaming) ?: "--"
    // The whole screen changes color with the reading, so it fades rather than flashing.
    val backgroundColor by animateColorAsState(
        targetValue = when (measurement.status) {
            TuningStatus.InTune -> MaterialTheme.colorScheme.primary
            TuningStatus.Overshoot -> MaterialTheme.colorScheme.error
            TuningStatus.TuneUp,
            TuningStatus.TuneDown,
            -> MaterialTheme.colorScheme.tertiary

            else -> MaterialTheme.colorScheme.background
        },
        animationSpec = tween(FullscreenFadeMillis),
        label = "fullscreenBackground",
    )
    val contentColor by animateColorAsState(
        targetValue = when (measurement.status) {
            TuningStatus.InTune -> MaterialTheme.colorScheme.onPrimary
            TuningStatus.Overshoot -> MaterialTheme.colorScheme.onError
            TuningStatus.TuneUp,
            TuningStatus.TuneDown,
            -> MaterialTheme.colorScheme.onTertiary

            else -> MaterialTheme.colorScheme.onBackground
        },
        animationSpec = tween(FullscreenFadeMillis),
        label = "fullscreenContent",
    )
    val directionText = when (measurement.status) {
        TuningStatus.TuneUp -> stringResource(R.string.fullscreen_tune_up)
        TuningStatus.TuneDown -> stringResource(R.string.fullscreen_tune_down)
        TuningStatus.Overshoot -> stringResource(R.string.fullscreen_overshoot)
        TuningStatus.InTune -> stringResource(R.string.fullscreen_in_tune)
        else -> stringResource(R.string.fullscreen_waiting)
    }
    val centsText = measurement.cents
        ?.takeIf { measurement.status == TuningStatus.TuneUp || measurement.status == TuningStatus.TuneDown }
        ?.let { stringResource(R.string.cents_value, formatSignedOneDecimal(it)) }
    val exitLabel = stringResource(R.string.fullscreen_exit_hint)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(onClickLabel = exitLabel, onClick = onExit),
        color = backgroundColor,
        contentColor = contentColor,
    ) {
        KeepScreenOn()
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            val density = LocalDensity.current
            val availableWidth = maxWidth - 48.dp
            val availableHeight = maxHeight - 48.dp
            // The note is the point of this screen, so it grows to the largest size that fits
            // the width (autosize) and a third of the height, read from across a room.
            val noteMaxHeightSp = with(density) { (availableHeight / 3).toSp() }
            val noteMaxSp = if (noteMaxHeightSp < NoteMaxSp) noteMaxHeightSp else NoteMaxSp
            val noteMinSp = if (noteMaxSp < NoteMinSp) noteMaxSp else NoteMinSp
            val directionMaxWidthSp = with(density) { (availableWidth / 10).toSp() }
            val directionMaxHeightSp = with(density) { (availableHeight / 8).toSp() }
            val directionCapSp = if (directionMaxWidthSp < directionMaxHeightSp) directionMaxWidthSp else directionMaxHeightSp
            val directionFontSize = if (directionCapSp < 34.sp) directionCapSp else 34.sp

            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .semantics { liveRegion = LiveRegionMode.Polite },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                BasicText(
                    text = note,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.displayLarge.merge(
                        fontWeight = FontWeight.Bold,
                        lineHeight = 1.05.em,
                        textAlign = TextAlign.Center,
                    ),
                    color = { contentColor },
                    maxLines = 1,
                    autoSize = TextAutoSize.StepBased(
                        minFontSize = noteMinSp,
                        maxFontSize = noteMaxSp,
                        stepSize = 2.sp,
                    ),
                )
                Spacer(Modifier.size(16.dp))
                Text(
                    text = directionText,
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.displayMedium,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = directionFontSize,
                    lineHeight = directionFontSize * 1.2f,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                )
                // Always laid out, so the note and direction don't jump when a reading arrives.
                Text(
                    text = centsText ?: " ",
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.titleMedium.tabularNumbers,
                    color = contentColor.copy(alpha = 0.85f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Spacer(Modifier.size(18.dp))
                Text(
                    text = exitLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = contentColor.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

private const val FullscreenFadeMillis = 220
private val NoteMaxSp = 240.sp
private val NoteMinSp = 40.sp

@Composable
internal fun KeepScreenOn() {
    val view = LocalView.current
    DisposableEffect(Unit) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
}
