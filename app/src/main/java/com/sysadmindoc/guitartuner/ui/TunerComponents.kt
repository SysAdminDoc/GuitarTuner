package com.sysadmindoc.guitartuner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sysadmindoc.guitartuner.R
import com.sysadmindoc.guitartuner.settings.NoteNaming
import com.sysadmindoc.guitartuner.settings.StartupTuningMode
import com.sysadmindoc.guitartuner.settings.ThemeMode
import com.sysadmindoc.guitartuner.tuning.GuitarString
import com.sysadmindoc.guitartuner.tuning.GuitarTunings
import com.sysadmindoc.guitartuner.tuning.Instrument
import com.sysadmindoc.guitartuner.tuning.StringRegister
import com.sysadmindoc.guitartuner.tuning.TuningDefinition
import com.sysadmindoc.guitartuner.tuning.TuningMode
import com.sysadmindoc.guitartuner.tuning.guidedOrder

internal val PanelShape = RoundedCornerShape(8.dp)
internal val CompactButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
internal val MinTouchTarget = 48.dp
internal val PanelBorderWidth = 1.dp

@Composable
internal fun SettingsSection(
    title: String,
    helper: String,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = PanelShape,
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(PanelBorderWidth, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 15.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = helper,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            content()
        }
    }
}

@Composable
internal fun ToggleSettingRow(
    label: String,
    helper: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    val checkedState = if (checked) {
        stringResource(R.string.state_on)
    } else {
        stringResource(R.string.state_off)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = MinTouchTarget)
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .semantics {
                stateDescription = checkedState
            },
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = helper,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.semantics {
                contentDescription = label
            },
        )
    }
}

@Composable
internal fun NumericSettingRow(
    label: String,
    value: String,
    decreaseLabel: String,
    increaseLabel: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodyLarge,
        )
        OutlinedButton(
            onClick = onDecrease,
            enabled = canDecrease,
            shape = PanelShape,
            contentPadding = CompactButtonPadding,
            modifier = Modifier.defaultMinSize(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
        ) {
            Text(decreaseLabel)
        }
        Text(
            text = value,
            modifier = Modifier.widthIn(min = 72.dp),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        OutlinedButton(
            onClick = onIncrease,
            enabled = canIncrease,
            shape = PanelShape,
            contentPadding = CompactButtonPadding,
            modifier = Modifier.defaultMinSize(minWidth = MinTouchTarget, minHeight = MinTouchTarget),
        ) {
            Text(increaseLabel)
        }
    }
}

