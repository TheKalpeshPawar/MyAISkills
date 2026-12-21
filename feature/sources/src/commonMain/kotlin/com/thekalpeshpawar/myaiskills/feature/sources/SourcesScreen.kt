package com.thekalpeshpawar.myaiskills.feature.sources

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thekalpeshpawar.myaiskills.core.designsystem.AppButton
import com.thekalpeshpawar.myaiskills.core.designsystem.AppCheckbox
import com.thekalpeshpawar.myaiskills.core.designsystem.AppExpander
import com.thekalpeshpawar.myaiskills.core.designsystem.AppIcons
import com.thekalpeshpawar.myaiskills.core.designsystem.AppLabel
import com.thekalpeshpawar.myaiskills.core.designsystem.AppMessage
import com.thekalpeshpawar.myaiskills.core.designsystem.AppPanel
import com.thekalpeshpawar.myaiskills.core.designsystem.AppScrollbar
import com.thekalpeshpawar.myaiskills.core.designsystem.AppSpacing
import com.thekalpeshpawar.myaiskills.core.designsystem.AppTheme
import com.thekalpeshpawar.myaiskills.core.designsystem.ButtonStyle
import com.thekalpeshpawar.myaiskills.core.designsystem.MessageType
import com.thekalpeshpawar.myaiskills.core.designsystem.Tone
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.scan.DirectoryError
import com.thekalpeshpawar.myaiskills.core.ui.UiText
import com.thekalpeshpawar.myaiskills.core.ui.toUiText
import com.thekalpeshpawar.myaiskills.feature.sources.resources.Res
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_active
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_active_none
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_add
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_advanced
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_advanced_text
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_agents_count
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_agents_none
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_agents_text
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_agents_title
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_folders_count
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_folders_empty
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_folders_text
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_folders_title
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_follow
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_follows
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_found
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_found_none
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_global
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_missing
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_own_choice
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_remove
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_remove_description
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_removed
import com.thekalpeshpawar.myaiskills.feature.sources.resources.sources_undo
import io.github.vinceglb.filekit.dialogs.compose.rememberDirectoryPickerLauncher
import io.github.vinceglb.filekit.path
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun SourcesRoot(viewModel: SourcesViewModel = koinViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val picker = rememberDirectoryPickerLauncher(
        onError = { viewModel.onAction(SourcesAction.OnPickerFailure) },
    ) { directory ->
        if (directory != null) viewModel.onAction(SourcesAction.OnDirectoryPick(directory.path))
    }
    SourcesScreen(state, onAction = viewModel::onAction, onAddClick = { picker.launch() })
}

@Composable
internal fun SourcesScreen(
    state: SourcesState,
    onAction: (SourcesAction) -> Unit,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val listState = rememberLazyListState()
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier.widthIn(max = 1280.dp).fillMaxWidth(),
            state = listState,
            contentPadding = PaddingValues(AppSpacing.large),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.medium),
        ) {
            state.notice?.let { notice -> item("notice") { Notice(notice, onAction) } }
            item("agents") { AgentsPanel(state, onAction) }
            item("folders") { FoldersHeader(state.directoryCount, onAddClick) }
            items(state.sources, key = { it.id.toString() }) { source ->
                SourcePanel(source, onAction)
            }
            if (state.directoryCount == 0) {
                item("empty") { AppMessage(stringResource(Res.string.sources_folders_empty), MessageType.INFO) }
            }
        }
        AppScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

