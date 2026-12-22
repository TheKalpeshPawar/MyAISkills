package com.thekalpeshpawar.myaiskills.feature.library

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.designsystem.AppButton
import com.thekalpeshpawar.myaiskills.core.designsystem.AppDropdown
import com.thekalpeshpawar.myaiskills.core.designsystem.AppExpander
import com.thekalpeshpawar.myaiskills.core.designsystem.AppIcons
import com.thekalpeshpawar.myaiskills.core.designsystem.AppLabel
import com.thekalpeshpawar.myaiskills.core.designsystem.AppListRow
import com.thekalpeshpawar.myaiskills.core.designsystem.AppMessage
import com.thekalpeshpawar.myaiskills.core.designsystem.AppScrollbar
import com.thekalpeshpawar.myaiskills.core.designsystem.AppSearchField
import com.thekalpeshpawar.myaiskills.core.designsystem.AppSpacing
import com.thekalpeshpawar.myaiskills.core.designsystem.AppTheme
import com.thekalpeshpawar.myaiskills.core.designsystem.MessageType
import com.thekalpeshpawar.myaiskills.core.designsystem.Tone
import com.thekalpeshpawar.myaiskills.core.designsystem.groupFrame
import com.thekalpeshpawar.myaiskills.core.handover.SKILL_COMMAND
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.scan.DirectoryError
import com.thekalpeshpawar.myaiskills.core.ui.ItemTypeLabel
import com.thekalpeshpawar.myaiskills.core.ui.UiText
import com.thekalpeshpawar.myaiskills.core.ui.label
import com.thekalpeshpawar.myaiskills.core.ui.toUiText
import com.thekalpeshpawar.myaiskills.feature.library.resources.Res
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_all_agents
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_all_folders
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_all_types
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_broken_link
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_clear
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_copied
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_copy_command
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_export_failed
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_failed
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_filter_agent
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_filter_folder
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_filter_type
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_get_skill
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_folders
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_group_empty
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_import_unreadable
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_items
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_linked
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_matches
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_no_description
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_no_results
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_nothing_found
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_open_sources
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_no_summary
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_overridden
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_overrides
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_problems
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_problems_more
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_progress
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_result
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_result_none
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_search
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_sync
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_sync_description
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val MAX_SHOWN_PROBLEMS = 3

private val minWidthForPane = 900.dp

/** Moves the scrollbar into the gap beside the list. */
private val scrollbarOffset = 17.dp

@Composable
internal fun LibraryRoot(
    itemPane: ItemPane,
    onOpenSources: () -> Unit,
    viewModel: LibraryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val query by viewModel.query.collectAsStateWithLifecycle()
    LibraryScreen(state.copy(filter = state.filter.copy(query = query)), viewModel::onAction, itemPane, onOpenSources)
}

@Composable
internal fun LibraryScreen(
    state: LibraryState,
    onAction: (LibraryAction) -> Unit,
    itemPane: ItemPane,
    onOpenSources: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isLoading) Box(modifier.fillMaxSize()) else Loaded(state, onAction, itemPane, onOpenSources, modifier)
}

