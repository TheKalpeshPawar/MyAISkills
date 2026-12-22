package com.thekalpeshpawar.myaiskills.feature.sources

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thekalpeshpawar.myaiskills.core.catalogue.AgentCatalogue
import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.EmptyResult
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.common.onFailure
import com.thekalpeshpawar.myaiskills.core.common.onSuccess
import com.thekalpeshpawar.myaiskills.core.data.ItemLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.AgentSelection
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.Source
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.scan.AgentDetector
import com.thekalpeshpawar.myaiskills.core.scan.DirectoryError
import com.thekalpeshpawar.myaiskills.core.sync.SyncRunner
import com.thekalpeshpawar.myaiskills.core.ui.DisplayPaths
import com.thekalpeshpawar.myaiskills.core.ui.UiText
import com.thekalpeshpawar.myaiskills.core.ui.toUiText
import com.thekalpeshpawar.myaiskills.feature.sources.resources.Res
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_already_added
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_picker_failed
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_removed
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private typealias Detection = Result<List<DetectedFolder>, DirectoryError>

/** Lets the user choose the folders and agents that are read. */
class SourcesViewModel(
    private val sources: SourceLocalDataSource,
    private val items: ItemLocalDataSource,
    private val detector: AgentDetector,
    private val paths: DisplayPaths,
    private val runner: SyncRunner,
) : ViewModel() {
    private class Removed(val source: Source, val ownChoice: Set<AgentId>?, val items: List<Item>)

    private val detections = MutableStateFlow<Map<SourceId, Detection>>(emptyMap())
    private val notice = MutableStateFlow<SourcesNotice?>(null)
    private val selecting = Mutex()
    private var removed: Removed? = null

    val state: StateFlow<SourcesState> =
        combine(sources.sources, sources.selection, detections, notice, ::toState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SourcesState())

    init {
        viewModelScope.launch {
            sources.sources.collectLatest { all ->
                all.forEach { source ->
                    val detection = detect(source.id)
                    detections.update { it + (source.id to detection) }
                }
            }
        }
    }

    fun onAction(action: SourcesAction) {
        viewModelScope.launch {
            when (action) {
                is SourcesAction.OnAgentToggle -> toggle(action.id, action.isSelected)
                is SourcesAction.OnOwnAgentToggle -> toggleOwn(action.source, action.id, action.isSelected)
                is SourcesAction.OnSelectAllClick -> selectAll(action.source)
                is SourcesAction.OnDirectoryPick -> add(action.path)
                is SourcesAction.OnRemoveClick -> remove(action.id)
                SourcesAction.OnPickerFailure -> showError(UiText(Res.string.sources_picker_failed))
                SourcesAction.OnUndoClick -> undo()
            }
        }
    }

    private suspend fun detect(id: SourceId): Detection = when (id) {
        SourceId.Global -> Result.Success(detector.detectGlobal())
        is SourceId.Directory -> detector.detect(id.path)
    }

    private suspend fun toggle(agent: AgentId, isSelected: Boolean) = changeSelection { selection ->
        sources.setGlobalChoice(if (isSelected) selection.global + agent else selection.global - agent)
    }

    private suspend fun toggleOwn(source: SourceId, agent: AgentId, isSelected: Boolean) = changeSelection { selection ->
        val chosen = selection.agentsFor(source)
        sources.setOwnChoice(source, if (isSelected) chosen + agent else chosen - agent)
    }

    /** Selects every agent of a source, which follows the choice for all sources again when that is enough. */
    private suspend fun selectAll(source: SourceId) = changeSelection { selection ->
        val found = detections.value[source].folders().map { it.agent }
        val isFollowing = selection.global.containsAll(found)
        sources.setOwnChoice(source, if (isFollowing) null else AgentCatalogue.entries.map { it.agent.id }.toSet())
    }

    /** Saves a choice of agents and syncs the sources that got another agent. */
    private suspend fun changeSelection(change: suspend (AgentSelection) -> EmptyResult<DataError.Local>) =
        selecting.withLock {
            notice.value = null
            val before = sources.selection.first()
            change(before)
                .onSuccess {
                    val after = sources.selection.first()
                    val grown = sources.sources.first().map { it.id }
                        .filterNot { before.agentsFor(it).containsAll(after.agentsFor(it)) }
                    runner.syncWhenFree(grown.toSet())
                }
                .showFailure()
        }

    private suspend fun add(path: String) {
        val picked = when (val result = detector.resolve(path)) {
            is Result.Error -> return showError(result.error.toUiText())
            is Result.Success -> result.data
        }
        val isKnown = sources.sources.first().any { it.id == SourceId.Directory(picked.path) }
        notice.value = if (isKnown) {
            SourcesNotice(UiText(Res.string.sources_already_added, paths.name(picked.path.value)))
        } else {
            null
        }
        if (isKnown) return
        sources.addDirectory(picked.path, picked.repositoryRoot)
            .onSuccess { runner.syncWhenFree(setOf(SourceId.Directory(picked.path))) }
            .showFailure()
    }

    private suspend fun remove(id: SourceId.Directory) {
        val source = sources.sources.first().firstOrNull { it.id == id } ?: return
        val backup = Removed(
            source = source,
            ownChoice = sources.selection.first().perSource[id],
            items = items.items.first().filter { it.source == id },
        )
        val result = sources.removeDirectory(id)
        if (result is Result.Error) return showError(result.error.toUiText())
        removed = backup
        notice.value = SourcesNotice(
            text = UiText(Res.string.sources_removed, paths.name(id.path.value)),
            canUndo = true,
        )
    }

    private suspend fun undo() {
        val backup = removed ?: return
        val id = backup.source.id as? SourceId.Directory ?: return
        removed = null
        notice.value = null
        sources.addDirectory(id.path, backup.source.repositoryRoot).showFailure()
        backup.ownChoice?.let { sources.setOwnChoice(id, it).showFailure() }
        items.replaceItems(id, backup.items).showFailure()
        runner.syncWhenFree(setOf(id))
    }

    private fun EmptyResult<DataError.Local>.showFailure() {
        onFailure { showError(it.toUiText()) }
    }

    private fun showError(text: UiText) {
        notice.value = SourcesNotice(text, isError = true)
    }

    private fun toState(
        all: List<Source>,
        selection: AgentSelection,
        detections: Map<SourceId, Detection>,
        notice: SourcesNotice?,
    ): SourcesState {
        val known = AgentCatalogue.entries.map { it.agent }
        val found = all.flatMap { detections[it.id].folders() }.map { it.agent }.toSet()
        return SourcesState(
            isLoading = all.any { it.id !in detections },
            agents = known.filter { it.id in found }
                .map { AgentChoiceUi(it.id, it.name, isSelected = it.id in selection.global) },
            sources = all.map { source ->
                val detection = detections[source.id]
                val chosen = selection.agentsFor(source.id)
                val agents = detection?.let { known.filter { agent -> agent.id in it.folders().map(DetectedFolder::agent) } }
                SourceUi(
                    id = source.id,
                    name = (source.id as? SourceId.Directory)?.let { paths.name(it.path.value) }.orEmpty(),
                    paths = when (val id = source.id) {
                        SourceId.Global -> detection.folders().map { paths.short(it.path.value) }
                        is SourceId.Directory -> listOf(paths.short(id.path.value))
                    },
                    agents = agents?.map { AgentChoiceUi(it.id, it.name, isSelected = it.id in chosen) },
                    hasOwnChoice = !selection.followsGlobal(source.id),
                    problem = (detection as? Result.Error)?.error?.toUiText(),
                )
            },
            notice = notice,
        )
    }

    private fun Detection?.folders(): List<DetectedFolder> = (this as? Result.Success)?.data.orEmpty()
}
