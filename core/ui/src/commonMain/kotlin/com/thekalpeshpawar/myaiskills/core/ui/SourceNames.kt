package com.thekalpeshpawar.myaiskills.core.ui

import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.ui.resources.Res
import com.thekalpeshpawar.myaiskills.core.ui.resources.source_global

/** Returns the name of a source, for example `Global` or `weather-app`. */
fun SourceId.toUiText(paths: DisplayPaths): UiText = when (this) {
    SourceId.Global -> UiText(Res.string.source_global)
    is SourceId.Directory -> UiText.plain(paths.name(path.value))
}
