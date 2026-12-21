package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.Res
import com.thekalpeshpawar.myaiskills.core.designsystem.resources.clear_search
import org.jetbrains.compose.resources.stringResource

@Composable
private fun Modifier.well(isFocused: Boolean, isError: Boolean = false, enabled: Boolean = true): Modifier {
    val colors = AppTheme.colors
    val scheme = MaterialTheme.colorScheme
    val frame = when {
        isError -> scheme.error
        enabled -> colors.frame
        else -> scheme.outlineVariant
    }
    return this
        .focusRing(isFocused, colors.focusRing)
        .background(colors.well)
        .border(1.dp, frame)
        .bevel(topStart = colors.bevelDark, bottomEnd = colors.bevelLight)
}

/**
 * A one line text field.
 *
 * @param label What the field is for. It is read by screen readers and not shown.
 * @param errorText Why the value is not accepted, or null.
 */
@Suppress("DEPRECATION")
@Composable
fun AppTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    leadingIcon: Painter? = null,
    trailing: @Composable (() -> Unit)? = null,
    errorText: String? = null,
    enabled: Boolean = true,
    textStyle: TextStyle = MaterialTheme.typography.bodyMedium,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val scheme = MaterialTheme.colorScheme
    Column(modifier, verticalArrangement = Arrangement.spacedBy(AppSpacing.extraSmall)) {
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .semantics {
                    contentDescription = label
                    if (errorText != null) error(errorText)
                },
            enabled = enabled,
            textStyle = textStyle.copy(color = scheme.onSurface.copy(alpha = if (enabled) 1f else 0.38f)),
            keyboardOptions = keyboardOptions,
            singleLine = true,
            interactionSource = interactions,
            cursorBrush = SolidColor(scheme.primary),
        ) { field ->
            Row(
                modifier = Modifier
                    .well(isFocused, isError = errorText != null, enabled = enabled)
                    .defaultMinSize(minHeight = 34.dp)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leadingIcon != null) {
                    Icon(leadingIcon, null, Modifier.size(18.dp), tint = scheme.onSurfaceVariant)
                }
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text(
                            placeholder,
                            color = scheme.onSurfaceVariant,
                            style = textStyle,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    field()
                }
                trailing?.invoke()
            }
        }
        if (errorText != null) {
            Text(errorText, color = scheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** A text field for searching, with a button that clears it. */
@Composable
fun AppSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    AppTextField(
        value = query,
        onValueChange = onQueryChange,
        label = placeholder,
        modifier = modifier,
        placeholder = placeholder,
        leadingIcon = AppIcons.Search,
        trailing = if (query.isEmpty()) null else {
            {
                val description = stringResource(Res.string.clear_search)
                Icon(
                    AppIcons.Close,
                    contentDescription = description,
                    modifier = Modifier
                        .clickable(role = Role.Button) { onQueryChange("") }
                        .size(24.dp)
                        .padding(3.dp),
                )
            }
        },
    )
}

/**
 * A field that opens a list with one choice.
 *
 * @param label What the choice is for. It is read by screen readers and not shown.
 */
@Composable
fun <T> AppDropdown(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    optionText: @Composable (T) -> String,
    label: String,
    modifier: Modifier = Modifier,
) {
    var isOpen by remember { mutableStateOf(false) }
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val style = MaterialTheme.typography.labelMedium
    Box(modifier) {
        Row(
            modifier = Modifier
                .well(isFocused)
                .clickable(
                    interactionSource = interactions,
                    indication = null,
                    role = Role.DropdownList,
                ) { isOpen = true }
                .semantics { contentDescription = label }
                .defaultMinSize(minHeight = 34.dp)
                .padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = optionText(selected),
                modifier = Modifier.weight(1f, fill = false),
                style = style,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(AppIcons.ExpandMore, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DropdownMenu(
            expanded = isOpen,
            onDismissRequest = { isOpen = false },
            containerColor = AppTheme.colors.panel,
            border = BorderStroke(1.dp, AppTheme.colors.frame),
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionText(option), style = style) },
                    onClick = {
                        isOpen = false
                        onSelect(option)
                    },
                    trailingIcon = if (option != selected) null else {
                        { Icon(AppIcons.Check, null, Modifier.size(16.dp)) }
                    },
                )
            }
        }
    }
}

@Composable
internal fun FieldStates() {
    val width = Modifier.width(320.dp)
    AppSearchField("", {}, "Search by name or summary", width)
    AppSearchField("code-review", {}, "Search by name or summary", width)
    AppTextField("500", {}, "Batch size", width, errorText = "Enter a number from 1 to 50.")
    AppTextField("Agent default", {}, "Model", width, enabled = false)
    AppDropdown(listOf("All Types", "Skill"), "All Types", {}, { it }, "Type")
}

@Preview(name = "Light")
@Composable
private fun FieldLightPreview() = PreviewSheet(darkTheme = false) { FieldStates() }

@Preview(name = "Dark")
@Composable
private fun FieldDarkPreview() = PreviewSheet(darkTheme = true) { FieldStates() }
