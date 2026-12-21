package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * A framed area with a title strip.
 *
 * @param isError Whether the panel reports a problem, which colors its frame and strip red.
 * @param frameWidth The width of the frame, for example 2dp for a group of the Library.
 */
@Composable
fun AppPanel(
    header: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    frameWidth: Dp = 1.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val frame = if (isError) scheme.error else AppTheme.colors.frame
    val red = AppTheme.colors.red
    Surface(modifier, color = AppTheme.colors.panel, border = BorderStroke(frameWidth, frame)) {
        Column(Modifier.padding(frameWidth)) {
            Surface(
                color = if (isError) red.container else scheme.surfaceContainerHighest,
                contentColor = if (isError) red.content else scheme.onSurface,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = header,
                )
            }
            HorizontalDivider(color = frame)
            content()
        }
    }
}

/** What a message is about. */
enum class MessageType { INFO, SUCCESS, WARNING, ERROR }

/**
 * A framed message inside a screen.
 *
 * @param action A button or link at the end, or null.
 */
@Composable
fun AppMessage(
    text: String,
    type: MessageType,
    modifier: Modifier = Modifier,
    action: @Composable (() -> Unit)? = null,
) {
    val colors = type.tone.colors
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.container,
        contentColor = colors.content,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(type.icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(text, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
            action?.invoke()
        }
    }
}

private val MessageType.tone: Tone
    get() = when (this) {
        MessageType.INFO -> Tone.BLUE
        MessageType.SUCCESS -> Tone.TEAL
        MessageType.WARNING -> Tone.AMBER
        MessageType.ERROR -> Tone.RED
    }

private val MessageType.icon: Painter
    @Composable
    get() = when (this) {
        MessageType.INFO -> AppIcons.Info
        MessageType.SUCCESS -> AppIcons.CheckCircle
        MessageType.WARNING -> AppIcons.Warning
        MessageType.ERROR -> AppIcons.Error
    }

@Composable
internal fun PanelStates() {
    AppPanel(
        frameWidth = 2.dp,
        header = {
            Icon(AppIcons.Folder, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary)
            Text("weather-app", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            AppButton("Sync", onClick = {}, icon = AppIcons.Sync)
        },
    ) {
        Surface(color = AppTheme.colors.selectedRow) {
            Text(
                text = "The selected row of a list.",
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
        HorizontalDivider(color = AppTheme.colors.divider)
        Text("Another row of the list.", Modifier.padding(16.dp), style = MaterialTheme.typography.bodyMedium)
    }
    AppPanel(
        isError = true,
        header = {
            Icon(AppIcons.FolderMissing, null, Modifier.size(20.dp))
            Text("old-dashboard", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.weight(1f))
            AppButton("Remove", onClick = {}, icon = AppIcons.Remove)
        },
    ) {
        AppMessage("This folder no longer exists.", MessageType.ERROR, Modifier.padding(16.dp))
    }
}

@Composable
internal fun MessageStates() {
    AppMessage("Writing summaries sends the text of items to the agent's model.", MessageType.INFO)
    AppMessage("The test passed. Claude Code answered.", MessageType.SUCCESS)
    AppMessage("This item replaces another code-review item in weather-app.", MessageType.WARNING) {
        AppButton("Show it", onClick = {})
    }
    AppMessage("Claude Code is not signed in.", MessageType.ERROR)
}

@Preview(name = "Light")
@Composable
private fun PanelLightPreview() = PreviewSheet(darkTheme = false) { PanelStates() }

@Preview(name = "Dark")
@Composable
private fun PanelDarkPreview() = PreviewSheet(darkTheme = true) { PanelStates() }

@Preview(name = "Light")
@Composable
private fun MessageLightPreview() = PreviewSheet(darkTheme = false) { MessageStates() }

@Preview(name = "Dark")
@Composable
private fun MessageDarkPreview() = PreviewSheet(darkTheme = true) { MessageStates() }
