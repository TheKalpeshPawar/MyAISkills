package com.thekalpeshpawar.myaiskills.feature.sources

import androidx.lifecycle.viewModelScope
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.EmptyResult
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.data.ItemLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.AgentSelection
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.Source
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.scan.AgentDetector
import com.thekalpeshpawar.myaiskills.core.scan.DirectoryError
import com.thekalpeshpawar.myaiskills.core.scan.ItemReader
import com.thekalpeshpawar.myaiskills.core.scan.PickedDirectory
import com.thekalpeshpawar.myaiskills.core.scan.ReadResult
import com.thekalpeshpawar.myaiskills.core.sync.LibraryObserver
import com.thekalpeshpawar.myaiskills.core.sync.SyncRunner
import com.thekalpeshpawar.myaiskills.core.sync.syncModule
import com.thekalpeshpawar.myaiskills.core.ui.DisplayPaths
import com.thekalpeshpawar.myaiskills.core.ui.toUiText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.withTimeout
import org.koin.dsl.koinApplication
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class SourcesViewModelTest {
    private val claude = AgentId("claude")
    private val grok = AgentId("grok")
    private val app = SourceId.Directory(path("/home/sam/app"))

    private fun path(raw: String) = checkNotNull(DirectoryPath.parse(raw, PathStyle.LINUX))

    private inner class FakeStore : SourceLocalDataSource, ItemLocalDataSource {
        override val sources = MutableStateFlow(listOf(Source(SourceId.Global)))
        override val selection = MutableStateFlow(AgentSelection(setOf(claude, grok)))
        override val items = MutableStateFlow(emptyList<Item>())
        var error: DataError.Local? = null

        private fun change(block: () -> Unit): EmptyResult<DataError.Local> {
            error?.let { return Result.Error(it) }
            block()
            return Result.Success(Unit)
        }

        override suspend fun addDirectory(path: DirectoryPath, repositoryRoot: DirectoryPath?) =
            change { sources.update { it + Source(SourceId.Directory(path), repositoryRoot) } }

        override suspend fun removeDirectory(id: SourceId.Directory) = change {
            sources.update { all -> all.filter { it.id != id } }
            selection.update { it.withGlobalChoice(id) }
            items.update { all -> all.filter { it.source != id } }
        }

        override suspend fun setGlobalChoice(agents: Set<AgentId>) =
            change { selection.update { it.copy(global = agents) } }

        override suspend fun setOwnChoice(source: SourceId, agents: Set<AgentId>?) =
            change { selection.update { if (agents == null) it.withGlobalChoice(source) else it.withChoice(source, agents) } }

        override suspend fun replaceItems(source: SourceId, items: List<Item>) =
            change { this.items.update { all -> all.filter { it.source != source } + items } }

        override suspend fun getItem(id: ItemId) = error("not used")
    }

    private inner class FakeDetector : AgentDetector {
        var directory: Result<List<AgentId>, DirectoryError> = Result.Success(listOf(claude))

        override suspend fun resolve(path: String) =
            if (path == "/gone") Result.Error(DirectoryError.NOT_FOUND)
            else Result.Success(PickedDirectory(path(path), repositoryRoot = path("/home/sam")))

        override suspend fun detectGlobal() = listOf(DetectedFolder(grok, SourceId.Global, path("/home/sam/.grok")))

        override suspend fun detect(directory: DirectoryPath): Result<List<DetectedFolder>, DirectoryError> =
            when (val result = this.directory) {
                is Result.Error -> result
                is Result.Success -> Result.Success(
                    result.data.map { DetectedFolder(it, SourceId.Directory(directory), path("${directory.value}/.x")) },
                )
            }
    }

    private val store = FakeStore()
    private val detector = FakeDetector()
    private val reads = MutableStateFlow(emptyList<SourceId>())
    private var gate = CompletableDeferred(Unit)
    private var found = emptyList<Item>()
    private val reader = object : ItemReader {
        override suspend fun read(folder: DetectedFolder): ReadResult {
            reads.update { it + folder.source }
            gate.await()
            return ReadResult(found.filter { it.source == folder.source && it.agent == folder.agent })
        }
    }
    private val koin = koinApplication {
        modules(
            syncModule,
            module {
                single<SourceLocalDataSource> { store }
                single<ItemLocalDataSource> { store }
                single<AgentDetector> { detector }
                single<ItemReader> { reader }
            },
        )
    }.koin
    private val runner: SyncRunner = koin.get()

    private val created = mutableListOf<SourcesViewModel>()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        gate.complete(Unit)
        created.forEach { it.viewModelScope.cancel() }
        koin.close()
        Dispatchers.resetMain()
    }

    private fun TestScope.viewModel() =
        SourcesViewModel(store, store, detector, DisplayPaths("/home/sam"), runner).also { viewModel ->
            created += viewModel
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        }

    @Test
    fun `found agents are offered and those of a new folder are added`() = runTest(timeout = 10.seconds) {
        val viewModel = viewModel()
        assertThat(viewModel.state.value.agents.map { it.name }).containsExactly("Grok")

        viewModel.onAction(SourcesAction.OnDirectoryPick("/home/sam/app"))

        val state = viewModel.state.value
        assertThat(state.agents.map { it.name to it.isSelected })
            .containsExactly("Claude Code" to true, "Grok" to true)
        assertThat(state.sources.last())
            .isEqualTo(SourceUi(app, "app", listOf("~/app"), agents = listOf(AgentChoiceUi(claude, "Claude Code", true))))
        assertThat(state.sources.first().paths).containsExactly("~/.grok")
        assertThat(store.sources.value.last().repositoryRoot).isEqualTo(path("/home/sam"))
        assertThat(state.isLoading).isFalse()
    }

    @Test
    fun `a new folder is synced at once and waits for a running sync`() = runBlocking {
        val viewModel = SourcesViewModel(store, store, detector, DisplayPaths("/home/sam"), runner).also { created += it }
        gate = CompletableDeferred()
        runner.sync(SourceId.Global)
        withTimeout(10.seconds) { reads.first { it == listOf(SourceId.Global) } }

        viewModel.onAction(SourcesAction.OnDirectoryPick("/home/sam/app"))
        viewModel.onAction(SourcesAction.OnDirectoryPick("/home/sam/app"))
        gate.complete(Unit)

        withTimeout(10.seconds) { runner.state.first { !it.isRunning && app in it.reports } }
        assertThat(reads.value).containsExactly(SourceId.Global, app)
    }

    @Test
    fun `a folder that could not be saved is not synced`() = runTest(timeout = 10.seconds) {
        store.error = DataError.Local.DISK_FULL

        viewModel().onAction(SourcesAction.OnDirectoryPick("/home/sam/app"))

        assertThat(runner.state.value.isRunning).isFalse()
        assertThat(reads.value).isEmpty()
    }

    @Test
    fun `switching an agent off keeps agents that are not installed yet`() = runTest(timeout = 10.seconds) {
        val viewModel = viewModel()

        viewModel.onAction(SourcesAction.OnAgentToggle(grok, isSelected = false))

        assertThat(store.selection.value.global).isEqualTo(setOf(claude))
        assertThat(viewModel.state.value.agents.single().isSelected).isFalse()
    }

    @Test
    fun `a folder gets its own agents and can select all again`() = runTest(timeout = 10.seconds) {
        detector.directory = Result.Success(listOf(claude, grok))
        val viewModel = viewModel()
        viewModel.onAction(SourcesAction.OnDirectoryPick("/home/sam/app"))

        viewModel.onAction(SourcesAction.OnOwnAgentToggle(app, grok, isSelected = false))
        viewModel.onAction(SourcesAction.OnAgentToggle(claude, isSelected = false))

        val own = viewModel.state.value.sources.last()
        assertThat(own.hasOwnChoice).isEqualTo(true)
        assertThat(own.agents.orEmpty().map { it.name to it.isSelected })
            .containsExactly("Claude Code" to true, "Grok" to false)
        assertThat(viewModel.state.value.sources.first().hasOwnChoice).isFalse()

        viewModel.onAction(SourcesAction.OnSelectAllClick(app))
        val all = viewModel.state.value.sources.last()
        assertThat(all.agents.orEmpty().map { it.isSelected }).containsExactly(true, true)
        assertThat(all.hasOwnChoice).isEqualTo(true)

        viewModel.onAction(SourcesAction.OnAgentToggle(claude, isSelected = true))
        viewModel.onAction(SourcesAction.OnSelectAllClick(app))

        val following = viewModel.state.value.sources.last()
        assertThat(following.hasOwnChoice).isFalse()
        assertThat(following.agents.orEmpty().map { it.isSelected }).containsExactly(true, true)
    }

    private fun item(id: String, agent: AgentId, source: SourceId) = Item(
        ItemId(id), agent, source, id, null, id,
        details = ItemDetails.Skill,
        fingerprint = ContentFingerprint("SKILL.md", emptyMap()),
    )

    private suspend fun waitForLibrary(vararg ids: String) = withTimeout(10.seconds) {
        koin.get<LibraryObserver>().library.first { library ->
            library.groups.flatMap { it.items }.map { it.id.value }.toSet() == ids.toSet()
        }
    }

    @Test
    fun `the items of an agent leave and return with its selection`() = runBlocking {
        detector.directory = Result.Success(listOf(claude, grok))
        found = listOf(item("claude", claude, app), item("grok", grok, app), item("global", grok, SourceId.Global))
        store.sources.value = listOf(Source(SourceId.Global), Source(app))
        store.selection.value = AgentSelection(setOf(claude))
        val viewModel = SourcesViewModel(store, store, detector, DisplayPaths("/home/sam"), runner).also { created += it }
        runner.sync()
        waitForLibrary("claude")

        viewModel.onAction(SourcesAction.OnOwnAgentToggle(app, grok, isSelected = true))
        waitForLibrary("claude", "grok")
        viewModel.onAction(SourcesAction.OnOwnAgentToggle(app, claude, isSelected = false))
        waitForLibrary("grok")
        viewModel.onAction(SourcesAction.OnSelectAllClick(app))
        waitForLibrary("claude", "grok")
        viewModel.onAction(SourcesAction.OnAgentToggle(grok, isSelected = true))
        waitForLibrary("claude", "grok", "global")
        viewModel.onAction(SourcesAction.OnAgentToggle(grok, isSelected = false))
        waitForLibrary("claude", "grok")
        Unit
    }

    @Test
    fun `quick changes are all kept and synced together after a running sync`() = runBlocking {
        detector.directory = Result.Success(listOf(claude, grok))
        found = listOf(item("claude", claude, app), item("grok", grok, app))
        store.sources.value = listOf(Source(SourceId.Global), Source(app))
        store.selection.value = AgentSelection(emptySet())
        val viewModel = SourcesViewModel(store, store, detector, DisplayPaths("/home/sam"), runner).also { created += it }
        store.selection.update { it.withChoice(SourceId.Global, setOf(grok)) }
        gate = CompletableDeferred()
        runner.sync(SourceId.Global)
        withTimeout(10.seconds) { reads.first { it == listOf(SourceId.Global) } }

        viewModel.onAction(SourcesAction.OnOwnAgentToggle(app, claude, isSelected = true))
        viewModel.onAction(SourcesAction.OnOwnAgentToggle(app, grok, isSelected = true))
        gate.complete(Unit)
        waitForLibrary("claude", "grok")

        withTimeout(10.seconds) { runner.state.first { !it.isRunning } }
        assertThat(reads.value).containsExactly(SourceId.Global, app, app)
    }

    @Test
    fun `a folder that is already there is not added again`() = runTest(timeout = 10.seconds) {
        val viewModel = viewModel()
        viewModel.onAction(SourcesAction.OnDirectoryPick("/home/sam/app"))

        viewModel.onAction(SourcesAction.OnDirectoryPick("/home/sam/app/"))

        assertThat(store.sources.value).hasSize(2)
        assertThat(viewModel.state.value.notice?.isError).isEqualTo(false)
    }

    @Test
    fun `a folder that cannot be used is explained`() = runTest(timeout = 10.seconds) {
        val viewModel = viewModel()

        viewModel.onAction(SourcesAction.OnDirectoryPick("/gone"))

        assertThat(viewModel.state.value.notice)
            .isEqualTo(SourcesNotice(DirectoryError.NOT_FOUND.toUiText(), isError = true))
        assertThat(store.sources.value).hasSize(1)
    }

    @Test
    fun `undo brings back a folder with its choice and items`() = runBlocking {
        detector.directory = Result.Success(listOf(grok))
        val item = Item(
            ItemId("a"), grok, app, "a", null, "/a",
            details = ItemDetails.Skill,
            fingerprint = ContentFingerprint("SKILL.md", emptyMap()),
        )
        found = listOf(item)
        val viewModel = SourcesViewModel(store, store, detector, DisplayPaths("/home/sam"), runner).also { created += it }
        viewModel.onAction(SourcesAction.OnDirectoryPick("/home/sam/app"))
        withTimeout(10.seconds) { store.items.first { it == listOf(item) } }
        withTimeout(10.seconds) { runner.state.first { !it.isRunning } }
        store.setOwnChoice(app, setOf(grok))
        val before = store.sources.value

        viewModel.onAction(SourcesAction.OnRemoveClick(app))
        assertThat(store.items.value).isEmpty()
        withTimeout(10.seconds) { viewModel.state.first { it.notice?.canUndo == true } }
        gate = CompletableDeferred()
        viewModel.onAction(SourcesAction.OnUndoClick)
        viewModel.onAction(SourcesAction.OnUndoClick)

        assertThat(store.sources.value).isEqualTo(before)
        assertThat(store.selection.value.perSource).isEqualTo(mapOf(app to setOf(grok)))
        assertThat(store.items.value).containsExactly(item)
        withTimeout(10.seconds) { reads.first { it == listOf(app, app) } }
        withTimeout(10.seconds) { viewModel.state.first { it.sources.size == 2 && it.notice == null } }
        Unit
    }

    @Test
    fun `a failed removal keeps the folder and offers no undo`() = runTest(timeout = 10.seconds) {
        val viewModel = viewModel()
        viewModel.onAction(SourcesAction.OnDirectoryPick("/home/sam/app"))
        store.error = DataError.Local.DISK_FULL

        viewModel.onAction(SourcesAction.OnRemoveClick(app))

        assertThat(viewModel.state.value.notice)
            .isEqualTo(SourcesNotice(DataError.Local.DISK_FULL.toUiText(), isError = true))
        assertThat(viewModel.state.value.sources).hasSize(2)
    }

    @Test
    fun `a missing folder shows its problem`() = runTest(timeout = 10.seconds) {
        detector.directory = Result.Error(DirectoryError.NOT_FOUND)
        val viewModel = viewModel()

        viewModel.onAction(SourcesAction.OnDirectoryPick("/home/sam/app"))

        assertThat(viewModel.state.value.sources.last().problem).isNotNull()
        assertThat(viewModel.state.value.agents.map { it.name }).containsExactly("Grok")
    }
}