@Composable
private fun Notice(notice: SourcesNotice, onAction: (SourcesAction) -> Unit) {
    AppMessage(
        text = notice.text.asString(),
        type = if (notice.isError) MessageType.ERROR else MessageType.INFO,
        action = if (!notice.canUndo) null else {
            {
                AppButton(
                    text = stringResource(Res.string.sources_undo),
                    onClick = { onAction(SourcesAction.OnUndoClick) },
                    icon = AppIcons.Reset,
                )
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AgentsPanel(state: SourcesState, onAction: (SourcesAction) -> Unit) {
    AppPanel(
        header = {
            TitleAndText(
                title = stringResource(Res.string.sources_agents_title),
                text = stringResource(Res.string.sources_agents_text),
                modifier = Modifier.weight(1f),
            )
            if (state.agents.isNotEmpty()) {
                val selected = state.agents.count { it.isSelected }
                AppLabel(stringResource(Res.string.sources_agents_count, selected, state.agents.size))
            }
        },
    ) {
        if (state.agents.isEmpty() && !state.isLoading) {
            BodyText(stringResource(Res.string.sources_agents_none), Modifier.padding(AppSpacing.medium))
            return@AppPanel
        }
        FlowRow(
            modifier = Modifier.fillMaxWidth().padding(AppSpacing.medium),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.agents.forEach { agent ->
                Surface(
                    modifier = Modifier.widthIn(min = 180.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, AppTheme.colors.frame),
                ) {
                    AppCheckbox(
                        text = agent.name,
                        isChecked = agent.isSelected,
                        onCheckedChange = { onAction(SourcesAction.OnAgentToggle(agent.id, it)) },
                        modifier = Modifier.padding(12.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun FoldersHeader(count: Int, onAddClick: () -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, AppTheme.colors.frame),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            TitleAndText(
                title = stringResource(Res.string.sources_folders_title),
                text = stringResource(Res.string.sources_folders_text),
                modifier = Modifier.weight(1f),
            )
            AppLabel(pluralStringResource(Res.plurals.sources_folders_count, count, count))
            AppButton(
                text = stringResource(Res.string.sources_add),
                onClick = onAddClick,
                style = ButtonStyle.PRIMARY,
                icon = AppIcons.AddFolder,
            )
        }
    }
}

@Composable
private fun SourcePanel(source: SourceUi, onAction: (SourcesAction) -> Unit) {
    val id = source.id
    val name = if (id == SourceId.Global) stringResource(Res.string.sources_global) else source.name
    AppPanel(
        isError = source.problem != null,
        header = {
            Icon(
                painter = when {
                    id == SourceId.Global -> AppIcons.Global
                    source.problem != null -> AppIcons.FolderMissing
                    source.hasOwnChoice -> AppIcons.FolderCustom
                    else -> AppIcons.Folder
                },
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(name, style = MaterialTheme.typography.titleMedium, softWrap = false)
            Text(
                text = source.paths.joinToString("   "),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.MiddleEllipsis,
            )
            if (source.problem != null) AppLabel(stringResource(Res.string.sources_missing), tone = Tone.RED)
            if (source.hasOwnChoice) AppLabel(stringResource(Res.string.sources_own_choice), tone = Tone.AMBER)
            if (id is SourceId.Directory) {
                val description = stringResource(Res.string.sources_remove_description, name)
                AppButton(
                    text = stringResource(Res.string.sources_remove),
                    onClick = { onAction(SourcesAction.OnRemoveClick(id)) },
                    modifier = Modifier.semantics { contentDescription = description },
                    icon = AppIcons.Remove,
                )
            }
        },
    ) {
        if (source.problem != null) {
            AppMessage(source.problem.asString(), MessageType.ERROR, Modifier.padding(AppSpacing.medium))
            return@AppPanel
        }
        SourceAgents(source, onAction)
    }
}

@Composable
private fun SourceAgents(source: SourceUi, onAction: (SourcesAction) -> Unit) {
    val agents = source.agents ?: return
    var isOpen by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(AppSpacing.medium), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (agents.isEmpty()) {
            BodyText(stringResource(Res.string.sources_found_none))
            return@Column
        }
        FoundAgents(source, agents, onFollowClick = { onAction(SourcesAction.OnFollowClick(source.id)) })
        HorizontalDivider(color = AppTheme.colors.divider)
        AppExpander(stringResource(Res.string.sources_advanced), isOpen, onToggle = { isOpen = !isOpen })
        if (isOpen) {
            OwnAgents(agents) { id, isSelected -> onAction(SourcesAction.OnOwnAgentToggle(source.id, id, isSelected)) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FoundAgents(source: SourceUi, agents: List<AgentChoiceUi>, onFollowClick: () -> Unit) {
    val shown = if (source.hasOwnChoice) agents.filter { it.isSelected } else agents
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.small),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(
                when {
                    !source.hasOwnChoice -> Res.string.sources_found
                    shown.isEmpty() -> Res.string.sources_active_none
                    else -> Res.string.sources_active
                },
            ),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        shown.forEach { AppLabel(it.name, tone = Tone.BLUE) }
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            if (source.hasOwnChoice) {
                AppButton(stringResource(Res.string.sources_follow), onFollowClick, icon = AppIcons.Reset)
            } else {
                Text(
                    text = stringResource(Res.string.sources_follows),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OwnAgents(agents: List<AgentChoiceUi>, onToggle: (AgentId, Boolean) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, AppTheme.colors.frame),
    ) {
        Column(Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            BodyText(stringResource(Res.string.sources_advanced_text))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.large),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.small),
            ) {
                agents.forEach { agent ->
                    AppCheckbox(agent.name, agent.isSelected, onCheckedChange = { onToggle(agent.id, it) })
                }
            }
        }
    }
}

@Composable
private fun TitleAndText(title: String, text: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(title, style = MaterialTheme.typography.headlineSmall)
        Text(
            text = text,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun BodyText(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        modifier = modifier,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
}

private fun previewDirectory(path: String) =
    SourceId.Directory(checkNotNull(DirectoryPath.parse(path, PathStyle.LINUX)))

private val previewAgents = listOf(
    AgentChoiceUi(AgentId("claude"), "Claude Code", isSelected = true),
    AgentChoiceUi(AgentId("opencode"), "OpenCode", isSelected = true),
    AgentChoiceUi(AgentId("grok"), "Grok", isSelected = false),
)

internal val loadedPreviewState = SourcesState(
    isLoading = false,
    agents = previewAgents,
    sources = listOf(
        SourceUi(
            id = SourceId.Global,
            name = "",
            paths = listOf("~/.claude", "~/.config/opencode", "~/.grok"),
            agents = previewAgents,
        ),
        SourceUi(
            id = previewDirectory("/work/weather-app"),
            name = "weather-app",
            paths = listOf("~/projects/weather-app"),
            agents = previewAgents.take(1),
        ),
        SourceUi(
            id = previewDirectory("/work/shop-backend"),
            name = "shop-backend",
            paths = listOf("~/projects/shop-backend"),
            agents = previewAgents,
            hasOwnChoice = true,
        ),
        SourceUi(
            id = previewDirectory("/work/notes"),
            name = "notes",
            paths = listOf("~/a/very/long/path/that/does/not/fit/into/one/line/of/the/window/because/it/is/so/deep/notes"),
            agents = emptyList(),
        ),
        SourceUi(
            id = previewDirectory("/work/old-dashboard"),
            name = "old-dashboard",
            paths = listOf("~/projects/old-dashboard"),
            agents = emptyList(),
            problem = DirectoryError.NOT_FOUND.toUiText(),
        ),
    ),
    notice = SourcesNotice(UiText(Res.string.sources_removed, "blog"), canUndo = true),
)

internal val emptyPreviewState = SourcesState(
    isLoading = false,
    sources = listOf(SourceUi(SourceId.Global, name = "", paths = emptyList(), agents = emptyList())),
)

@Composable
internal fun SourcesPreview(state: SourcesState, darkTheme: Boolean) {
    AppTheme(darkTheme) { Surface { SourcesScreen(state, onAction = {}, onAddClick = {}) } }
}

@Preview(name = "Loaded, light", widthDp = 1100, heightDp = 900)
@Composable
private fun LoadedLightPreview() = SourcesPreview(loadedPreviewState, darkTheme = false)

@Preview(name = "Loaded, dark", widthDp = 1100, heightDp = 900)
@Composable
private fun LoadedDarkPreview() = SourcesPreview(loadedPreviewState, darkTheme = true)

@Preview(name = "Nothing found", widthDp = 1100, heightDp = 600)
@Composable
private fun EmptyPreview() = SourcesPreview(emptyPreviewState, darkTheme = false)

@Preview(name = "Narrow", widthDp = 600, heightDp = 900)
@Composable
private fun NarrowPreview() = SourcesPreview(loadedPreviewState, darkTheme = false)