@Composable
private fun Loaded(
    state: LibraryState,
    onAction: (LibraryAction) -> Unit,
    itemPane: ItemPane,
    onOpenSources: () -> Unit,
    modifier: Modifier,
) {
    val listState = rememberLazyListState()
    val focus = remember { FocusRequester() }
    var hasFocus by remember { mutableStateOf(false) }
    LaunchedEffect(state.selected) {
        if (state.selected != null && !hasFocus) focus.requestFocus()
    }
    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .onFocusChanged { hasFocus = it.hasFocus }
            .onKeyEvent { event ->
                val closes = state.selected != null && event.key == Key.Escape && event.type == KeyEventType.KeyDown
                if (closes) onAction(LibraryAction.OnCloseItem)
                closes
            }
            .focusRequester(focus)
            .focusable(),
        contentAlignment = Alignment.TopCenter,
    ) {
        val isWide = maxWidth >= minWidthForPane
        val pane: (@Composable (Modifier) -> Unit)? = state.selected?.let { id ->
            { paneModifier ->
                itemPane(
                    id,
                    { onAction(LibraryAction.OnCloseItem) },
                    { onAction(LibraryAction.OnItemClick(it)) },
                    paneModifier,
                )
            }
        }
        Column(
            modifier = Modifier.widthIn(max = 1280.dp).fillMaxSize().padding(AppSpacing.large),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.large),
        ) {
            if (pane != null && !isWide) {
                pane(Modifier)
                return@Column
            }
            Toolbar(state, onAction)
            if (state.isNothingFound) NothingFound(onOpenSources)
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.large)) {
                Box(Modifier.weight(2f)) {
                    if (state.groups.isEmpty() && state.filter.isActive) {
                        NoResults { onAction(LibraryAction.OnClearFilterClick) }
                    } else {
                        GroupList(state, onAction, listState, Modifier.fillMaxWidth())
                        AppScrollbar(listState, Modifier.align(Alignment.CenterEnd).offset(x = scrollbarOffset).fillMaxHeight())
                    }
                }
                pane?.invoke(Modifier.weight(3f))
            }
        }
    }
}

@Composable
private fun Toolbar(state: LibraryState, onAction: (LibraryAction) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, AppTheme.colors.frame),
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                AppSearchField(
                    query = state.filter.query,
                    onQueryChange = { onAction(LibraryAction.OnQueryChange(it)) },
                    placeholder = stringResource(Res.string.library_search),
                    modifier = Modifier.weight(1f).widthIn(min = 240.dp),
                )
                Filters(state.filter, state.options, onAction)
                AppLabel(countText(state))
            }
            syncText(state)?.let { text ->
                Text(text, style = MaterialTheme.typography.labelMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (state.missingSummaries > 0 && !state.isSyncing) MissingSummaries(state, onAction)
        }
    }
}

@Composable
private fun MissingSummaries(state: LibraryState, onAction: (LibraryAction) -> Unit) {
    val count = state.missingSummaries
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MutedText(
            text = pluralStringResource(Res.plurals.library_no_summary, count, count, SKILL_COMMAND),
            modifier = Modifier.weight(1f, fill = false),
        )
        AppButton(
            text = stringResource(if (state.isCommandCopied) Res.string.library_copied else Res.string.library_copy_command),
            onClick = { onAction(LibraryAction.OnCopyCommandClick) },
            icon = if (state.isCommandCopied) AppIcons.Check else AppIcons.Copy,
        )
        if (!state.isSkillInstalled) {
            AppButton(
                text = stringResource(Res.string.library_get_skill),
                onClick = { onAction(LibraryAction.OnGetSkillClick) },
                icon = AppIcons.Global,
            )
        }
    }
}

@Composable
private fun Filters(filter: LibraryFilter, options: FilterOptionsUi, onAction: (LibraryAction) -> Unit) {
    val allTypes = stringResource(Res.string.library_all_types)
    val allAgents = stringResource(Res.string.library_all_agents)
    val allFolders = stringResource(Res.string.library_all_folders)
    val width = Modifier.widthIn(max = 180.dp)
    AppDropdown(
        options = listOf(null) + options.types,
        selected = filter.type,
        onSelect = { onAction(LibraryAction.OnTypeSelect(it)) },
        optionText = { type -> type?.let { stringResource(it.label) } ?: allTypes },
        label = stringResource(Res.string.library_filter_type),
        modifier = width,
    )
    AppDropdown(
        options = listOf(null) + options.agents.map { it.id },
        selected = filter.agent,
        onSelect = { onAction(LibraryAction.OnAgentSelect(it)) },
        optionText = { id -> options.agents.firstOrNull { it.id == id }?.name ?: allAgents },
        label = stringResource(Res.string.library_filter_agent),
        modifier = width,
    )
    AppDropdown(
        options = listOf(null) + options.sources.map { it.id },
        selected = filter.source,
        onSelect = { onAction(LibraryAction.OnSourceSelect(it)) },
        optionText = { id -> options.sources.firstOrNull { it.id == id }?.name?.asString() ?: allFolders },
        label = stringResource(Res.string.library_filter_folder),
        modifier = width,
    )
}

