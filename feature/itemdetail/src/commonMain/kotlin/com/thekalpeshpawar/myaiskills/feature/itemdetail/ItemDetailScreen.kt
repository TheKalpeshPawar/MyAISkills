package com.thekalpeshpawar.myaiskills.feature.itemdetail

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thekalpeshpawar.myaiskills.core.designsystem.AppButton
import com.thekalpeshpawar.myaiskills.core.designsystem.AppIconButton
import com.thekalpeshpawar.myaiskills.core.designsystem.AppIcons
import com.thekalpeshpawar.myaiskills.core.designsystem.AppLabel
import com.thekalpeshpawar.myaiskills.core.designsystem.AppMessage
import com.thekalpeshpawar.myaiskills.core.designsystem.AppScrollbar
import com.thekalpeshpawar.myaiskills.core.designsystem.AppSpacing
import com.thekalpeshpawar.myaiskills.core.designsystem.AppTheme
import com.thekalpeshpawar.myaiskills.core.designsystem.MessageType
import com.thekalpeshpawar.myaiskills.core.designsystem.Tone
import com.thekalpeshpawar.myaiskills.core.handover.SKILL_COMMAND
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.scan.ReadFailure
import com.thekalpeshpawar.myaiskills.core.ui.ItemTypeLabel
import com.thekalpeshpawar.myaiskills.core.ui.UiText
import com.thekalpeshpawar.myaiskills.core.ui.toUiText
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.Res
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_close
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_command
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_copied
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_copy
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_cut
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_description
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_empty
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_event
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_linked
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_location
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_matcher
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_missing
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_open
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_original
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_replaced
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_replaces
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_script
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_show_other
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_stored
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_summary
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_summary_by
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_summary_by_model
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_summary_none
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_summary_old
import com.thekalpeshpawar.myaiskills.feature.itemdetail.resources.itemdetail_version
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private const val LINES_PER_BLOCK = 100

private val minContentHeight = 200.dp

/** The space between the title of a file and its content. */
private val gap = 6.dp

/** Shows one item, beside a list or as a screen of its own. */
@Composable
fun ItemDetailPane(
    itemId: ItemId,
    onClose: () -> Unit,
    onOpenItem: (ItemId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val viewModel: ItemDetailViewModel = koinViewModel()
    LaunchedEffect(itemId) { viewModel.show(itemId) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    ItemDetailScreen(state, viewModel::onAction, onClose, onOpenItem, modifier)
}

@Composable
internal fun ItemDetailScreen(
    state: ItemDetailState,
    onAction: (ItemDetailAction) -> Unit,
    onClose: () -> Unit,
    onOpenItem: (ItemId) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = AppTheme.colors.panel,
        border = BorderStroke(1.dp, AppTheme.colors.frame),
    ) {
        Column(Modifier.padding(1.dp)) {
            Header(state.item, onClose)
            HorizontalDivider(color = AppTheme.colors.frame)
            when {
                state.item != null -> Details(state.item, state, onAction, onOpenItem)
                !state.isLoading -> AppMessage(
                    text = stringResource(Res.string.itemdetail_missing),
                    type = MessageType.INFO,
                    modifier = Modifier.padding(AppSpacing.medium),
                )
            }
        }
    }
}

@Composable
private fun Header(item: ItemDetailUi?, onClose: () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHighest) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.extraSmall),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                if (item != null) {
                    Text(
                        text = item.name,
                        modifier = Modifier.semantics { heading() },
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    ItemTypeLabel(item.type)
                    AppLabel(item.agent, tone = Tone.BLUE)
                    if (item.shownOriginalPath != null) AppLabel(stringResource(Res.string.itemdetail_linked))
                }
            }
            AppIconButton(AppIcons.Close, stringResource(Res.string.itemdetail_close), onClose)
        }
    }
}

@Composable
private fun Details(
    item: ItemDetailUi,
    state: ItemDetailState,
    onAction: (ItemDetailAction) -> Unit,
    onOpenItem: (ItemId) -> Unit,
) {
    val listState = remember(item.id) { LazyListState() }
    val blocks = remember(state.content) {
        (state.content as? ContentUi.Text)?.text?.lines()?.chunked(LINES_PER_BLOCK) { it.joinToString("\n") }.orEmpty()
    }
    BoxWithConstraints {
        val visibleHeight = maxHeight - AppSpacing.medium * 2
        SelectionContainer {
            LazyColumn(
                state = listState,
                contentPadding = PaddingValues(AppSpacing.medium),
            ) {
                item(item.id.value) {
                    FillingColumn(
                        visibleHeight = visibleHeight,
                        above = {
                            Facts(item, state, onAction, onOpenItem)
                            Title(item.contentFile)
                        },
                        filling = { FileContent(state.content, blocks) },
                        below = {
                            if ((state.content as? ContentUi.Text)?.isCut == true) MutedText(stringResource(Res.string.itemdetail_cut))
                        },
                    )
                }
            }
        }
        AppScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
    }
}

