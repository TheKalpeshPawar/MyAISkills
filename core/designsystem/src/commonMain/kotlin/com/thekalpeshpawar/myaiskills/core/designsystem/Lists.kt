package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** Draws one row's part of a frame that surrounds several rows of a lazy list. */
@Composable
fun Modifier.groupFrame(isFirst: Boolean, isLast: Boolean): Modifier {
    val color = AppTheme.colors.frame
    val width = 2.dp
    return this
        .drawWithContent {
            drawContent()
            val line = width.toPx()
            drawRect(color, Offset.Zero, Size(line, size.height))
            drawRect(color, Offset(size.width - line, 0f), Size(line, size.height))
            if (isFirst) drawRect(color, Offset.Zero, Size(size.width, line))
            if (isLast) drawRect(color, Offset(0f, size.height - line), Size(size.width, line))
        }
        .padding(start = width, end = width, top = if (isFirst) width else 0.dp, bottom = if (isLast) width else 0.dp)
}

/** A row of a list that can be clicked. The selected row is marked with a line on its left edge. */
@Composable
fun AppListRow(
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val isHovered by interactions.collectIsHoveredAsState()
    val colors = AppTheme.colors
    val scheme = MaterialTheme.colorScheme
    val background = when {
        isSelected -> colors.selectedRow
        isHovered -> scheme.surfaceContainerHigh
        else -> colors.panel
    }
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(background)
            .drawWithContent {
                drawContent()
                if (isSelected) drawRect(scheme.primary, size = Size(4.dp.toPx(), size.height))
            }
            .selectable(selected = isSelected, interactionSource = interactions, indication = null, onClick = onClick)
            .padding(2.dp)
            .focusRing(isFocused, colors.focusRing)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.extraSmall),
        content = content,
    )
}

@Composable
internal fun ListStates() {
    Column {
        listOf("code-review", "git-commit", "release-notes").forEachIndexed { index, name ->
            Column(Modifier.groupFrame(isFirst = index == 0, isLast = index == 2)) {
                AppListRow(isSelected = index == 1, onClick = {}) {
                    Text(name, style = MaterialTheme.typography.titleMedium)
                    Text("What the item does.", style = MaterialTheme.typography.bodyMedium)
                }
                if (index < 2) HorizontalDivider(color = AppTheme.colors.divider)
            }
        }
    }
}

@Preview(name = "Light")
@Composable
private fun ListLightPreview() = PreviewSheet(darkTheme = false) { ListStates() }

@Preview(name = "Dark")
@Composable
private fun ListDarkPreview() = PreviewSheet(darkTheme = true) { ListStates() }
