package com.thekalpeshpawar.myaiskills.feature.itemdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thekalpeshpawar.myaiskills.core.catalogue.AgentCatalogue
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.data.SummaryLocalDataSource
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.OverrideMark
import com.thekalpeshpawar.myaiskills.core.model.Summary
import com.thekalpeshpawar.myaiskills.core.scan.ItemContentReader
import com.thekalpeshpawar.myaiskills.core.sync.Library
import com.thekalpeshpawar.myaiskills.core.sync.LibraryObserver
import com.thekalpeshpawar.myaiskills.core.ui.DisplayPaths
import com.thekalpeshpawar.myaiskills.core.ui.SystemActions
import com.thekalpeshpawar.myaiskills.core.ui.UiText
import com.thekalpeshpawar.myaiskills.core.ui.toUiText
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.Res
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_copy_failed
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_open_failed
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val copiedTime = 2.seconds

/** Shows everything about one item. */
@OptIn(ExperimentalCoroutinesApi::class)
class ItemDetailViewModel(
    library: LibraryObserver,
    private val summaries: SummaryLocalDataSource,
    private val contents: ItemContentReader,
    private val paths: DisplayPaths,
    private val system: SystemActions,
) : ViewModel() {
    private data class Feedback(val notice: UiText? = null, val isPathCopied: Boolean = false)

    private data class Found(val item: Item, val mark: OverrideMark, val related: Map<ItemId, Item>)

    private val shown = MutableStateFlow<ItemId?>(null)
    private val feedback = MutableStateFlow(Feedback())
    private var copiedJob: Job? = null

    private val details: Flow<ItemDetailState> = shown.filterNotNull().flatMapLatest { id ->
        library.library.map { it.find(id) }.distinctUntilChanged().flatMapLatest { found ->
            if (found == null) flowOf(ItemDetailState(isLoading = false)) else detailsOf(found)
        }
    }

    val state: StateFlow<ItemDetailState> =
        combine(details, feedback) { state, feedback ->
            state.copy(notice = feedback.notice, isPathCopied = feedback.isPathCopied)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ItemDetailState())

    fun show(id: ItemId) {
        if (shown.value == id) return
        copiedJob?.cancel()
        feedback.value = Feedback()
        shown.value = id
    }

    fun onAction(action: ItemDetailAction) {
        val path = state.value.item?.path ?: return
        viewModelScope.launch {
            when (action) {
                ItemDetailAction.OnCopyPathClick -> copy(path)
                ItemDetailAction.OnOpenFolderClick -> {
                    val isOpen = system.openFolder(path)
                    feedback.value = Feedback(if (isOpen) null else UiText(Res.string.itemdetail_open_failed))
                }
            }
        }
    }

    private suspend fun copy(path: String) {
        if (!system.copyText(path)) {
            feedback.value = Feedback(UiText(Res.string.itemdetail_copy_failed))
            return
        }
        copiedJob?.cancel()
        feedback.value = Feedback(isPathCopied = true)
        copiedJob = viewModelScope.launch {
            delay(copiedTime)
            feedback.update { it.copy(isPathCopied = false) }
        }
    }

    private fun Library.find(id: ItemId): Found? {
        val items = groups.flatMap { it.items }.associateBy { it.id }
        val item = items[id] ?: return null
        val mark = overrides[id] ?: OverrideMark()
        return Found(item, mark, (mark.replaces + mark.replacedBy).mapNotNull(items::get).associateBy { it.id })
    }

    private fun detailsOf(found: Found): Flow<ItemDetailState> {
        val file = found.item.contentFile()
        val content: Flow<ContentUi> = flow {
            emit(ContentUi.Loading)
            emit(
                when (val result = contents.read(found.item, file)) {
                    is Result.Error -> ContentUi.Failure(result.error.toUiText())
                    is Result.Success -> ContentUi.Text(result.data.text, result.data.isCut)
                },
            )
        }
        return combine(summaryOf(found.item.id, found.item.fingerprint), content) { summary, text ->
            ItemDetailState(isLoading = false, item = found.toUi(summary, file), content = text)
        }
    }

    private fun summaryOf(id: ItemId, fingerprint: ContentFingerprint): Flow<Summary?> = flow {
        emitAll(
            summaries.summaries.map { all ->
                all.firstOrNull { it.fingerprint == fingerprint }
                    ?: (summaries.getLastSummary(id) as? Result.Success)?.data
            }.distinctUntilChanged(),
        )
    }

    /** Returns the script of a hook, because its command is shown among its facts. */
    private fun Item.contentFile(): String =
        if (details is ItemDetails.Hook) {
            fingerprint.files.keys.firstOrNull { it != fingerprint.mainFile } ?: fingerprint.mainFile
        } else {
            fingerprint.mainFile
        }

    private fun Found.toUi(summary: Summary?, file: String): ItemDetailUi {
        val hook = item.details as? ItemDetails.Hook
        return ItemDetailUi(
            id = item.id,
            name = item.name,
            type = item.type,
            agent = AgentCatalogue.nameOf(item.agent),
            path = item.path,
            shownPath = paths.short(item.path),
            shownOriginalPath = item.originalPath?.let(paths::short),
            description = item.description,
            summary = summary?.text,
            summaryAgent = summary?.writer,
            summaryModel = summary?.model,
            isSummaryOld = summary != null && summary.fingerprint != item.fingerprint,
            version = (item.details as? ItemDetails.Plugin)?.version,
            hook = hook?.let { HookUi(it.event, it.matcher, it.command, it.scriptPath?.let(paths::short)) },
            replaces = mark.replaces.mapNotNull { it.toRelated(this) },
            replacedBy = mark.replacedBy.mapNotNull { it.toRelated(this) },
            contentFile = file,
        )
    }

    private fun ItemId.toRelated(found: Found): RelatedItemUi? =
        found.related[this]?.let { RelatedItemUi(it.id, it.source.toUiText(paths)) }
}