/**
 * Places three parts below each other. The [filling] part gets the height that the others leave free, and at least
 * [minContentHeight], so it grows with the window.
 *
 * @param visibleHeight The height that can be seen without scrolling.
 */
@Composable
private fun FillingColumn(
    visibleHeight: Dp,
    above: @Composable () -> Unit,
    filling: @Composable () -> Unit,
    below: @Composable () -> Unit,
) {
    Layout(
        contents = listOf(
            { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { above() } },
            { Box { filling() } },
            { Box(Modifier.padding(top = 6.dp)) { below() } },
        ),
    ) { (aboveParts, fillingParts, belowParts), constraints ->
        val free = constraints.copy(minHeight = 0, maxHeight = Constraints.Infinity)
        val top = aboveParts.single().measure(free)
        val bottom = belowParts.single().measure(free)
        val left = visibleHeight.roundToPx() - top.height - gap.roundToPx() - bottom.height
        val height = left.coerceAtLeast(minContentHeight.roundToPx())
        val middle = fillingParts.single().measure(free.copy(minHeight = height, maxHeight = height))
        layout(constraints.maxWidth, top.height + gap.roundToPx() + middle.height + bottom.height) {
            top.place(0, 0)
            middle.place(0, top.height + gap.roundToPx())
            bottom.place(0, top.height + gap.roundToPx() + middle.height)
        }
    }
}

/** Everything that is known about the item, except the content of its file. */
@Composable
private fun Facts(
    item: ItemDetailUi,
    state: ItemDetailState,
    onAction: (ItemDetailAction) -> Unit,
    onOpenItem: (ItemId) -> Unit,
) {
    state.notice?.let { Section { AppMessage(it.asString(), MessageType.ERROR) } }
    item.replacedBy.forEach {
        Relation(stringResource(Res.string.itemdetail_replaced, it.place.asString())) { onOpenItem(it.id) }
    }
    item.replaces.forEach {
        Relation(stringResource(Res.string.itemdetail_replaces, it.place.asString())) { onOpenItem(it.id) }
    }
    Section { SummarySection(item) }
    item.description?.let { text ->
        Section {
            Title(stringResource(Res.string.itemdetail_description))
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
    if (item.hook != null || item.version != null) Section { HookAndVersion(item) }
    Section { Location(item, state.isPathCopied, onAction) }
}

@Composable
private fun Section(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.padding(bottom = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) { content() }
}

@Composable
private fun FileContent(content: ContentUi, blocks: List<String>) {
    when (content) {
        ContentUi.Loading -> Unit
        is ContentUi.Failure -> AppMessage(content.reason.asString(), MessageType.WARNING)
        is ContentUi.Text ->
            if (content.text.isBlank()) MutedText(stringResource(Res.string.itemdetail_empty)) else ContentBox(blocks)
    }
}

/** Shows a file in a frame that fills its space, and scrolls when the text is longer. */
@Composable
private fun ContentBox(blocks: List<String>) {
    val listState = remember(blocks) { LazyListState() }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        border = BorderStroke(1.dp, AppTheme.colors.frame),
    ) {
        Box(Modifier.padding(1.dp)) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
            ) {
                items(blocks.size) { index ->
                    Text(
                        text = blocks[index],
                        modifier = Modifier.fillMaxWidth(),
                        style = MaterialTheme.typography.labelMedium.copy(
                            lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
                            fontFeatureSettings = "liga 0, calt 0",
                        ),
                    )
                }
            }
            Box(Modifier.matchParentSize()) {
                AppScrollbar(listState, Modifier.align(Alignment.CenterEnd).fillMaxHeight())
            }
        }
    }
}

@Composable
private fun Relation(text: String, onClick: () -> Unit) {
    AppMessage(text, MessageType.WARNING, Modifier.padding(bottom = 6.dp)) {
        AppButton(stringResource(Res.string.itemdetail_show_other), onClick)
    }
}

