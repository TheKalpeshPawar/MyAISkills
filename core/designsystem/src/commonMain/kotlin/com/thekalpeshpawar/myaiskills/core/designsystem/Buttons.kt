package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** How much attention a button asks for. */
enum class ButtonStyle { PRIMARY, SECONDARY }

/** A raised button with square corners. While [isLoading] is true it shows progress and ignores clicks. */
@Composable
fun AppButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: ButtonStyle = ButtonStyle.SECONDARY,
    icon: Painter? = null,
    enabled: Boolean = true,
    isLoading: Boolean = false,
) {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val isFocused by interactions.collectIsFocusedAsState()
    val colors = AppTheme.colors
    val scheme = MaterialTheme.colorScheme
    Button(
        onClick = { if (!isLoading) onClick() },
        modifier = modifier
            .defaultMinSize(minWidth = 1.dp, minHeight = 30.dp)
            .focusRing(isFocused, colors.focusRing)
            .bevel(
                topStart = if (isPressed) colors.bevelDark else colors.bevelLight,
                bottomEnd = if (isPressed) colors.bevelLight else colors.bevelDark,
            ),
        enabled = enabled,
        shape = RoundedCornerShape(0.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (style == ButtonStyle.PRIMARY) scheme.primaryContainer else scheme.surfaceContainer,
            contentColor = if (style == ButtonStyle.PRIMARY) colors.onAccent else scheme.onSurface,
            disabledContainerColor = scheme.surfaceContainerLow,
            disabledContentColor = scheme.onSurface.copy(alpha = 0.38f),
        ),
        elevation = null,
        border = BorderStroke(1.dp, if (enabled) colors.frame else scheme.outlineVariant),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
        interactionSource = interactions,
    ) {
        if (isLoading) {
            CircularProgressIndicator(Modifier.size(16.dp), color = LocalContentColor.current, strokeWidth = 2.dp)
            Spacer(Modifier.width(6.dp))
        } else if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

/** A raised square button that shows only an icon. */
@Composable
fun AppIconButton(
    icon: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val interactions = remember { MutableInteractionSource() }
    val isPressed by interactions.collectIsPressedAsState()
    val isFocused by interactions.collectIsFocusedAsState()
    val colors = AppTheme.colors
    OutlinedIconButton(
        onClick = onClick,
        modifier = modifier
            .size(28.dp)
            .focusRing(isFocused, colors.focusRing)
            .bevel(
                topStart = if (isPressed) colors.bevelDark else colors.bevelLight,
                bottomEnd = if (isPressed) colors.bevelLight else colors.bevelDark,
            ),
        enabled = enabled,
        shape = RoundedCornerShape(0.dp),
        colors = IconButtonDefaults.outlinedIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        border = BorderStroke(1.dp, if (enabled) colors.frame else MaterialTheme.colorScheme.outlineVariant),
        interactionSource = interactions,
    ) {
        Icon(icon, contentDescription, Modifier.size(18.dp))
    }
}

/** A line that opens and closes the content below it. */
@Composable
fun AppExpander(
    text: String,
    isOpen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AppExpander(isOpen, onToggle, modifier) {
        Text(text, style = MaterialTheme.typography.labelMedium)
    }
}

/**
 * A line with any content that opens and closes what is below it.
 *
 * @param contentPadding The space around the content that also reacts to clicks.
 */
@Composable
fun AppExpander(
    isOpen: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    Row(
        modifier = modifier
            .toggleable(
                value = isOpen,
                interactionSource = interactions,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onValueChange = { onToggle() },
            )
            .focusRing(isFocused, AppTheme.colors.focusRing)
            .padding(contentPadding)
            .defaultMinSize(minHeight = 24.dp),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            painter = if (isOpen) AppIcons.ExpandMore else AppIcons.ChevronRight,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = LocalContentColor.current.copy(alpha = if (enabled) 1f else 0.38f),
        )
        content()
    }
}

@Composable
internal fun ButtonStates() {
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
        AppButton("Sync All", onClick = {}, style = ButtonStyle.PRIMARY, icon = AppIcons.Sync)
        AppButton("Syncing", onClick = {}, style = ButtonStyle.PRIMARY, isLoading = true)
        AppButton("Sync All", onClick = {}, style = ButtonStyle.PRIMARY, icon = AppIcons.Sync, enabled = false)
    }
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
        AppButton("Open Folder", onClick = {}, icon = AppIcons.FolderOpen)
        AppButton("No icon", onClick = {})
        AppButton("Testing", onClick = {}, isLoading = true)
        AppButton("Remove", onClick = {}, icon = AppIcons.Remove, enabled = false)
        AppIconButton(AppIcons.Close, contentDescription = "Close", onClick = {})
    }
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.medium)) {
        AppExpander("Closed", isOpen = false, onToggle = {})
        AppExpander("Open", isOpen = true, onToggle = {})
    }
}

@Preview(name = "Light")
@Composable
private fun ButtonLightPreview() = PreviewSheet(darkTheme = false) { ButtonStates() }

@Preview(name = "Dark")
@Composable
private fun ButtonDarkPreview() = PreviewSheet(darkTheme = true) { ButtonStates() }
