package com.thekalpeshpawar.myaiskills.feature.library

import androidx.lifecycle.viewModelScope
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.EmptyResult
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.data.ItemLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SettingsLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SummaryLocalDataSource
import com.thekalpeshpawar.myaiskills.core.handover.HandoverStatus
import com.thekalpeshpawar.myaiskills.core.handover.ImportProblem
import com.thekalpeshpawar.myaiskills.core.handover.ImportReport
import com.thekalpeshpawar.myaiskills.core.handover.RefusalReason
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.AgentSelection
import com.thekalpeshpawar.myaiskills.core.model.AppScale
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.Source
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.model.Summary
import com.thekalpeshpawar.myaiskills.core.scan.AgentDetector
import com.thekalpeshpawar.myaiskills.core.scan.DirectoryError
import com.thekalpeshpawar.myaiskills.core.scan.ItemReader
import com.thekalpeshpawar.myaiskills.core.scan.ReadFailure
import com.thekalpeshpawar.myaiskills.core.scan.ReadProblem
import com.thekalpeshpawar.myaiskills.core.scan.ReadResult
import com.thekalpeshpawar.myaiskills.core.sync.syncModule
import com.thekalpeshpawar.myaiskills.core.ui.DisplayPaths
import com.thekalpeshpawar.myaiskills.core.ui.SystemActions
import com.thekalpeshpawar.myaiskills.core.ui.UiText
import com.thekalpeshpawar.myaiskills.core.ui.toUiText
import com.thekalpeshpawar.myaiskills.feature.library.resources.Res
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_broken_link
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_copy_failed
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_export_failed
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_import_refused
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_import_version
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_page_failed
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.koin.dsl.koinApplication
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class LibraryViewModelTest {
    private val claude = AgentId("claude")
    private val grok = AgentId("grok")
    private val app = SourceId.Directory(path("/home/sam/app"))

    private fun path(raw: String) = checkNotNull(DirectoryPath.parse(raw, PathStyle.LINUX))

    private fun item(
        id: String,
        source: SourceId = SourceId.Global,
        details: ItemDetails = ItemDetails.Skill,
        description: String? = "text",
        name: String = "review",
        agent: AgentId = claude,
    ) = Item(
        ItemId(id), agent, source, name, description, id,
        details = details,
        fingerprint = ContentFingerprint(id, emptyMap()),
    )

    private inner class FakeStore : SourceLocalDataSource, ItemLocalDataSource, SummaryLocalDataSource {
        override val sources = MutableStateFlow(listOf(Source(SourceId.Global), Source(app)))
        override val selection = MutableStateFlow(AgentSelection(setOf(claude, grok)))
        override val items = MutableStateFlow(emptyList<Item>())
        override val summaries = MutableStateFlow(emptyList<Summary>())

        override suspend fun replaceItems(source: SourceId, items: List<Item>): EmptyResult<DataError.Local> {
            this.items.update { all -> all.filter { it.source != source } + items }
            return Result.Success(Unit)
        }

        override suspend fun getSummary(fingerprint: ContentFingerprint) = error("not used")
        override suspend fun getLastSummary(item: ItemId) = error("not used")
        override suspend fun saveSummary(item: ItemId, summary: Summary) = error("not used")
        override suspend fun getItem(id: ItemId) = error("not used")
        override suspend fun addDirectory(path: DirectoryPath, repositoryRoot: DirectoryPath?) = error("not used")
        override suspend fun removeDirectory(id: SourceId.Directory) = error("not used")
        override suspend fun setGlobalChoice(agents: Set<AgentId>) = error("not used")
        override suspend fun setOwnChoice(source: SourceId, agents: Set<AgentId>?) = error("not used")
    }

    private inner class FakeDisk : AgentDetector, ItemReader {
        var found = emptyMap<SourceId, ReadResult>()
        var appError: DirectoryError? = null
        var gate = CompletableDeferred(Unit)
        val reads = mutableListOf<SourceId>()

        override suspend fun resolve(path: String) = error("not used")

        override suspend fun detectGlobal() =
            listOf(DetectedFolder(claude, SourceId.Global, path("/home/sam/.claude")))

        override suspend fun detect(directory: DirectoryPath): Result<List<DetectedFolder>, DirectoryError> =
            appError?.let { Result.Error(it) } ?: Result.Success(listOf(DetectedFolder(claude, app, path("/x"))))

        override suspend fun read(folder: DetectedFolder): ReadResult {
            reads += folder.source
            gate.await()
            return found[folder.source] ?: ReadResult()
        }
    }

    private class FakeSettings : SettingsLocalDataSource {
        var error: DataError.Local? = null
        override val scale = MutableStateFlow(AppScale.Normal)
        override val collapsedSources = MutableStateFlow(emptySet<SourceId>())
        override suspend fun saveScale(scale: AppScale) = error("not used")

        override suspend fun saveCollapsed(source: SourceId, isCollapsed: Boolean): EmptyResult<DataError.Local> {
            error?.let { return Result.Error(it) }
            collapsedSources.update { if (isCollapsed) it + source else it - source }
            return Result.Success(Unit)
        }
    }

    private class FakeSystem : SystemActions {
        var works = true
        val copied = mutableListOf<String>()
        val pages = mutableListOf<String>()
        override suspend fun copyText(text: String) = works.also { copied += text }
        override suspend fun openFolder(path: String) = error("not used")
        override suspend fun openPage(address: String) = works.also { pages += address }
    }

    private val exportProblem = MutableStateFlow<DataError.Local?>(null)
    private val report = MutableStateFlow<ImportReport?>(null)
    private val system = FakeSystem()
    private val settings = FakeSettings()
    private val store = FakeStore()
    private val disk = FakeDisk()
    private val koin = koinApplication {
        modules(
            syncModule,
            module {
                single<SourceLocalDataSource> { store }
                single<ItemLocalDataSource> { store }
                single<AgentDetector> { disk }
                single<ItemReader> { disk }
            },
        )
    }.koin
    private lateinit var viewModel: LibraryViewModel

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = LibraryViewModel(
            koin.get(), store, settings, koin.get(), DisplayPaths("/home/sam"), HandoverStatus(exportProblem, report), system,
        )
    }

    @AfterTest
    fun tearDown() {
        disk.gate.complete(Unit)
        viewModel.viewModelScope.cancel()
        koin.close()
        Dispatchers.resetMain()
    }

    private suspend fun stateWhere(fits: (LibraryState) -> Boolean) =
        withTimeout(10.seconds) { viewModel.state.first(fits) }

    private suspend fun finishedSync() = stateWhere { !it.isSyncing && it.result != null }

    @Test
    fun `the first sync fills the groups with marks`() = runBlocking {
        assertThat(stateWhere { !it.isLoading }.isNothingFound).isFalse()
        disk.found = mapOf(
            SourceId.Global to ReadResult(listOf(item("/g"))),
            app to ReadResult(listOf(item("/a", app))),
        )

        viewModel.onAction(LibraryAction.OnSyncAllClick)

        val state = finishedSync()
        assertThat(state.isNothingFound).isFalse()
        assertThat(state.groups.map { it.path }).containsExactly(null, "~/app")
        assertThat(state.groups.map { it.items.single().overrides }).containsExactly(true, false)
        assertThat(state.groups.map { it.items.single().isOverridden }).containsExactly(false, true)
        assertThat(state.result).isEqualTo(SyncResultUi(added = 2, changed = 0, removed = 0))
    }

    @Test
    fun `a sync that finds nothing says so`() = runBlocking {
        viewModel.onAction(LibraryAction.OnSyncAllClick)

        assertThat(finishedSync().isNothingFound).isTrue()
    }

    @Test
    fun `saved items are shown without a sync`() = runBlocking {
        store.items.value = listOf(
            item("/hook", details = ItemDetails.Hook("Stop", null, "notify-send", null), description = null),
        )

        val state = stateWhere { it.itemCount == 1 }

        assertThat(state.isNothingFound).isFalse()
        assertThat(state.result).isNull()
        assertThat(state.groups.first().items.single().text).isEqualTo("notify-send")
    }

    @Test
    fun `one group syncs alone and clicks during a sync are ignored`() = runBlocking {
        disk.gate = CompletableDeferred()
        viewModel.onAction(LibraryAction.OnSyncClick(app))

        val state = stateWhere { it.progress != null && it.isSyncing }
        assertThat(state.groups.map { it.isSyncing }).containsExactly(false, true)
        viewModel.onAction(LibraryAction.OnSyncAllClick)
        disk.gate.complete(Unit)
        finishedSync()

        assertThat(disk.reads).containsExactly(app)
    }

    @Test
    fun `a missing folder keeps its items with the reason until a sync works`() = runBlocking {
        store.items.value = listOf(item("/a", app))
        disk.appError = DirectoryError.NOT_FOUND
        viewModel.onAction(LibraryAction.OnSyncAllClick)

        val failed = finishedSync().groups.last()
        assertThat(failed.failure).isEqualTo(DirectoryError.NOT_FOUND.toUiText())
        assertThat(failed.items).hasSize(1)

        disk.appError = null
        viewModel.onAction(LibraryAction.OnSyncClick(app))
        val state = stateWhere { !it.isSyncing && it.groups.last().failure == null }

        assertThat(state.groups.last().items).hasSize(0)
    }

    @Test
    fun `skipped files are named in their group`() = runBlocking {
        val problem = ReadProblem("/home/sam/.claude/skills/old", ReadFailure.BROKEN_LINK)
        disk.found = mapOf(SourceId.Global to ReadResult(problems = listOf(problem)))

        viewModel.onAction(LibraryAction.OnSyncAllClick)

        assertThat(finishedSync().groups.first().problems)
            .containsExactly(ProblemUi("~/.claude/skills/old", UiText(Res.string.library_broken_link)))
    }

    @Test
    fun `a summary replaces the description and lowers the number of missing ones`() = runBlocking {
        store.items.value = listOf(item("/a"), item("/b", app))
        assertThat(stateWhere { it.itemCount == 2 }.missingSummaries).isEqualTo(2)

        store.summaries.value = listOf(
            Summary(item("/a").fingerprint, "Checks code.", "Claude Code", null, Instant.fromEpochMilliseconds(0)),
        )

        val state = stateWhere { it.missingSummaries == 1 }
        assertThat(state.groups.flatMap { it.items }.map { it.text }).containsExactly("Checks code.", "text")
        viewModel.onAction(LibraryAction.OnSourceSelect(SourceId.Global))
        assertThat(stateWhere { it.filter.isActive }.missingSummaries).isEqualTo(1)
    }

    @Test
    fun `problems with the files are explained but outdated summaries are not`() = runBlocking {
        store.items.value = listOf(item("/a"))
        report.value = ImportReport(refused = mapOf(RefusalReason.OUTDATED to 3))
        assertThat(stateWhere { it.itemCount == 1 }.messages).hasSize(0)

        report.value = ImportReport(refused = mapOf(RefusalReason.TOO_LONG to 1))
        assertThat(stateWhere { it.messages.isNotEmpty() }.messages)
            .containsExactly(UiText(Res.string.library_import_refused))
        report.value = ImportReport(problem = ImportProblem.OtherVersion)
        exportProblem.value = DataError.Local.DISK_FULL

        assertThat(stateWhere { it.messages.size == 2 && it.messages.last() == UiText(Res.string.library_import_version) }.messages)
            .containsExactly(
                UiText(Res.string.library_export_failed, DataError.Local.DISK_FULL.toUiText()),
                UiText(Res.string.library_import_version),
            )
    }

    @Test
    fun `the command is copied and a failure is explained`() = runBlocking {
        viewModel.onAction(LibraryAction.OnCopyCommandClick)
        stateWhere { it.isCommandCopied }
        assertThat(system.copied).containsExactly("/myaiskills-summarize")

        system.works = false
        viewModel.onAction(LibraryAction.OnCopyCommandClick)
        assertThat(stateWhere { it.messages.isNotEmpty() }.messages).containsExactly(UiText(Res.string.library_copy_failed))
    }

    @Test
    fun `the install page opens and the installed skill is noticed`() = runBlocking {
        store.items.value = listOf(item("/a"))
        assertThat(stateWhere { it.itemCount == 1 }.isSkillInstalled).isFalse()
        viewModel.onAction(LibraryAction.OnGetSkillClick)
        assertThat(system.pages.single().startsWith("https://github.com/")).isTrue()

        system.works = false
        viewModel.onAction(LibraryAction.OnGetSkillClick)
        assertThat(stateWhere { it.messages.isNotEmpty() }.messages).containsExactly(UiText(Res.string.library_page_failed))

        store.items.value = listOf(item("/s", name = "myaiskills-summarize"))
        assertThat(stateWhere { it.isSkillInstalled }.missingSummaries).isEqualTo(1)
    }

    private suspend fun found(change: LibraryAction, vararg ids: String) {
        viewModel.onAction(change)
        stateWhere { state -> state.groups.flatMap { it.items }.map { it.id.value } == ids.toList() }
    }

    @Test
    fun `search and filters work together and can be cleared`() = runBlocking {
        val hook = ItemDetails.Hook("Stop", null, "notify-send", null)
        val reviewed = item("/c", app, name = "lint", description = null)
        store.items.value = listOf(
            item("/a", name = "Code-Review", description = "Finds bugs."),
            item("/b", details = hook, name = "done", agent = grok),
            reviewed,
        )
        store.summaries.value = listOf(
            Summary(reviewed.fingerprint, "Checks code style.", "Claude Code", null, Instant.fromEpochMilliseconds(0)),
        )
        stateWhere { it.itemCount == 3 }

        found(LibraryAction.OnQueryChange(" CODE "), "/a", "/c")
        found(LibraryAction.OnQueryChange("bugs code"), "/a")
        found(LibraryAction.OnQueryChange("code"), "/a", "/c")
        found(LibraryAction.OnSourceSelect(app), "/c")
        found(LibraryAction.OnAgentSelect(grok))
        val empty = stateWhere { it.filter.agent == grok }
        assertThat(empty.itemCount).isEqualTo(3)
        assertThat(empty.isNothingFound).isFalse()
        found(LibraryAction.OnClearFilterClick, "/a", "/b", "/c")
        found(LibraryAction.OnTypeSelect(ItemType.HOOK), "/b")
    }

    @Test
    fun `a collapsed group opens during a search and closes again afterwards`() = runBlocking {
        store.items.value = listOf(item("/a"), item("/b", app))
        viewModel.onAction(LibraryAction.OnGroupToggle(app, isCollapsed = true))
        val collapsed = stateWhere { state -> state.itemCount == 2 && state.groups.any { it.isCollapsed } }
        assertThat(collapsed.groups.map { it.isCollapsed }).containsExactly(false, true)
        assertThat(collapsed.groups.map { it.items.size }).containsExactly(1, 1)

        viewModel.onAction(LibraryAction.OnQueryChange("review"))
        assertThat(stateWhere { it.filter.isActive }.groups.map { it.isCollapsed }).containsExactly(false, false)

        viewModel.onAction(LibraryAction.OnClearFilterClick)
        assertThat(stateWhere { !it.filter.isActive }.groups.map { it.isCollapsed }).containsExactly(false, true)
        viewModel.onAction(LibraryAction.OnGroupToggle(app, isCollapsed = false))
        assertThat(stateWhere { state -> state.groups.none { it.isCollapsed } }.groups).hasSize(2)
    }

    @Test
    fun `a group that cannot be collapsed says why`() = runBlocking {
        settings.error = DataError.Local.DISK_FULL

        viewModel.onAction(LibraryAction.OnGroupToggle(app, isCollapsed = true))

        assertThat(stateWhere { it.messages.isNotEmpty() }.messages).containsExactly(DataError.Local.DISK_FULL.toUiText())
    }

    @Test
    fun `a filter for something that is gone is dropped`() = runBlocking {
        store.items.value = listOf(item("/a"), item("/b", agent = grok))
        found(LibraryAction.OnAgentSelect(grok), "/b")

        store.items.value = listOf(item("/a"))

        assertThat(stateWhere { it.itemCount == 1 && it.matchCount == 1 }.filter).isEqualTo(LibraryFilter())
    }

    @Test
    fun `an item stays open until it is closed`() = runBlocking {
        viewModel.onAction(LibraryAction.OnItemClick(ItemId("/g")))
        assertThat(stateWhere { it.selected != null }.selected).isEqualTo(ItemId("/g"))

        viewModel.onAction(LibraryAction.OnCloseItem)

        assertThat(stateWhere { !it.isLoading && it.selected == null }.selected).isNull()
    }
}