@Composable
private fun countText(state: LibraryState): String {
    val items = itemsText(state.itemCount)
    return if (state.filter.isActive) {
        stringResource(Res.string.library_matches, state.matchCount, items)
    } else {
        pluralStringResource(Res.plurals.library_folders, state.folderCount, items, state.folderCount)
    }
}

/** Returns what the running sync reads or what the latest one changed, or null. */
@Composable
private fun syncText(state: LibraryState): String? {
    val progress = state.progress
    val result = state.result
    return when {
        progress != null ->
            stringResource(Res.string.library_progress, progress.source.asString(), progress.position, progress.total)
        result == null -> null
        result == SyncResultUi(0, 0, 0) -> stringResource(Res.string.library_result_none)
        else -> stringResource(Res.string.library_result, result.added, result.changed, result.removed)
    }
}

@Composable
private fun NothingFound(onOpenSources: () -> Unit) {
    AppMessage(stringResource(Res.string.library_nothing_found), MessageType.INFO) {
        AppButton(stringResource(Res.string.library_open_sources), onOpenSources, icon = AppIcons.AddFolder)
    }
}

@Composable
private fun NoResults(onClearClick: () -> Unit) {
    AppMessage(stringResource(Res.string.library_no_results), MessageType.INFO) {
        AppButton(stringResource(Res.string.library_clear), onClearClick, icon = AppIcons.Close)
    }
}

/** One entry of the lazy list. A group is split into several rows. */
private sealed interface ListRow {
    val key: String

    data class Header(val group: LibraryGroupUi) : ListRow {
        override val key = "header ${group.id}"
    }

    data class Entry(val item: LibraryItemUi, val isLast: Boolean) : ListRow {
        override val key = keyOf(item.id)
    }

    data class Empty(val source: SourceId) : ListRow {
        override val key = "empty $source"
    }

    companion object {
        fun keyOf(id: ItemId) = "item ${id.value}"
    }
}

private fun rowsOf(groups: List<LibraryGroupUi>): List<ListRow> = groups.flatMap { group ->
    listOf(ListRow.Header(group)) + when {
        group.isCollapsed -> emptyList()
        group.items.isEmpty() -> listOf(ListRow.Empty(group.id))
        else -> group.items.mapIndexed { index, item -> ListRow.Entry(item, isLast = index == group.items.lastIndex) }
    }
}

