package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

/** The color family of a label. */
enum class Tone { NEUTRAL, TEAL, ACCENT, BLUE, AMBER, RED }

internal val Tone.colors: ToneColors
    @Composable
    @ReadOnlyComposable
    get() = when (this) {
        Tone.NEUTRAL -> AppTheme.colors.neutral
        Tone.TEAL -> AppTheme.colors.teal
        Tone.ACCENT -> AppTheme.colors.accent
        Tone.BLUE -> AppTheme.colors.blue
        Tone.AMBER -> AppTheme.colors.amber
        Tone.RED -> AppTheme.colors.red
    }

/** A small framed label that cannot be clicked, for example an item's type. */
@Composable
fun AppLabel(
    text: String,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.NEUTRAL,
    icon: Painter? = null,
) {
    val colors = tone.colors
    Surface(
        modifier = modifier,
        color = colors.container,
        contentColor = colors.content,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp))
            Text(text, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
    }
}

@Composable
internal fun LabelStates() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.small),
    ) {
        AppLabel("Skill", tone = Tone.TEAL)
        AppLabel("Agent", tone = Tone.ACCENT)
        AppLabel("Command")
        AppLabel("Plugin", tone = Tone.AMBER)
        AppLabel("Hook", tone = Tone.RED)
        AppLabel("Claude Code", tone = Tone.BLUE)
        AppLabel("Read-Only", icon = AppIcons.Lock)
    }
}

@Preview(name = "Light")
@Composable
private fun LabelLightPreview() = PreviewSheet(darkTheme = false) { LabelStates() }

@Preview(name = "Dark")
@Composable
private fun LabelDarkPreview() = PreviewSheet(darkTheme = true) { LabelStates() }
