package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** A square checkbox with its text. The whole row can be clicked. */
@Composable
fun AppCheckbox(
    text: String,
    isChecked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val colors = AppTheme.colors
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .toggleable(
                value = isChecked,
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            )
            .defaultMinSize(minHeight = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fill = when {
            !isChecked -> colors.well
            enabled -> scheme.primaryContainer
            else -> scheme.outlineVariant
        }
        Box(
            modifier = Modifier
                .size(16.dp)
                .focusRing(isFocused, colors.focusRing)
                .background(fill)
                .border(1.dp, if (enabled) colors.frame else scheme.outlineVariant),
            contentAlignment = Alignment.Center,
        ) {
            if (isChecked) {
                Icon(AppIcons.Check, null, Modifier.size(14.dp), tint = if (enabled) colors.onAccent else scheme.onSurfaceVariant)
            }
        }
        ChoiceText(text, enabled)
    }
}

/** A round choice with its text, for picking one of several. The whole row can be clicked. */
@Composable
fun AppRadioButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    Row(
        modifier = modifier
            .selectable(
                selected = isSelected,
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .focusRing(isFocused, AppTheme.colors.focusRing)
            .defaultMinSize(minHeight = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioMark(isSelected, enabled)
        ChoiceText(text, enabled)
    }
}

/**
 * A framed round choice with a title and an explanation. The area above [content] can be clicked.
 *
 * @param isHighlighted Whether the frame is thick and teal while the choice is selected.
 * @param labels Labels beside the title.
 * @param content Controls that belong to the choice, or null.
 */
@Composable
fun AppChoiceCard(
    title: String,
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isHighlighted: Boolean = false,
    labels: @Composable () -> Unit = {},
    content: @Composable (() -> Unit)? = null,
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val scheme = MaterialTheme.colorScheme
    val colors = AppTheme.colors
    val frame = when {
        isSelected && isHighlighted -> BorderStroke(2.dp, scheme.primary)
        enabled -> BorderStroke(1.dp, colors.frame)
        else -> BorderStroke(1.dp, scheme.outlineVariant)
    }
    Surface(
        modifier = modifier.fillMaxWidth().focusRing(isFocused, colors.focusRing),
        color = if (isSelected || !enabled) scheme.surfaceContainerLow else colors.panel,
        border = frame,
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = isSelected,
                        interactionSource = interactions,
                        indication = null,
                        enabled = enabled,
                        role = Role.RadioButton,
                        onClick = onClick,
                    )
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                RadioMark(isSelected, enabled)
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.extraSmall)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = title,
                            color = scheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        labels()
                    }
                    Text(text, color = scheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
                }
            }
            if (content != null) {
                Box(Modifier.padding(start = 52.dp, end = 16.dp, bottom = 16.dp)) { content() }
            }
        }
    }
}

/** A small framed round choice with one line, for picking one of many. */
@Composable
fun AppChoiceTile(
    title: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    labels: @Composable () -> Unit = {},
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val scheme = MaterialTheme.colorScheme
    val colors = AppTheme.colors
    Surface(
        modifier = modifier.focusRing(isFocused, colors.focusRing),
        color = if (isSelected) scheme.surfaceContainerLow else colors.panel,
        border = if (isSelected) BorderStroke(2.dp, scheme.primary) else BorderStroke(1.dp, colors.frame),
    ) {
        Row(
            modifier = Modifier
                .selectable(
                    selected = isSelected,
                    interactionSource = interactions,
                    indication = null,
                    role = Role.RadioButton,
                    onClick = onClick,
                )
                .defaultMinSize(minHeight = 42.dp)
                .padding(horizontal = 12.dp, vertical = AppSpacing.small),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioMark(isSelected, enabled = true)
            Text(
                text = title,
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            labels()
        }
    }
}

@Composable
private fun RadioMark(isSelected: Boolean, enabled: Boolean) {
    val scheme = MaterialTheme.colorScheme
    RadioButton(
        selected = isSelected,
        onClick = null,
        enabled = enabled,
        colors = RadioButtonDefaults.colors(
            selectedColor = scheme.primary,
            unselectedColor = AppTheme.colors.frame,
            disabledSelectedColor = scheme.outline,
            disabledUnselectedColor = scheme.outlineVariant,
        ),
    )
}

@Composable
private fun ChoiceText(text: String, enabled: Boolean) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f),
        style = MaterialTheme.typography.labelMedium,
    )
}

@Composable
internal fun ChoiceStates() {
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium)) {
        AppCheckbox("Claude Code", isChecked = true, onCheckedChange = {})
        AppCheckbox("Codex", isChecked = false, onCheckedChange = {})
        AppCheckbox("Checked, off", isChecked = true, onCheckedChange = {}, enabled = false)
        AppCheckbox("Empty, off", isChecked = false, onCheckedChange = {}, enabled = false)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium)) {
        AppRadioButton("Agent default", isSelected = true, onClick = {})
        AppRadioButton("Choose a model", isSelected = false, onClick = {})
        AppRadioButton("Chosen, off", isSelected = true, onClick = {}, enabled = false)
        AppRadioButton("Not installed", isSelected = false, onClick = {}, enabled = false)
    }
    AppChoiceCard("Claude Code", "Runs on this PC.", isSelected = true, onClick = {}, isHighlighted = true)
    AppChoiceCard("OpenCode", "Runs on this PC.", isSelected = false, onClick = {}, labels = { AppLabel("Installed") })
    AppChoiceTile("DeepSeek", isSelected = true, onClick = {}, labels = { AppLabel("Free tier", tone = Tone.TEAL) })
    AppChoiceCard("Grok", "Was not found on this PC.", isSelected = false, onClick = {}, enabled = false)
}

@Preview(name = "Light")
@Composable
private fun ChoiceLightPreview() = PreviewSheet(darkTheme = false) { ChoiceStates() }

@Preview(name = "Dark")
@Composable
private fun ChoiceDarkPreview() = PreviewSheet(darkTheme = true) { ChoiceStates() }
