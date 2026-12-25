package com.sysadmindoc.guitartuner.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sysadmindoc.guitartuner.R
import com.sysadmindoc.guitartuner.audio.AudioError
import com.sysadmindoc.guitartuner.audio.TunerSessionState
import com.sysadmindoc.guitartuner.tuning.TuningDefinition
import com.sysadmindoc.guitartuner.tuning.TuningMode
import com.sysadmindoc.guitartuner.tuning.TuningStatus

@Composable
internal fun TunerHeader(
    state: TunerSessionState,
    hasAudioPermission: Boolean,
    activeTuning: TuningDefinition,
    tuningMode: TuningMode,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(R.string.app_name),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
        val dotColor by animateColorAsState(
            targetValue = statusAccentColor(state, hasAudioPermission),
            animationSpec = tween(StateChangeMillis),
            label = "statusDot",
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The text beside it says the same thing, so the dot stays out of TalkBack.
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(color = dotColor, shape = RoundedCornerShape(2.dp)),
            )
            Text(
                text = statusText(state, hasAudioPermission),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Text(
            text = stringResource(
                R.string.session_summary,
                activeTuning.localizedName(),
                tuningMode.label(),
            ),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
internal fun TunerActionButtons(
    state: TunerSessionState,
    hasAudioPermission: Boolean,
    permissionPermanentlyDenied: Boolean,
    onPrimaryAction: () -> Unit,
    onFullscreen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val primaryLabel = primaryActionLabel(state, hasAudioPermission, permissionPermanentlyDenied)
    // Opening Android settings gets no mic icon, since the tap leaves the app.
    val primaryIcon = when {
        !hasAudioPermission && permissionPermanentlyDenied -> null
        state.isListening -> TunerIcons.Stop
        else -> TunerIcons.Mic
    }
    if (state.isListening) {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PrimaryButton(
                text = primaryLabel,
                onClick = onPrimaryAction,
                icon = primaryIcon,
                modifier = Modifier.weight(1f),
            )
            SecondaryButton(
                text = stringResource(R.string.action_fullscreen),
                onClick = onFullscreen,
                icon = TunerIcons.Fullscreen,
                modifier = Modifier.weight(1f),
            )
        }
    } else {
        PrimaryButton(
            text = primaryLabel,
            onClick = onPrimaryAction,
            icon = primaryIcon,
            modifier = modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun audioErrorText(error: AudioError): String = when (error) {
    AudioError.MicInitFailed -> stringResource(R.string.error_mic_init)
    AudioError.CaptureStopped -> stringResource(R.string.error_capture_stopped)
}

@Composable
private fun statusText(state: TunerSessionState, hasAudioPermission: Boolean): String = when {
    !hasAudioPermission -> stringResource(R.string.status_permission_required)
    state.audioError != null -> audioErrorText(state.audioError)
    !state.isListening -> stringResource(R.string.status_ready)
    state.isFrozen -> stringResource(R.string.status_frozen)
    state.micStolen -> stringResource(R.string.status_mic_stolen)
    state.inputLevel.isEffectivelySilent &&
        state.measurement.status == TuningStatus.WaitingForSignal ->
        stringResource(R.string.status_mic_silent)
    state.measurement.status == TuningStatus.WaitingForSignal -> stringResource(R.string.status_listening)
    state.measurement.status == TuningStatus.SignalClipping -> stringResource(R.string.status_input_clipping)
    state.measurement.status == TuningStatus.HighNoise -> stringResource(R.string.status_high_noise)
    state.measurement.status == TuningStatus.NoStringDetected -> stringResource(R.string.status_no_string_detected)
    state.measurement.status == TuningStatus.Overshoot -> stringResource(R.string.status_overshoot)
    else -> stringResource(R.string.status_detected)
}

@Composable
private fun primaryActionLabel(
    state: TunerSessionState,
    hasAudioPermission: Boolean,
    permissionPermanentlyDenied: Boolean,
): String = when {
    !hasAudioPermission && permissionPermanentlyDenied -> stringResource(R.string.action_open_settings)
    !hasAudioPermission -> stringResource(R.string.action_allow_mic)
    state.isListening -> stringResource(R.string.action_pause)
    else -> stringResource(R.string.action_start)
}

@Composable
private fun statusAccentColor(state: TunerSessionState, hasAudioPermission: Boolean) = when {
    !hasAudioPermission || state.audioError != null || state.micStolen -> MaterialTheme.colorScheme.error
    !state.isListening -> MaterialTheme.colorScheme.outline
    state.measurement.status == TuningStatus.InTune -> MaterialTheme.colorScheme.primary
    state.measurement.status == TuningStatus.Overshoot -> MaterialTheme.colorScheme.error
    state.measurement.status == TuningStatus.TuneUp ||
        state.measurement.status == TuningStatus.TuneDown ||
        state.measurement.status == TuningStatus.SignalClipping ||
        state.measurement.status == TuningStatus.HighNoise -> MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
}
