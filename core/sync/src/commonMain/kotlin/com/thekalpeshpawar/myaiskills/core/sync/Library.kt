package com.thekalpeshpawar.myaiskills.core.sync

import com.thekalpeshpawar.myaiskills.core.data.ItemLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.model.Agent
import com.thekalpeshpawar.myaiskills.core.model.ItemGroup
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.OverrideMark
import com.thekalpeshpawar.myaiskills.core.model.findOverrides
import com.thekalpeshpawar.myaiskills.core.model.groupBySource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged

/**
 * Everything that is installed, as the user sees it.
 *
 * @property overrides The marks of items that replace another one or are replaced.
 */
data class Library(
    val groups: List<ItemGroup>,
    val overrides: Map<ItemId, OverrideMark>,
)

/** Builds the [Library] from the saved items, without the agents that are switched off. */
class LibraryObserver internal constructor(
    sources: SourceLocalDataSource,
    items: ItemLocalDataSource,
    agents: List<Agent>,
) {
    val library: Flow<Library> =
        combine(sources.sources, sources.selection, items.items) { allSources, selection, allItems ->
            val visible = allItems.filter { it.agent in selection.agentsFor(it.source) }
            Library(
                groups = groupBySource(allSources, visible),
                overrides = findOverrides(allSources, visible, agents),
            )
        }.distinctUntilChanged()
}
