package com.thekalpeshpawar.myaiskills.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.thekalpeshpawar.myaiskills.core.designsystem.AppLabel
import com.thekalpeshpawar.myaiskills.core.designsystem.Tone
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.ui.resources.Res
import com.thekalpeshpawar.myaiskills.core.ui.resources.type_agent
import com.thekalpeshpawar.myaiskills.core.ui.resources.type_command
import com.thekalpeshpawar.myaiskills.core.ui.resources.type_hook
import com.thekalpeshpawar.myaiskills.core.ui.resources.type_plugin
import com.thekalpeshpawar.myaiskills.core.ui.resources.type_skill
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/** The name of an item type, for example `Skill`. */
val ItemType.label: StringResource
    get() = when (this) {
        ItemType.SKILL -> Res.string.type_skill
        ItemType.AGENT -> Res.string.type_agent
        ItemType.COMMAND -> Res.string.type_command
        ItemType.PLUGIN -> Res.string.type_plugin
        ItemType.HOOK -> Res.string.type_hook
    }

/** Shows an item's type in its color. */
@Composable
fun ItemTypeLabel(type: ItemType, modifier: Modifier = Modifier) {
    AppLabel(
        text = stringResource(type.label),
        modifier = modifier,
        tone = when (type) {
            ItemType.SKILL -> Tone.TEAL
            ItemType.AGENT -> Tone.ACCENT
            ItemType.COMMAND -> Tone.NEUTRAL
            ItemType.PLUGIN -> Tone.AMBER
            ItemType.HOOK -> Tone.RED
        },
    )
}
