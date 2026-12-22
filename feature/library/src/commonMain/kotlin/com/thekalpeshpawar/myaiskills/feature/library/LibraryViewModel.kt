package com.thekalpeshpawar.myaiskills.feature.library

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.thekalpeshpawar.myaiskills.core.catalogue.AgentCatalogue
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.data.SettingsLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SummaryLocalDataSource
import com.thekalpeshpawar.myaiskills.core.handover.HandoverStatus
import com.thekalpeshpawar.myaiskills.core.handover.ImportProblem
import com.thekalpeshpawar.myaiskills.core.handover.ImportReport
import com.thekalpeshpawar.myaiskills.core.handover.RefusalReason
import com.thekalpeshpawar.myaiskills.core.handover.SKILL_COMMAND
import com.thekalpeshpawar.myaiskills.core.handover.SKILL_NAME
import com.thekalpeshpawar.myaiskills.core.handover.SKILL_PAGE
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.ItemGroup
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.model.OverrideMark
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.scan.ReadFailure
import com.thekalpeshpawar.myaiskills.core.sync.Library
import com.thekalpeshpawar.myaiskills.core.sync.LibraryObserver
import com.thekalpeshpawar.myaiskills.core.sync.ScanProgress
import com.thekalpeshpawar.myaiskills.core.sync.SourceFailure
import com.thekalpeshpawar.myaiskills.core.sync.SourceReport
import com.thekalpeshpawar.myaiskills.core.sync.SyncRunner
import com.thekalpeshpawar.myaiskills.core.sync.SyncState
import com.thekalpeshpawar.myaiskills.core.ui.DisplayPaths
import com.thekalpeshpawar.myaiskills.core.ui.SystemActions
import com.thekalpeshpawar.myaiskills.core.ui.UiText
import com.thekalpeshpawar.myaiskills.core.ui.toUiText
import com.thekalpeshpawar.myaiskills.feature.library.resources.Res
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_broken_link
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_copy_failed
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_export_failed
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_import_permission
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_import_refused
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_import_unreadable
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_import_version
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_page_failed
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

private val copiedTime = 2.seconds
private val whitespace = Regex("""\s+""")