@Composable
private fun SummarySection(item: ItemDetailUi) {
    Title(stringResource(Res.string.itemdetail_summary))
    if (item.summary == null) {
        MutedText(stringResource(Res.string.itemdetail_summary_none, SKILL_COMMAND))
        return
    }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Text(item.summary, Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
    item.summaryAgent?.let { agent ->
        MutedText(
            if (item.summaryModel == null) {
                stringResource(Res.string.itemdetail_summary_by, agent)
            } else {
                stringResource(Res.string.itemdetail_summary_by_model, agent, item.summaryModel)
            },
        )
    }
    if (item.isSummaryOld) MutedText(stringResource(Res.string.itemdetail_summary_old, SKILL_COMMAND))
}

@Composable
private fun HookAndVersion(item: ItemDetailUi) {
    item.version?.let { Fact(stringResource(Res.string.itemdetail_version), it) }
    item.hook?.let { hook ->
        Fact(stringResource(Res.string.itemdetail_event), hook.event)
        hook.matcher?.let { Fact(stringResource(Res.string.itemdetail_matcher), it) }
        Fact(stringResource(Res.string.itemdetail_command), hook.command)
        hook.script?.let { Fact(stringResource(Res.string.itemdetail_script), it) }
    }
}

@Composable
private fun Location(item: ItemDetailUi, isCopied: Boolean, onAction: (ItemDetailAction) -> Unit) {
    Title(stringResource(Res.string.itemdetail_location))
    Fact(stringResource(Res.string.itemdetail_stored), item.shownPath)
    item.shownOriginalPath?.let { Fact(stringResource(Res.string.itemdetail_original), it) }
    FlowRow(
        modifier = Modifier.padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.small),
    ) {
        AppButton(
            text = stringResource(if (isCopied) Res.string.itemdetail_copied else Res.string.itemdetail_copy),
            onClick = { onAction(ItemDetailAction.OnCopyPathClick) },
            icon = if (isCopied) AppIcons.Check else AppIcons.Copy,
        )
        AppButton(
            text = stringResource(Res.string.itemdetail_open),
            onClick = { onAction(ItemDetailAction.OnOpenFolderClick) },
            icon = AppIcons.FolderOpen,
        )
    }
}

@Composable
private fun Fact(name: String, value: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
        Text(
            text = name,
            modifier = Modifier.width(88.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
        Text(value, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun Title(text: String) {
    Text(
        text = text,
        modifier = Modifier.semantics { heading() },
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.labelLarge,
    )
}

@Composable
private fun MutedText(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodySmall)
}

internal val skillPreviewState = ItemDetailState(
    isLoading = false,
    item = ItemDetailUi(
        id = ItemId("1"),
        name = "code-review",
        type = ItemType.SKILL,
        agent = "Claude Code",
        path = "/home/sam/.claude/skills/code-review",
        shownPath = "~/.claude/skills/code-review",
        shownOriginalPath = "~/dotfiles/ai-skills/code-review",
        description = "Reviews staged diffs for logic bugs, edge cases, and style consistency before committing.",
        summary = "Inspects staged changes before a commit and points out logic bugs, missed edge cases and " +
            "inconsistent style. Useful right before you commit.",
        summaryAgent = "Claude Code",
        summaryModel = "claude-opus-5-5",
        replaces = listOf(RelatedItemUi(ItemId("2"), UiText.plain("weather-app"))),
        contentFile = "SKILL.md",
    ),
    content = ContentUi.Text("# Code Review Skill\n\nReview staged changes before a commit.\n\n## Instructions\n\n1. Run `git diff --cached`.\n2. Inspect each hunk for missing checks.\n3. Report findings by severity."),
)

internal val longPreviewState = skillPreviewState.copy(
    content = ContentUi.Text((1..450).joinToString("\n") { "Line $it of a long file." }, isCut = true),
)

internal val hookPreviewState = ItemDetailState(
    isLoading = false,
    item = ItemDetailUi(
        id = ItemId("3"),
        name = "format-on-save",
        type = ItemType.HOOK,
        agent = "Claude Code",
        path = "/work/app/.claude/settings.json",
        shownPath = "~/work/app/.claude/settings.json",
        summary = "Formats files after each edit.",
        summaryAgent = "OpenCode",
        isSummaryOld = true,
        hook = HookUi("PostToolUse", "Edit|Write", "bash .claude/hooks/format-on-save.sh --all --quiet", "~/work/app/.claude/hooks/format-on-save.sh"),
        replacedBy = listOf(RelatedItemUi(ItemId("4"), UiText.plain("Global"))),
        contentFile = "format-on-save.sh",
    ),
    content = ContentUi.Failure(ReadFailure.BROKEN_LINK.toUiText()),
    isPathCopied = true,
)

@Composable
internal fun ItemDetailPreview(state: ItemDetailState, darkTheme: Boolean) {
    AppTheme(darkTheme) { ItemDetailScreen(state, onAction = {}, onClose = {}, onOpenItem = {}) }
}

@Preview(name = "Skill, light", widthDp = 700, heightDp = 800)
@Composable
private fun SkillLightPreview() = ItemDetailPreview(skillPreviewState, darkTheme = false)

@Preview(name = "Skill, dark", widthDp = 700, heightDp = 800)
@Composable
private fun SkillDarkPreview() = ItemDetailPreview(skillPreviewState, darkTheme = true)

@Preview(name = "Long file", widthDp = 700, heightDp = 900)
@Composable
private fun LongPreview() = ItemDetailPreview(longPreviewState, darkTheme = false)

@Preview(name = "Hook, file missing", widthDp = 700, heightDp = 800)
@Composable
private fun HookPreview() = ItemDetailPreview(hookPreviewState, darkTheme = false)

@Preview(name = "Not in the library", widthDp = 700, heightDp = 300)
@Composable
private fun MissingPreview() = ItemDetailPreview(ItemDetailState(isLoading = false), darkTheme = false)
