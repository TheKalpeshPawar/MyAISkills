package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

private val minWidthForName = 760.dp

/** The bar at the top of the window, with the app's name and its [tabs]. The name is left out in a narrow window. */
@Composable
fun AppTopBar(
    appName: String,
    tabs: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    actions: @Composable () -> Unit = {},
) {
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        BoxWithConstraints {
            val isNarrow = maxWidth < minWidthForName
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isNarrow) 12.dp else 24.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(AppIcons.App, appName, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                    if (!isNarrow) Text(appName, style = MaterialTheme.typography.titleMedium, softWrap = false)
                    Row(Modifier.padding(start = if (isNarrow) 0.dp else 20.dp).selectableGroup()) { tabs() }
                    Spacer(Modifier.weight(1f))
                    actions()
                }
                HorizontalDivider(color = AppTheme.colors.frame)
            }
        }
    }
}

/** One entry of the navigation in [AppTopBar]. */
@Composable
fun AppTab(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val isHovered by interactions.collectIsHoveredAsState()
    val scheme = MaterialTheme.colorScheme
    val line = scheme.primary
    Text(
        text = text,
        modifier = modifier
            .selectable(
                selected = isSelected,
                interactionSource = interactions,
                indication = null,
                role = Role.Tab,
                onClick = onClick,
            )
            .focusRing(isFocused, AppTheme.colors.focusRing)
            .background(if (isHovered && !isSelected) scheme.surfaceContainerHigh else scheme.surfaceContainer)
            .padding(horizontal = 12.dp)
            .drawBehind {
                val height = 2.dp.toPx()
                if (isSelected) drawRect(line, Offset(0f, size.height - height), Size(size.width, height))
            }
            .padding(vertical = 7.dp),
        color = if (isSelected) scheme.primary else scheme.onSurfaceVariant,
        softWrap = false,
        style = MaterialTheme.typography.labelMedium,
    )
}

@Composable
internal fun TopBarStates() {
    AppTopBar(
        appName = "MyAISkills",
        tabs = {
            AppTab("Library", isSelected = true, onClick = {})
            AppTab("Sources", isSelected = false, onClick = {})
        },
        actions = { AppButton("Sync All", onClick = {}, style = ButtonStyle.PRIMARY, icon = AppIcons.Sync) },
    )
}

@Preview(name = "Light")
@Composable
private fun TopBarLightPreview() = PreviewSheet(darkTheme = false) { TopBarStates() }

@Preview(name = "Dark")
@Composable
private fun TopBarDarkPreview() = PreviewSheet(darkTheme = true) { TopBarStates() }