/** Shows everything that is installed, searches it and starts syncs. */
class LibraryViewModel(
    library: LibraryObserver,
    summaries: SummaryLocalDataSource,
    private val settings: SettingsLocalDataSource,
    private val runner: SyncRunner,
    private val paths: DisplayPaths,
    handover: HandoverStatus,
    private val system: SystemActions,
) : ViewModel() {
    private data class Content(
        val library: Library,
        val summaries: Map<ContentFingerprint, String>,
        val problems: List<UiText>,
        val collapsed: Set<SourceId>,
    )

    private data class Choices(
        val selected: ItemId? = null,
        val filter: LibraryFilter = LibraryFilter(),
        val isCommandCopied: Boolean = false,
        val failure: UiText? = null,
    )

    private val choices = MutableStateFlow(Choices())
    private var copiedJob: Job? = null

    private val content: Flow<Content> = combine(
        library.library,
        summaries.summaries,
        handover.exportProblem,
        handover.importReport,
        settings.collapsedSources,
    ) { items, written, exportProblem, report, collapsed ->
        val problems = listOfNotNull(
            exportProblem?.let { UiText(Res.string.library_export_failed, it.toUiText()) },
            report?.toUiText(),
        )
        Content(items, written.associate { it.fingerprint to it.text }, problems, collapsed)
    }

    val state: StateFlow<LibraryState> =
        combine(content, runner.state, runner.progress, choices, ::toState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LibraryState())

    /** The typed search, without the delay that filtering adds to [state]. */
    val query: StateFlow<String> =
        choices.map { it.filter.query }.stateIn(viewModelScope, SharingStarted.Eagerly, "")

    fun onAction(action: LibraryAction) {
        when (action) {
            LibraryAction.OnSyncAllClick -> runner.sync()
            is LibraryAction.OnSyncClick -> runner.sync(action.source)
            is LibraryAction.OnGroupToggle -> saveCollapsed(action.source, action.isCollapsed)
            is LibraryAction.OnItemClick -> choices.update { it.copy(selected = action.id) }
            LibraryAction.OnCloseItem -> choices.update { it.copy(selected = null) }
            is LibraryAction.OnQueryChange -> changeFilter { it.copy(query = action.query) }
            is LibraryAction.OnTypeSelect -> changeFilter { it.copy(type = action.type) }
            is LibraryAction.OnAgentSelect -> changeFilter { it.copy(agent = action.agent) }
            is LibraryAction.OnSourceSelect -> changeFilter { it.copy(source = action.source) }
            LibraryAction.OnClearFilterClick -> changeFilter { LibraryFilter() }
            LibraryAction.OnCopyCommandClick -> copyCommand()
            LibraryAction.OnGetSkillClick -> openSkillPage()
        }
    }

    private fun saveCollapsed(source: SourceId, isCollapsed: Boolean) {
        viewModelScope.launch {
            val result = settings.saveCollapsed(source, isCollapsed)
            choices.update { it.copy(failure = (result as? Result.Error)?.error?.toUiText()) }
        }
    }

    private fun openSkillPage() {
        viewModelScope.launch {
            val isOpen = system.openPage(SKILL_PAGE)
            choices.update { it.copy(failure = if (isOpen) null else UiText(Res.string.library_page_failed)) }
        }
    }

    private fun copyCommand() {
        copiedJob?.cancel()
        copiedJob = viewModelScope.launch {
            val isCopied = system.copyText(SKILL_COMMAND)
            choices.update { it.copy(isCommandCopied = isCopied, failure = if (isCopied) null else UiText(Res.string.library_copy_failed)) }
            delay(copiedTime)
            choices.update { it.copy(isCommandCopied = false) }
        }
    }

    private fun changeFilter(change: (LibraryFilter) -> LibraryFilter) {
        choices.update { it.copy(filter = change(it.filter)) }
    }

    private fun toState(
        content: Content,
        sync: SyncState,
        progress: ScanProgress?,
        choices: Choices,
    ): LibraryState {
        val library = content.library
        val options = library.toOptions()
        val filter = choices.filter.limitedTo(options)
        val itemCount = library.groups.sumOf { it.items.size }
        val groups = library.groups.matching(filter, content.summaries).map { group ->
            group.toUi(
                path = (group.source as? SourceId.Directory)?.let { paths.short(it.path.value) },
                overrides = library.overrides,
                summaries = content.summaries,
                report = sync.reports[group.source],
                isCollapsed = !filter.isActive && group.source in content.collapsed,
                isSyncing = sync.isRunning && progress?.current == group.source,
            )
        }
        return LibraryState(
            isLoading = false,
            isNothingFound = !sync.isRunning && sync.reports.isNotEmpty() && itemCount == 0,
            groups = groups,
            itemCount = itemCount,
            folderCount = library.groups.size,
            filter = filter,
            options = options,
            isSyncing = sync.isRunning,
            progress = progress?.let { ProgressUi(it.current.toUiText(paths), it.finished + 1, it.total) },
            result = sync.latest.filter { it.failure == null }.ifEmpty { null }?.toResult(),
            missingSummaries = library.groups.sumOf { group -> group.items.count { it.fingerprint !in content.summaries } },
            isSkillInstalled = library.groups.any { group ->
                group.items.any { it.type == ItemType.SKILL && it.name == SKILL_NAME }
            },
            isCommandCopied = choices.isCommandCopied,
            messages = content.problems + listOfNotNull(choices.failure),
            selected = choices.selected,
        )
    }

    private fun List<SourceReport>.toResult() = SyncResultUi(
        added = sumOf { it.added.size },
        changed = sumOf { it.changed.size },
        removed = sumOf { it.removed.size },
    )

    private fun Library.toOptions(): FilterOptionsUi {
        val items = groups.flatMap { it.items }
        return FilterOptionsUi(
            types = items.map { it.type }.distinct().sorted(),
            agents = items.map { it.agent }.distinct()
                .map { AgentOptionUi(it, AgentCatalogue.nameOf(it)) }
                .sortedBy { it.name },
            sources = groups.map { SourceOptionUi(it.source, it.source.toUiText(paths)) },
        )
    }

    /** Drops choices that no longer occur in the library, for example of a removed folder. */
    private fun LibraryFilter.limitedTo(options: FilterOptionsUi) = copy(
        type = type?.takeIf { it in options.types },
        agent = agent?.takeIf { id -> options.agents.any { it.id == id } },
        source = source?.takeIf { id -> options.sources.any { it.id == id } },
    )

    private fun List<ItemGroup>.matching(
        filter: LibraryFilter,
        summaries: Map<ContentFingerprint, String>,
    ): List<ItemGroup> {
        if (!filter.isActive) return this
        val words = filter.query.split(whitespace).filter { it.isNotEmpty() }
        return filter { filter.source == null || it.source == filter.source }
            .map { group ->
                group.copy(
                    items = group.items.filter { item ->
                        val texts = listOfNotNull(item.name, item.description, summaries[item.fingerprint])
                        (filter.type == null || item.type == filter.type) &&
                            (filter.agent == null || item.agent == filter.agent) &&
                            words.all { word -> texts.any { it.contains(word, ignoreCase = true) } }
                    },
                )
            }
            .filter { it.items.isNotEmpty() }
    }

    private fun ItemGroup.toUi(
        path: String?,
        overrides: Map<ItemId, OverrideMark>,
        summaries: Map<ContentFingerprint, String>,
        report: SourceReport?,
        isCollapsed: Boolean,
        isSyncing: Boolean,
    ) = LibraryGroupUi(
        id = source,
        name = source.toUiText(paths),
        path = path,
        items = items.map { it.toUi(overrides[it.id], summaries[it.fingerprint]) },
        isCollapsed = isCollapsed,
        isSyncing = isSyncing,
        failure = report?.failure?.toUiText(),
        problems = report?.problems.orEmpty().map { ProblemUi(paths.short(it.path), it.failure.toReason()) },
    )

    private fun Item.toUi(mark: OverrideMark?, summary: String?) = LibraryItemUi(
        id = id,
        name = name,
        type = type,
        agent = AgentCatalogue.nameOf(agent),
        text = summary ?: description?.ifBlank { null } ?: (details as? ItemDetails.Hook)?.command,
        overrides = mark?.replaces.orEmpty().isNotEmpty(),
        isOverridden = mark?.replacedBy.orEmpty().isNotEmpty(),
        isLinked = isLinked,
    )

    /** Explains why summaries were not used. Outdated ones are normal after an item has changed. */
    private fun ImportReport.toUiText(): UiText? = when (val problem = problem) {
        ImportProblem.Unreadable -> UiText(Res.string.library_import_unreadable)
        ImportProblem.OtherVersion -> UiText(Res.string.library_import_version)
        ImportProblem.NoPermission -> UiText(Res.string.library_import_permission)
        is ImportProblem.Storage -> problem.error.toUiText()
        null -> if ((refused.keys - RefusalReason.OUTDATED).isEmpty()) null else UiText(Res.string.library_import_refused)
    }

    private fun ReadFailure.toReason(): UiText =
        if (this == ReadFailure.BROKEN_LINK) UiText(Res.string.library_broken_link) else toUiText()

    private fun SourceFailure.toUiText(): UiText = when (this) {
        is SourceFailure.Directory -> error.toUiText()
        is SourceFailure.Storage -> error.toUiText()
    }
}
