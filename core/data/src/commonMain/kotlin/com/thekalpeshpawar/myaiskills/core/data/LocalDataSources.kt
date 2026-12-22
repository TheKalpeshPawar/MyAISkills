package com.thekalpeshpawar.myaiskills.core.data

import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.EmptyResult
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.AgentSelection
import com.thekalpeshpawar.myaiskills.core.model.AppScale
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.Source
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.model.Summary
import kotlinx.coroutines.flow.Flow

/** The saved sources and the agents chosen for them. */
interface SourceLocalDataSource {
    /** The Global source, followed by the user's directories. */
    val sources: Flow<List<Source>>

    /** The chosen agents. Every known agent is chosen until the user makes a global choice. */
    val selection: Flow<AgentSelection>

    /** Adds a directory. Adding the same directory again changes nothing. */
    suspend fun addDirectory(path: DirectoryPath, repositoryRoot: DirectoryPath?): EmptyResult<DataError.Local>

    /** Removes a directory and its items from the app. The files on disk are not touched. */
    suspend fun removeDirectory(id: SourceId.Directory): EmptyResult<DataError.Local>

    suspend fun setGlobalChoice(agents: Set<AgentId>): EmptyResult<DataError.Local>

    /** Sets a source's own choice, or makes it follow the global one when [agents] is null. */
    suspend fun setOwnChoice(source: SourceId, agents: Set<AgentId>?): EmptyResult<DataError.Local>
}

/** The items found by the last scan. */
interface ItemLocalDataSource {
    val items: Flow<List<Item>>

    suspend fun getItem(id: ItemId): Result<Item, DataError.Local>

    /** Replaces all items of one source. */
    suspend fun replaceItems(source: SourceId, items: List<Item>): EmptyResult<DataError.Local>
}

/** The saved summaries. */
interface SummaryLocalDataSource {
    val summaries: Flow<List<Summary>>

    /** Returns the summary of exactly this content, or null. */
    suspend fun getSummary(fingerprint: ContentFingerprint): Result<Summary?, DataError.Local>

    /** Returns the latest summary written for an item, which may describe older content, or null. */
    suspend fun getLastSummary(item: ItemId): Result<Summary?, DataError.Local>

    suspend fun saveSummary(item: ItemId, summary: Summary): EmptyResult<DataError.Local>
}

/** The saved settings. */
interface SettingsLocalDataSource {
    val scale: Flow<AppScale>

    /** The sources whose items are hidden in the Library. */
    val collapsedSources: Flow<Set<SourceId>>

    suspend fun saveScale(scale: AppScale): EmptyResult<DataError.Local>

    suspend fun saveCollapsed(source: SourceId, isCollapsed: Boolean): EmptyResult<DataError.Local>
}
