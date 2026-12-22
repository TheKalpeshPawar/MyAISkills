package com.thekalpeshpawar.myaiskills.core.sync

import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.EmptyResult
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.data.ItemLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.model.Agent
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.AgentSelection
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.ContentHash
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.model.OverrideMark
import com.thekalpeshpawar.myaiskills.core.model.OverridePolicy
import com.thekalpeshpawar.myaiskills.core.model.OverrideRule
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.Source
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.scan.AgentDetector
import com.thekalpeshpawar.myaiskills.core.scan.DirectoryError
import com.thekalpeshpawar.myaiskills.core.scan.ItemReader
import com.thekalpeshpawar.myaiskills.core.scan.PickedDirectory
import com.thekalpeshpawar.myaiskills.core.scan.ReadFailure
import com.thekalpeshpawar.myaiskills.core.scan.ReadProblem
import com.thekalpeshpawar.myaiskills.core.scan.ReadResult
import kotlin.test.Test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

@OptIn(ExperimentalCoroutinesApi::class)
class SyncEngineTest {
    private val claude = AgentId("claude")
    private val grok = AgentId("grok")
    private val app = SourceId.Directory(path("/work/app"))

    private fun path(raw: String) = checkNotNull(DirectoryPath.parse(raw, PathStyle.LINUX))

    private fun item(
        path: String,
        hash: String = "1",
        source: SourceId = app,
        agent: AgentId = claude,
        name: String = path,
    ) = Item(
        id = ItemId(path),
        agent = agent,
        source = source,
        name = name,
        description = null,
        path = path,
        details = ItemDetails.Skill,
        fingerprint = ContentFingerprint("SKILL.md", mapOf("SKILL.md" to ContentHash(hash))),
    )

    private fun ids(vararg values: String) = values.map(::ItemId).toSet()

    private inner class FakeDisk : AgentDetector, ItemReader {
        val content = mutableMapOf<Pair<SourceId, AgentId>, ReadResult>()
        var directoryError: DirectoryError? = null
        var gate: CompletableDeferred<Unit>? = null
        val readFolders = mutableListOf<DetectedFolder>()

        override suspend fun resolve(path: String): Result<PickedDirectory, DirectoryError> = error("not used")

        override suspend fun detectGlobal() = folders(SourceId.Global)

        override suspend fun detect(directory: DirectoryPath): Result<List<DetectedFolder>, DirectoryError> =
            directoryError?.let { Result.Error(it) } ?: Result.Success(folders(SourceId.Directory(directory)))

        private fun folders(source: SourceId) = content.keys.filter { it.first == source }
            .map { (_, agent) -> DetectedFolder(agent, source, path("/folder/${agent.value}")) }

        override suspend fun read(folder: DetectedFolder): ReadResult {
            gate?.await()
            readFolders += folder
            return content.getValue(folder.source to folder.agent)
        }
    }

    private inner class FakeStore : SourceLocalDataSource, ItemLocalDataSource {
        override val sources = MutableStateFlow(listOf(Source(SourceId.Global), Source(app)))
        override val selection = MutableStateFlow(AgentSelection(global = setOf(claude, grok)))
        override val items = MutableStateFlow(emptyList<Item>())
        var writeError: DataError.Local? = null

        override suspend fun replaceItems(source: SourceId, items: List<Item>): EmptyResult<DataError.Local> {
            writeError?.let { return Result.Error(it) }
            this.items.update { all -> all.filter { it.source != source } + items }
            return Result.Success(Unit)
        }

        override suspend fun getItem(id: ItemId) = error("not used")
        override suspend fun addDirectory(path: DirectoryPath, repositoryRoot: DirectoryPath?) = error("not used")
        override suspend fun removeDirectory(id: SourceId.Directory) = error("not used")
        override suspend fun setGlobalChoice(agents: Set<AgentId>) = error("not used")
        override suspend fun setOwnChoice(source: SourceId, agents: Set<AgentId>?) = error("not used")
    }

    private val disk = FakeDisk()
    private val store = FakeStore()
    private val engine = SyncEngine(disk, disk, store, store)

    private fun onDisk(vararg items: Item, problems: List<ReadProblem> = emptyList()) {
        disk.content[app to claude] = ReadResult(items.toList(), problems)
    }

    @Test
    fun `a scan reports new, changed and removed items and nothing else`() = runTest {
        onDisk(item("same"), item("edited"), item("deleted"))
        assertThat(engine.scan(app).single().added).isEqualTo(ids("same", "edited", "deleted"))

        onDisk(item("same"), item("edited", hash = "2"), item("new"))

        assertThat(engine.scan(app)).containsExactly(
            SourceReport(app, added = ids("new"), changed = ids("edited"), removed = ids("deleted")),
        )
        assertThat(engine.scan(app)).containsExactly(SourceReport(app))
    }

    @Test
    fun `a source that is removed during its scan saves nothing`() = runTest {
        onDisk(item("a"))
        val gate = CompletableDeferred<Unit>()
        disk.gate = gate
        val scan = async { engine.scan(app) }
        runCurrent()

        store.sources.value = listOf(Source(SourceId.Global))
        gate.complete(Unit)

        assertThat(scan.await()).containsExactly(SourceReport(app))
        assertThat(store.items.value).isEmpty()
    }

