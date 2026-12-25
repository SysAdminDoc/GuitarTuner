package com.sysadmindoc.guitartuner.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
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
import com.sysadmindoc.guitartuner.ui.theme.tabularNumbers

/** Panels, buttons and option tiles. */
internal val PanelShape = RoundedCornerShape(8.dp)

/** Small labels such as the Auto mode string chips. */
internal val ChipShape = RoundedCornerShape(6.dp)
internal val CompactButtonPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
internal val MinTouchTarget = 48.dp
internal val PanelBorderWidth = 1.dp
internal val SelectedBorderWidth = 2.dp

/** Color changes on taps and selections, quick enough to feel immediate. */
internal const val StateChangeMillis = 160

/** Icons drop out of buttons past this text scale so the label keeps the room it needs. */
private const val ButtonIconMaxFontScale = 1.3f

/** The one filled button on a screen: the action the screen exists for. */
@Composable
internal fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    Button(
        onClick = onClick,
        modifier = modifier.defaultMinSize(minHeight = MinTouchTarget),
        enabled = enabled,
        shape = PanelShape,
        contentPadding = CompactButtonPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
        ),
    ) {
        ButtonLabel(text, icon)
    }
}

/**
 * Every other button. The outline uses the theme's `outline` color, which clears 3:1 against the
 * background in both themes. [destructive] turns it red for actions that remove something.
 */
@Composable
internal fun SecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    destructive: Boolean = false,
    contentDescription: String? = null,
    contentPadding: PaddingValues = CompactButtonPadding,
) {
    val accent = if (destructive) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
    val borderColor = when {
        !enabled -> MaterialTheme.colorScheme.outlineVariant
        destructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.outline
    }
    OutlinedButton(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = MinTouchTarget)
            .then(
                if (contentDescription != null) {
                    Modifier.semantics { this.contentDescription = contentDescription }
                } else {
                    Modifier
                },
            ),
        enabled = enabled,
        shape = PanelShape,
        contentPadding = contentPadding,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = accent),
        border = BorderStroke(PanelBorderWidth, borderColor),
    ) {
        ButtonLabel(text, icon, spokenElsewhere = contentDescription != null)
    }
}

@Composable
private fun RowScope.ButtonLabel(text: String, icon: ImageVector?, spokenElsewhere: Boolean = false) {
    if (icon != null && LocalDensity.current.fontScale <= ButtonIconMaxFontScale) {
        Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
    }
    Text(
        text = text,
        modifier = if (spokenElsewhere) Modifier.clearAndSetSemantics {} else Modifier,
        textAlign = TextAlign.Center,
        maxLines = 2,
    )
}

/** The title row of a full-page screen, with a back arrow that does what the system back does. */
@Composable
internal fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBack, modifier = Modifier.size(MinTouchTarget)) {
            Icon(
                imageVector = TunerIcons.Back,
                contentDescription = stringResource(R.string.action_back),
            )
        }
        Text(
            text = title,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
        )
    }
}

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
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    modifier = Modifier.semantics { heading() },
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text = helper,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            content()
        }
    }
}

/** A label over a row of option tiles, so every choice says what it controls. */
@Composable
internal fun OptionGroup(
    label: String,
    modifier: Modifier = Modifier,
    helper: String? = null,
    content: @Composable RowScope.() -> Unit,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            content = content,
        )
        if (helper != null) {
            Text(
                text = helper,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/** A short explanation under a control, such as why a button is turned off. */
@Composable
internal fun HelperText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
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
        horizontalArrangement = Arrangement.spacedBy(12.dp),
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
        // The row reads the label and state already, so the box itself stays silent.
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.clearAndSetSemantics {},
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
    helper: String? = null,
) {
    val decreaseDescription = stringResource(R.string.a11y_decrease, label)
    val increaseDescription = stringResource(R.string.a11y_increase, label)
    // The helper runs full width under the row, so the label column isn't squeezed into a
    // tall stack beside the stepper, and every stepper lines up in the same column.
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyLarge,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StepButton(
                    text = decreaseLabel,
                    description = decreaseDescription,
                    enabled = canDecrease,
                    onClick = onDecrease,
                )
                Text(
                    text = value,
                    modifier = Modifier
                        .widthIn(min = StepperValueWidth)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                    style = MaterialTheme.typography.bodyLarge.tabularNumbers,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                )
                StepButton(
                    text = increaseLabel,
                    description = increaseDescription,
                    enabled = canIncrease,
                    onClick = onIncrease,
                )
            }
        }
        if (helper != null) {
            HelperText(helper)
        }
    }
}