@Composable
internal fun SelectableOptionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = CompactButtonPadding,
) {
    val selectedState = if (selected) {
        stringResource(R.string.state_selected)
    } else {
        stringResource(R.string.state_not_selected)
    }
    val semanticsModifier = modifier.semantics {
        this.selected = selected
        stateDescription = selectedState
    }
    if (selected) {
        Button(
            onClick = onClick,
            modifier = semanticsModifier.defaultMinSize(minHeight = MinTouchTarget),
            shape = PanelShape,
            contentPadding = contentPadding,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            border = BorderStroke(PanelBorderWidth, MaterialTheme.colorScheme.primary),
        ) {
            Text(label, maxLines = 2, textAlign = TextAlign.Center)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            modifier = semanticsModifier.defaultMinSize(minHeight = MinTouchTarget),
            shape = PanelShape,
            contentPadding = contentPadding,
            colors = ButtonDefaults.outlinedButtonColors(
                contentColor = MaterialTheme.colorScheme.onSurface,
            ),
            border = BorderStroke(PanelBorderWidth, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Text(label, maxLines = 2, textAlign = TextAlign.Center)
        }
    }
}

@Composable
internal fun TuningChoiceButton(
    tuning: TuningDefinition,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = if (tuning.isBuiltIn) {
        tuning.localizedName()
    } else {
        stringResource(R.string.tuning_custom_suffix, tuning.name)
    }
    SelectableOptionButton(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
    )
}

@Composable
internal fun StartupModeButton(
    mode: StartupTuningMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SelectableOptionButton(
        label = mode.label(),
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
    )
}

@Composable
internal fun ThemeModeButton(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SelectableOptionButton(
        label = mode.label(),
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
    )
}

@Composable
internal fun TuningModeButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SelectableOptionButton(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
internal fun GuidedStringButton(
    string: GuitarString,
    noteNaming: NoteNaming,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val label = "${string.stringNumber} ${string.pitchLabel(noteNaming)}"
    SelectableOptionButton(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
    )
}

@Composable
internal fun PegDirectionButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    SelectableOptionButton(
        label = label,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
    )
}

@Composable
internal fun TuningChoiceGrid(
    tunings: List<TuningDefinition>,
    activeTuning: TuningDefinition,
    onTuningSelected: (TuningDefinition) -> Unit,
) {
    val groups = listOf(
        R.string.instrument_guitar to tunings.filter { it.isBuiltIn && it.instrument == Instrument.Guitar },
        R.string.instrument_bass to tunings.filter { it.isBuiltIn && it.instrument == Instrument.Bass },
        R.string.instrument_ukulele to tunings.filter { it.isBuiltIn && it.instrument == Instrument.Ukulele },
        R.string.instrument_custom to tunings.filterNot { it.isBuiltIn },
    )
    for ((titleRes, group) in groups.filter { it.second.isNotEmpty() }) {
        Text(
            text = stringResource(titleRes),
            modifier = Modifier.semantics { heading() },
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        for (row in group.chunked(2)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (tuning in row) {
                    TuningChoiceButton(
                        tuning = tuning,
                        selected = tuning.id == activeTuning.id,
                        onClick = { onTuningSelected(tuning) },
                        modifier = Modifier.weight(1f),
                    )
                }
                if (row.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
internal fun GuidedStringGrid(
    strings: List<GuitarString>,
    guidedStringNumber: Int,
    noteNaming: NoteNaming,
    onGuidedStringSelected: (Int) -> Unit,
    reversed: Boolean = false,
) {
    val ordered = if (reversed) strings.reversed() else strings
    for (row in ordered.chunked(3)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (string in row) {
                GuidedStringButton(
                    string = string,
                    noteNaming = noteNaming,
                    selected = string.stringNumber == guidedStringNumber,
                    onClick = { onGuidedStringSelected(string.stringNumber) },
                    modifier = Modifier.weight(1f),
                )
            }
            repeat(3 - row.size) {
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
internal fun StartupTuningMode.label(): String = when (this) {
    StartupTuningMode.StandardDefault -> stringResource(R.string.startup_standard)
    StartupTuningMode.LastUsed -> stringResource(R.string.startup_last)
    StartupTuningMode.Favorite -> stringResource(R.string.startup_favorite)
}

@Composable
internal fun ThemeMode.label(): String = when (this) {
    ThemeMode.System -> stringResource(R.string.theme_system)
    ThemeMode.Dark -> stringResource(R.string.theme_dark)
    ThemeMode.Light -> stringResource(R.string.theme_light)
}

@Composable
internal fun TuningMode.label(): String = when (this) {
    TuningMode.Auto -> stringResource(R.string.mode_auto)
    TuningMode.Guided -> stringResource(R.string.mode_guided)
    TuningMode.Chromatic -> stringResource(R.string.mode_chromatic)
}

/** Auto mode's strings. One that held in tune keeps a tick until listening stops or the tuning changes. */
@Composable
internal fun AutoTunedStrings(
    strings: List<GuitarString>,
    tunedStrings: Set<Int>,
    noteNaming: NoteNaming,
    modifier: Modifier = Modifier,
) {
    val resources = LocalContext.current.resources
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        strings.guidedOrder().forEach { string ->
            val tuned = string.stringNumber in tunedStrings
            @Suppress("LocalContextGetResourceValueCall")
            val description = autoStringDescription(string, tuned, noteNaming) { id, args ->
                resources.getString(id, *args)
            }
            Surface(
                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                shape = RoundedCornerShape(50),
                color = if (tuned) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                },
                contentColor = if (tuned) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
            ) {
                Text(
                    text = if (tuned) "✓ ${string.pitchLabel(noteNaming)}" else string.pitchLabel(noteNaming),
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = if (tuned) FontWeight.SemiBold else FontWeight.Normal,
                )
            }
        }
    }
}

internal fun GuitarString.pitchLabel(naming: NoteNaming): String = when (naming) {
    NoteNaming.Scientific -> scientificPitch
    NoteNaming.Solfege -> solfegePitch
}

@Composable
internal fun GuitarString.walkthroughLabel(naming: NoteNaming): String =
    "${localizedName()} (${pitchLabel(naming)})"

/** The string's name in the phone's language. Built-in "Low E" and "High E" are translated. */
internal fun GuitarString.localizedName(getString: (Int, Array<out Any>) -> String): String = when (register) {
    StringRegister.Low -> getString(R.string.string_name_low, arrayOf<Any>(noteLetter))
    StringRegister.High -> getString(R.string.string_name_high, arrayOf<Any>(noteLetter))
    StringRegister.Octave -> getString(R.string.string_name_octave, arrayOf<Any>(noteLetter))
    null -> name
}

@Composable
internal fun GuitarString.localizedName(): String = when (register) {
    StringRegister.Low -> stringResource(R.string.string_name_low, noteLetter)
    StringRegister.High -> stringResource(R.string.string_name_high, noteLetter)
    StringRegister.Octave -> stringResource(R.string.string_name_octave, noteLetter)
    null -> name
}

private val BuiltInTuningNames: Map<String, Int> = mapOf(
    GuitarTunings.StandardId to R.string.tuning_standard,
    GuitarTunings.HalfStepDownId to R.string.tuning_half_step_down,
    GuitarTunings.fullStepDown.id to R.string.tuning_full_step_down,
    GuitarTunings.doubleDropD.id to R.string.tuning_double_drop_d,
    GuitarTunings.sevenStringStandard.id to R.string.tuning_seven_string,
    GuitarTunings.twelveStringStandard.id to R.string.tuning_twelve_string,
    GuitarTunings.BassStandardId to R.string.tuning_bass_standard,
    GuitarTunings.bassFiveString.id to R.string.tuning_bass_five_string,
    GuitarTunings.bassDropD.id to R.string.tuning_bass_drop_d,
    GuitarTunings.UkuleleStandardId to R.string.tuning_ukulele_standard,
    GuitarTunings.ukuleleBaritone.id to R.string.tuning_ukulele_baritone,
)

private val OpenTuningRoots: Map<String, String> = mapOf(
    GuitarTunings.OpenGId to "G",
    GuitarTunings.openD.id to "D",
    GuitarTunings.openE.id to "E",
    GuitarTunings.openA.id to "A",
)

/**
 * A built-in tuning's name in the phone's language. Drop D, Drop C and DADGAD are the same in
 * every language, and custom tunings keep the name their owner gave them.
 */
@Composable
internal fun TuningDefinition.localizedName(): String {
    if (!isBuiltIn) return name
    val openRoot = OpenTuningRoots[id]
    if (openRoot != null) return stringResource(R.string.tuning_open, openRoot)
    val nameRes = BuiltInTuningNames[id] ?: return name
    return stringResource(nameRes)
}