    @Test
    fun `each source reads only its selected agents`() = runTest {
        disk.content[SourceId.Global to claude] = ReadResult(listOf(item("g", source = SourceId.Global)))
        disk.content[app to claude] = ReadResult(listOf(item("a")))
        disk.content[app to grok] = ReadResult(listOf(item("b", agent = grok)))
        store.selection.value = AgentSelection(global = setOf(claude), perSource = mapOf(app to setOf(grok)))

        engine.scan()

        assertThat(disk.readFolders.map { it.source to it.agent })
            .containsExactly(SourceId.Global to claude, app to grok)
    }

    @Test
    fun `switching an agent off removes its items with the next scan`() = runTest {
        onDisk(item("a"))
        engine.scan()
        store.selection.value = AgentSelection()

        assertThat(engine.scan(app).single().removed).isEqualTo(ids("a"))
    }

    @Test
    fun `a source that cannot be read keeps its items and others go on`() = runTest {
        onDisk(item("a"))
        engine.scan()
        disk.directoryError = DirectoryError.NOT_FOUND
        disk.content[SourceId.Global to claude] = ReadResult(listOf(item("g", source = SourceId.Global)))

        val reports = engine.scan()

        assertThat(reports).containsExactly(
            SourceReport(SourceId.Global, added = ids("g")),
            SourceReport(app, failure = SourceFailure.Directory(DirectoryError.NOT_FOUND)),
        )
        assertThat(store.items.value.map { it.id }.toSet()).isEqualTo(ids("a", "g"))
    }

    @Test
    fun `items behind an unreadable folder are kept but broken links are removed`() = runTest {
        onDisk(item("/s/locked/one"), item("/s/locked-too"), item("/s/link"), item("/c/file.md"))
        engine.scan()
        val problems = listOf(
            ReadProblem("/s/locked", ReadFailure.NO_PERMISSION),
            ReadProblem("/s/link", ReadFailure.BROKEN_LINK),
            ReadProblem("/c/file.md", ReadFailure.UNREADABLE),
        )
        onDisk(problems = problems)

        assertThat(engine.scan(app).single())
            .isEqualTo(SourceReport(app, removed = ids("/s/locked-too", "/s/link"), problems = problems))
    }

    @Test
    fun `a failed save is reported without changes`() = runTest {
        onDisk(item("a"))
        store.writeError = DataError.Local.DISK_FULL

        assertThat(engine.scan(app).single())
            .isEqualTo(SourceReport(app, failure = SourceFailure.Storage(DataError.Local.DISK_FULL)))
    }

    @Test
    fun `scanning a source that was removed does nothing`() = runTest {
        assertThat(engine.scan(SourceId.Directory(path("/gone")))).isEmpty()
    }

    @Test
    fun `progress names each source and ends after the scan`() = runTest {
        engine.progress.test {
            assertThat(awaitItem()).isNull()
            disk.gate = CompletableDeferred()
            onDisk(item("a"))
            val scan = launch { engine.scan() }
            assertThat(awaitItem()).isEqualTo(ScanProgress(SourceId.Global, finished = 0, total = 2))
            assertThat(awaitItem()).isEqualTo(ScanProgress(app, finished = 1, total = 2))
            disk.gate?.complete(Unit)
            assertThat(awaitItem()).isNull()
            scan.join()
        }
    }

    @Test
    fun `a cancelled scan changes nothing and lets the next one run`() = runTest {
        onDisk(item("a"))
        disk.gate = CompletableDeferred()
        val scan = launch { engine.scan(app) }
        runCurrent()

        scan.cancelAndJoin()

        assertThat(engine.progress.value).isNull()
        assertThat(store.items.value).isEmpty()
        disk.gate = null
        assertThat(engine.scan(app).single().added).isEqualTo(ids("a"))
    }

    @Test
    fun `two scans at the same time run one after the other`() = runTest {
        onDisk(item("a"))
        disk.gate = CompletableDeferred()
        val reports = mutableListOf<SourceReport>()
        val first = launch { reports += engine.scan(app) }
        val second = launch { reports += engine.scan(app) }
        runCurrent()

        disk.gate?.complete(Unit)
        first.join()
        second.join()

        assertThat(reports).containsExactly(SourceReport(app, added = ids("a")), SourceReport(app))
    }

    @Test
    fun `a sync can start in the moment the last one is shown as finished`() = runTest {
        onDisk(item("a"))
        val runner = SyncRunner(engine, backgroundScope)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            runner.state.first { it.latest.isNotEmpty() && !it.isRunning }
            runner.sync(app)
        }

        runner.sync(app)
        runCurrent()

        assertThat(disk.readFolders).hasSize(2)
        assertThat(runner.state.value.isRunning).isEqualTo(false)
    }

    @Test
    fun `the library shows marks and hides agents as soon as they are switched off`() = runTest {
        val policy = mapOf(ItemType.SKILL to OverridePolicy(OverrideRule.NEAREST_WINS))
        val library = LibraryObserver(store, store, listOf(Agent(claude, "Claude", policy))).library
        store.items.value = listOf(
            item("g", source = SourceId.Global, name = "review"),
            item("a", name = "review"),
        )

        assertThat(library.first().overrides).isEqualTo(
            mapOf(
                ItemId("a") to OverrideMark(replaces = ids("g")),
                ItemId("g") to OverrideMark(replacedBy = ids("a")),
            ),
        )

        store.selection.value = AgentSelection(setOf(claude), mapOf(app to emptySet()))

        assertThat(library.first().groups.map { it.items.size }).containsExactly(1, 0)
        assertThat(library.first().overrides).isEmpty()
    }
}