@Composable
private fun GroupList(
    state: LibraryState,
    onAction: (LibraryAction) -> Unit,
    listState: LazyListState,
    modifier: Modifier,
) {
    val rows = remember(state.groups) { rowsOf(state.groups) }
    val failed = state.groups.filter { it.failure != null }
    LaunchedEffect(state.selected) {
        val key = ListRow.keyOf(state.selected ?: return@LaunchedEffect)
        withFrameNanos {}
        val index = rows.indexOfFirst { it.key == key }
        if (index >= 0 && listState.layoutInfo.visibleItemsInfo.none { it.key == key }) {
            listState.scrollToItem(index + state.messages.size + if (failed.isEmpty()) 0 else 1)
        }
    }
    LazyColumn(modifier.fillMaxHeight(), listState) {
        items(state.messages.size, key = { "message $it" }) { index ->
            AppMessage(state.messages[index].asString(), MessageType.WARNING, Modifier.padding(bottom = AppSpacing.medium))
        }
        if (failed.isNotEmpty()) {
            item("failed") {
                AppMessage(
                    text = stringResource(Res.string.library_failed, failed.map { it.name.asString() }.joinToString()),
                    type = MessageType.ERROR,
                    modifier = Modifier.padding(bottom = AppSpacing.large),
                )
            }
        }
        items(rows, key = { it.key }, contentType = { it::class }) { row ->
            when (row) {
                is ListRow.Header -> GroupHeader(
                    group = row.group,
                    canCollapse = !state.filter.isActive,
                    isAnySyncing = state.isSyncing,
                    onToggle = { onAction(LibraryAction.OnGroupToggle(row.group.id, !row.group.isCollapsed)) },
                    onSyncClick = { onAction(LibraryAction.OnSyncClick(row.group.id)) },
                )
                is ListRow.Entry -> GroupRow(row.isLast) {
                    ItemRow(row.item, row.item.id == state.selected) { onAction(LibraryAction.OnItemClick(row.item.id)) }
                }
                is ListRow.Empty -> GroupRow(isLast = true) {
                    Surface(color = AppTheme.colors.panel) {
                        MutedText(stringResource(Res.string.library_group_empty), Modifier.fillMaxWidth().padding(16.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun GroupRow(isLast: Boolean, content: @Composable () -> Unit) {
    Column(
        Modifier
            .padding(bottom = if (isLast) AppSpacing.large else 0.dp)
            .groupFrame(isFirst = false, isLast = isLast),
    ) {
        content()
        if (!isLast) HorizontalDivider(color = AppTheme.colors.divider)
    }
}

@Composable
private fun GroupHeader(
    group: LibraryGroupUi,
    canCollapse: Boolean,
    isAnySyncing: Boolean,
    onToggle: () -> Unit,
    onSyncClick: () -> Unit,
) {
    val name = group.name.asString()
    val hasMessages = group.failure != null || group.problems.isNotEmpty()
    Column(
        Modifier
            .padding(bottom = if (group.isCollapsed) AppSpacing.large else 0.dp)
            .groupFrame(isFirst = true, isLast = group.isCollapsed),
    ) {
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurface,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(end = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AppExpander(
                    isOpen = !group.isCollapsed,
                    onToggle = onToggle,
                    modifier = Modifier.weight(1f),
                    enabled = canCollapse,
                    contentPadding = PaddingValues(start = 12.dp, top = 13.dp, end = 10.dp, bottom = 13.dp),
                ) {
                    Icon(
                        painter = when {
                            group.failure != null -> AppIcons.FolderMissing
                            group.id == SourceId.Global -> AppIcons.FolderOpen
                            else -> AppIcons.Folder
                        },
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = name,
                        modifier = Modifier.widthIn(max = 240.dp).semantics { heading() },
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    group.path?.let { path ->
                        Text(
                            text = path,
                            modifier = Modifier.weight(1f, fill = false),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.MiddleEllipsis,
                        )
                    }
                    Text("• ${itemsText(group.items.size)}", style = MaterialTheme.typography.labelSmall, softWrap = false)
                }
                val description = stringResource(Res.string.library_sync_description, name)
                AppButton(
                    text = stringResource(Res.string.library_sync),
                    onClick = onSyncClick,
                    modifier = Modifier.semantics { contentDescription = description },
                    icon = AppIcons.Sync,
                    enabled = !isAnySyncing || group.isSyncing,
                    isLoading = group.isSyncing,
                )
            }
        }
        if (hasMessages || !group.isCollapsed) HorizontalDivider(color = AppTheme.colors.frame)
        if (hasMessages) {
            Surface(color = AppTheme.colors.panel) {
                Column(Modifier.padding(AppSpacing.medium), verticalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
                    group.failure?.let { AppMessage(it.asString(), MessageType.ERROR) }
                    if (group.problems.isNotEmpty()) AppMessage(problemsText(group.problems), MessageType.WARNING)
                }
            }
            if (!group.isCollapsed) HorizontalDivider(color = AppTheme.colors.divider)
        }
    }
}

@Composable
private fun problemsText(problems: List<ProblemUi>): String {
    val lines = problems.take(MAX_SHOWN_PROBLEMS).map { "${it.path}: ${it.reason.asString()}" }
    val hidden = problems.size - lines.size
    val more = if (hidden > 0) listOf(stringResource(Res.string.library_problems_more, hidden)) else emptyList()
    return (listOf(stringResource(Res.string.library_problems)) + lines + more).joinToString("\n")
}

@Composable
private fun itemsText(count: Int): String = pluralStringResource(Res.plurals.library_items, count, count)

@Composable
private fun ItemRow(item: LibraryItemUi, isSelected: Boolean, onClick: () -> Unit) {
    AppListRow(isSelected, onClick) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.extraSmall),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = item.name,
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            ItemTypeLabel(item.type)
            AppLabel(item.agent, tone = Tone.BLUE)
            if (item.overrides) AppLabel(stringResource(Res.string.library_overrides), tone = Tone.AMBER)
            if (item.isOverridden) AppLabel(stringResource(Res.string.library_overridden), tone = Tone.AMBER)
            if (item.isLinked) AppLabel(stringResource(Res.string.library_linked))
        }
        MutedText(item.text ?: stringResource(Res.string.library_no_description), maxLines = 2)
    }
}

@Composable
private fun MutedText(
    text: String,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
    maxLines: Int = Int.MAX_VALUE,
) {
    Text(
        text = text,
        modifier = modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
        textAlign = textAlign,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

private fun previewDirectory(path: String) =
    SourceId.Directory(checkNotNull(DirectoryPath.parse(path, PathStyle.LINUX)))

internal val loadedPreviewState = LibraryState(
    isLoading = false,
    groups = listOf(
        LibraryGroupUi(
            id = SourceId.Global,
            name = UiText.plain("Global"),
            path = null,
            items = listOf(
                LibraryItemUi(
                    ItemId("1"), "code-review", ItemType.SKILL, "Claude Code",
                    "Reviews staged diffs for logic bugs, edge cases, and style consistency before committing.",
                    overrides = true,
                ),
                LibraryItemUi(
                    ItemId("2"), "git-commit", ItemType.COMMAND, "OpenCode",
                    "Generates conventional commit messages from staged changes with scope detection.",
                ),
                LibraryItemUi(ItemId("3"), "doc-summarizer", ItemType.PLUGIN, "OpenCode", text = null),
                LibraryItemUi(ItemId("4"), "Stop: notify-send", ItemType.HOOK, "Claude Code", "notify-send Done", isLinked = true),
            ),
        ),
        LibraryGroupUi(
            id = previewDirectory("/work/weather-app"),
            name = UiText.plain("weather-app"),
            path = "~/projects/weather-app",
            items = listOf(
                LibraryItemUi(
                    ItemId("5"), "code-review", ItemType.SKILL, "Claude Code",
                    "Project-specific reviewer enforcing forecast API schema validation and unit test coverage. " +
                        "It also checks the naming of fixtures, the age of recorded answers, the handling of time zones " +
                        "and the limits of every endpoint, and it explains each finding with a link to the rule.",
                    isOverridden = true,
                ),
                LibraryItemUi(ItemId("6"), "test-writer", ItemType.AGENT, "OpenCode", "Generates tests for components.", isLinked = true),
            ),
        ),
        LibraryGroupUi(previewDirectory("/work/notes"), UiText.plain("notes"), "~/projects/notes", emptyList()),
    ),
    options = FilterOptionsUi(
        types = ItemType.entries,
        agents = listOf(AgentOptionUi(AgentId("claude"), "Claude Code"), AgentOptionUi(AgentId("opencode"), "OpenCode")),
        sources = listOf(SourceOptionUi(SourceId.Global, UiText.plain("Global"))),
    ),
    result = SyncResultUi(added = 3, changed = 1, removed = 0),
    missingSummaries = 3,
)

internal val messagesPreviewState = loadedPreviewState.copy(
    messages = listOf(
        UiText(Res.string.library_import_unreadable),
        UiText(Res.string.library_export_failed, DataError.Local.NO_PERMISSION.toUiText()),
    ),
    isCommandCopied = true,
)

internal val syncingPreviewState = loadedPreviewState.copy(
    groups = loadedPreviewState.groups.mapIndexed { index, group ->
        when (index) {
            0 -> group.copy(
                problems = listOf(ProblemUi("~/.claude/skills/old-link", UiText(Res.string.library_broken_link))),
            )
            1 -> group.copy(isSyncing = true)
            else -> group.copy(failure = DirectoryError.NOT_FOUND.toUiText())
        }
    },
    isSyncing = true,
    progress = ProgressUi(UiText.plain("weather-app"), position = 2, total = 3),
)

internal val collapsedPreviewState = syncingPreviewState.copy(
    groups = syncingPreviewState.groups.mapIndexed { index, group -> group.copy(isCollapsed = index != 1) },
)

internal val searchPreviewState = loadedPreviewState.copy(
    groups = loadedPreviewState.groups.take(2).map { it.copy(items = it.items.take(1)) },
    filter = LibraryFilter(query = "review", type = ItemType.SKILL),
)

internal val noResultsPreviewState = loadedPreviewState.copy(
    groups = emptyList(),
    filter = LibraryFilter(query = "teapot", agent = AgentId("claude")),
)

internal val nothingFoundPreviewState = LibraryState(
    isLoading = false,
    isNothingFound = true,
    groups = listOf(loadedPreviewState.groups.first().copy(items = emptyList())),
)

@Composable
internal fun LibraryPreview(state: LibraryState, darkTheme: Boolean) {
    AppTheme(darkTheme) {
        Surface {
            LibraryScreen(
                state = state,
                onAction = {},
                itemPane = { id, _, _, modifier ->
                    Surface(modifier.fillMaxSize(), border = BorderStroke(1.dp, AppTheme.colors.frame)) {
                        Text("Item ${id.value}", Modifier.padding(16.dp))
                    }
                },
                onOpenSources = {},
            )
        }
    }
}

@Preview(name = "Loaded, light", widthDp = 1280, heightDp = 860)
@Composable
private fun LoadedLightPreview() = LibraryPreview(loadedPreviewState, darkTheme = false)

@Preview(name = "Loaded, dark", widthDp = 1280, heightDp = 860)
@Composable
private fun LoadedDarkPreview() = LibraryPreview(loadedPreviewState, darkTheme = true)

@Preview(name = "Item open", widthDp = 1280, heightDp = 860)
@Composable
private fun SelectedPreview() = LibraryPreview(loadedPreviewState.copy(selected = ItemId("1")), darkTheme = false)

@Preview(name = "Syncing with problems", widthDp = 1280, heightDp = 860)
@Composable
private fun SyncingPreview() = LibraryPreview(syncingPreviewState, darkTheme = false)

@Preview(name = "Collapsed groups", widthDp = 1280, heightDp = 860)
@Composable
private fun CollapsedPreview() = LibraryPreview(collapsedPreviewState, darkTheme = false)

@Preview(name = "Problems with summaries", widthDp = 1280, heightDp = 860)
@Composable
private fun MessagesPreview() = LibraryPreview(messagesPreviewState, darkTheme = false)

@Preview(name = "Search", widthDp = 1280, heightDp = 860)
@Composable
private fun SearchPreview() = LibraryPreview(searchPreviewState, darkTheme = false)

@Preview(name = "No results", widthDp = 1280, heightDp = 400)
@Composable
private fun NoResultsPreview() = LibraryPreview(noResultsPreviewState, darkTheme = false)

@Preview(name = "Nothing found", widthDp = 1280, heightDp = 860)
@Composable
private fun NothingFoundPreview() = LibraryPreview(nothingFoundPreviewState, darkTheme = false)

@Preview(name = "Narrow", widthDp = 600, heightDp = 860)
@Composable
private fun NarrowPreview() = LibraryPreview(loadedPreviewState, darkTheme = false)