private val StepButtonWidth = MinTouchTarget
private val StepperValueWidth = 88.dp

@Composable
private fun StepButton(
    text: String,
    description: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    SecondaryButton(
        text = text,
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.defaultMinSize(minWidth = StepButtonWidth),
        contentDescription = description,
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
    )
}

/**
 * One choice in a group. Selected tiles fill with the accent, take a heavier border and bolder
 * text, so the choice reads without relying on color alone.
 */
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
    val colors = MaterialTheme.colorScheme
    val containerColor by animateColorAsState(
        targetValue = if (selected) colors.primaryContainer else colors.surfaceVariant,
        animationSpec = tween(StateChangeMillis),
        label = "optionContainer",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onPrimaryContainer else colors.onSurface,
        animationSpec = tween(StateChangeMillis),
        label = "optionContent",
    )
    val borderColor by animateColorAsState(
        targetValue = if (selected) colors.primary else colors.outlineVariant,
        animationSpec = tween(StateChangeMillis),
        label = "optionBorder",
    )
    Surface(
        onClick = onClick,
        modifier = modifier
            .defaultMinSize(minHeight = MinTouchTarget)
            .semantics {
                this.selected = selected
                stateDescription = selectedState
            },
        shape = PanelShape,
        color = containerColor,
        contentColor = contentColor,
        border = BorderStroke(if (selected) SelectedBorderWidth else PanelBorderWidth, borderColor),
    ) {
        Box(
            modifier = Modifier.padding(contentPadding),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 2,
                textAlign = TextAlign.Center,
            )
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
    SelectableOptionButton(
        label = tuning.localizedName(),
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
            modifier = Modifier
                .padding(top = 4.dp)
                .semantics { heading() },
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
    heardString: Int? = null,
) {
    val resources = LocalResources.current
    val colors = MaterialTheme.colorScheme
    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        strings.guidedOrder().forEach { string ->
            val tuned = string.stringNumber in tunedStrings
            val description = autoStringDescription(string, tuned, noteNaming) { id, args ->
                resources.getString(id, *args)
            }
            // The string being heard right now stands out with a heavier outline, so the player
            // can see which string the tuner locked onto before it's in tune.
            val heard = string.stringNumber == heardString
            val containerColor by animateColorAsState(
                targetValue = if (tuned) colors.primaryContainer else colors.surfaceVariant,
                animationSpec = tween(StateChangeMillis),
                label = "chipContainer",
            )
            val borderColor by animateColorAsState(
                targetValue = when {
                    tuned -> colors.primary
                    heard -> colors.onSurface
                    else -> colors.outlineVariant
                },
                animationSpec = tween(StateChangeMillis),
                label = "chipBorder",
            )
            Surface(
                modifier = Modifier.clearAndSetSemantics { contentDescription = description },
                shape = ChipShape,
                color = containerColor,
                contentColor = when {
                    tuned -> colors.onPrimaryContainer
                    heard -> colors.onSurface
                    else -> colors.onSurfaceVariant
                },
                border = BorderStroke(if (heard) SelectedBorderWidth else PanelBorderWidth, borderColor),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (tuned) {
                        Icon(
                            imageVector = TunerIcons.Check,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = colors.primary,
                        )
                    }
                    Text(
                        text = string.pitchLabel(noteNaming),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = if (tuned || heard) FontWeight.Bold else FontWeight.Medium,
                    )
                }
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
