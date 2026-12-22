package com.thekalpeshpawar.myaiskills.core.data

import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.EmptyResult
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.common.map
import com.thekalpeshpawar.myaiskills.core.database.ItemDao
import com.thekalpeshpawar.myaiskills.core.database.SelectedAgentEntity
import com.thekalpeshpawar.myaiskills.core.database.SettingDao
import com.thekalpeshpawar.myaiskills.core.database.SettingEntity
import com.thekalpeshpawar.myaiskills.core.database.SourceDao
import com.thekalpeshpawar.myaiskills.core.database.SourceEntity
import com.thekalpeshpawar.myaiskills.core.database.SummaryDao
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.AgentSelection
import com.thekalpeshpawar.myaiskills.core.model.AppScale
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.Source
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.model.Summary
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

private const val GLOBAL_CHOICE = "default"
private const val SCALE = "scale"
private const val COLLAPSED_PREFIX = "collapsed:"

/** @property initialAgents The agents that are chosen until the user makes a global choice. */
internal class RoomSourceDataSource(
    private val dao: SourceDao,
    private val pathStyle: PathStyle,
    private val initialAgents: Set<AgentId>,
) : SourceLocalDataSource {
    override val sources: Flow<List<Source>> = dao.observeSources().map { entities ->
        val directories = entities.mapNotNull { it.toSource() }.filter { it.id != SourceId.Global }
        listOf(Source(SourceId.Global)) + directories
    }

    override val selection: Flow<AgentSelection> =
        combine(dao.observeSources(), dao.observeSelectedAgents()) { sources, selected ->
            val agentsByOwner = selected.groupBy({ it.owner }, { AgentId(it.agent) })
            val hasGlobalChoice = sources.any { it.id == GLOBAL_CHOICE && it.hasOwnSelection }
            AgentSelection(
                global = if (hasGlobalChoice) agentsByOwner[GLOBAL_CHOICE].orEmpty().toSet() else initialAgents,
                perSource = sources.filter { it.hasOwnSelection }.mapNotNull { source ->
                    source.id.toSourceId(pathStyle)?.let { it to agentsByOwner[source.id].orEmpty().toSet() }
                }.toMap(),
            )
        }

    override suspend fun addDirectory(
        path: DirectoryPath,
        repositoryRoot: DirectoryPath?,
    ): EmptyResult<DataError.Local> = databaseCall {
        if (findKey(SourceId.Directory(path)) == null) {
            dao.insertSource(SourceEntity(path.value, repositoryRoot?.value))
        }
    }

    override suspend fun removeDirectory(id: SourceId.Directory): EmptyResult<DataError.Local> = databaseCall {
        findKey(id)?.let { dao.deleteSourceWithContent(it, COLLAPSED_PREFIX + it) }
    }

    override suspend fun setGlobalChoice(agents: Set<AgentId>): EmptyResult<DataError.Local> = databaseCall {
        dao.insertSource(SourceEntity(GLOBAL_CHOICE, repositoryRoot = null))
        dao.replaceOwnSelection(GLOBAL_CHOICE, agents.toEntities(GLOBAL_CHOICE))
    }

    override suspend fun setOwnChoice(
        source: SourceId,
        agents: Set<AgentId>?,
    ): EmptyResult<DataError.Local> = databaseCall {
        if (source == SourceId.Global) dao.insertSource(SourceEntity(source.toKey(), repositoryRoot = null))
        findKey(source)?.let { key -> dao.replaceOwnSelection(key, agents?.toEntities(key)) }
    }

    private suspend fun findKey(id: SourceId): String? =
        dao.getSources().firstOrNull { it.id.toSourceId(pathStyle) == id }?.id

    private fun SourceEntity.toSource(): Source? = id.toSourceId(pathStyle)?.let { sourceId ->
        Source(sourceId, repositoryRoot?.let { DirectoryPath.parse(it, pathStyle) })
    }

    private fun Set<AgentId>.toEntities(owner: String) = map { SelectedAgentEntity(owner, it.value) }
}

internal class RoomItemDataSource(
    private val dao: ItemDao,
    private val pathStyle: PathStyle,
) : ItemLocalDataSource {
    override val items: Flow<List<Item>> =
        dao.observeItems().map { items -> items.mapNotNull { it.toItem(pathStyle) } }

    override suspend fun getItem(id: ItemId): Result<Item, DataError.Local> =
        when (val result = databaseCall { dao.getItem(id.value)?.toItem(pathStyle) }) {
            is Result.Error -> result
            is Result.Success -> result.data?.let { Result.Success(it) } ?: Result.Error(DataError.Local.NOT_FOUND)
        }

    override suspend fun replaceItems(source: SourceId, items: List<Item>): EmptyResult<DataError.Local> =
        databaseCall { dao.replaceItems(source.toKey(), items.map { it.toItemWithFiles() }) }
}

internal class RoomSummaryDataSource(private val dao: SummaryDao) : SummaryLocalDataSource {
    override val summaries: Flow<List<Summary>> =
        dao.observeSummaries().map { summaries -> summaries.map { it.toSummary() } }

    override suspend fun getSummary(fingerprint: ContentFingerprint): Result<Summary?, DataError.Local> =
        databaseCall { dao.getSummary(fingerprint.toKey()) }.map { it?.toSummary() }

    override suspend fun getLastSummary(item: ItemId): Result<Summary?, DataError.Local> =
        databaseCall { dao.getLastSummary(item.value) }.map { it?.toSummary() }

    override suspend fun saveSummary(item: ItemId, summary: Summary): EmptyResult<DataError.Local> =
        databaseCall { dao.saveSummary(summary.toEntity(), item.value) }
}

internal class RoomSettingsDataSource(
    private val dao: SettingDao,
    private val pathStyle: PathStyle,
) : SettingsLocalDataSource {
    override val scale: Flow<AppScale> =
        dao.observeValue(SCALE).map { it?.toIntOrNull()?.let(AppScale::of) ?: AppScale.Normal }

    override val collapsedSources: Flow<Set<SourceId>> = dao.observeNames(COLLAPSED_PREFIX).map { names ->
        names.mapNotNull { it.removePrefix(COLLAPSED_PREFIX).toSourceId(pathStyle) }.toSet()
    }

    override suspend fun saveScale(scale: AppScale): EmptyResult<DataError.Local> =
        databaseCall { dao.upsertSetting(SettingEntity(SCALE, scale.percent.toString())) }

    override suspend fun saveCollapsed(source: SourceId, isCollapsed: Boolean): EmptyResult<DataError.Local> =
        databaseCall {
            val name = COLLAPSED_PREFIX + source.toKey()
            if (isCollapsed) dao.upsertSetting(SettingEntity(name, "true")) else dao.deleteSetting(name)
        }
}
