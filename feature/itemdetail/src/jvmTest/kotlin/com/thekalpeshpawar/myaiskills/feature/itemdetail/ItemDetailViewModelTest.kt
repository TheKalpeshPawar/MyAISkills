package com.thekalpeshpawar.myaiskills.feature.itemdetail

import androidx.lifecycle.viewModelScope
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isFalse
import assertk.assertions.isNotNull
import assertk.assertions.isNull
import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.data.ItemLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SummaryLocalDataSource
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.AgentSelection
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.ContentHash
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.Source
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.model.Summary
import com.thekalpeshpawar.myaiskills.core.scan.FileText
import com.thekalpeshpawar.myaiskills.core.scan.ItemContentReader
import com.thekalpeshpawar.myaiskills.core.scan.ReadFailure
import com.thekalpeshpawar.myaiskills.core.sync.LibraryObserver
import com.thekalpeshpawar.myaiskills.core.sync.syncModule
import com.thekalpeshpawar.myaiskills.core.ui.DisplayPaths
import com.thekalpeshpawar.myaiskills.core.ui.SystemActions
import com.thekalpeshpawar.myaiskills.core.ui.UiText
import com.thekalpeshpawar.myaiskills.core.ui.toUiText
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.koin.dsl.koinApplication
import org.koin.dsl.module

@OptIn(ExperimentalCoroutinesApi::class)
class ItemDetailViewModelTest {
    private val openCode = AgentId("opencode")
    private val app = SourceId.Directory(checkNotNull(DirectoryPath.parse("/home/sam/app", PathStyle.LINUX)))

    private fun fingerprint(main: String, vararg files: String) =
        ContentFingerprint(main, files.associateWith { ContentHash(it) })

    private fun item(
        id: String,
        source: SourceId = app,
        details: ItemDetails = ItemDetails.Skill,
        fingerprint: ContentFingerprint = fingerprint("SKILL.md", "SKILL.md", id),
    ) = Item(
        ItemId(id), openCode, source, "review", null, "/home/sam/app/$id",
        details = details,
        fingerprint = fingerprint,
    )

    private inner class FakeStore : SourceLocalDataSource, ItemLocalDataSource, SummaryLocalDataSource {
        override val sources = MutableStateFlow(listOf(Source(SourceId.Global), Source(app)))
        override val selection = MutableStateFlow(AgentSelection(setOf(openCode)))
        override val items = MutableStateFlow(emptyList<Item>())
        override val summaries = MutableStateFlow(emptyList<Summary>())
        var last: Summary? = null

        override suspend fun getLastSummary(item: ItemId): Result<Summary?, DataError.Local> = Result.Success(last)
        override suspend fun getSummary(fingerprint: ContentFingerprint) = error("not used")
        override suspend fun saveSummary(item: ItemId, summary: Summary) = error("not used")
        override suspend fun getItem(id: ItemId) = error("not used")
        override suspend fun replaceItems(source: SourceId, items: List<Item>) = error("not used")
        override suspend fun addDirectory(path: DirectoryPath, repositoryRoot: DirectoryPath?) = error("not used")
        override suspend fun removeDirectory(id: SourceId.Directory) = error("not used")
        override suspend fun setGlobalChoice(agents: Set<AgentId>) = error("not used")
        override suspend fun setOwnChoice(source: SourceId, agents: Set<AgentId>?) = error("not used")
    }

    private class FakeSystem : SystemActions {
        var works = true
        val calls = mutableListOf<String>()

        override suspend fun openFolder(path: String) = works.also { calls += "open $path" }
        override suspend fun openPage(address: String) = error("not used")
        override suspend fun copyText(text: String) = works.also { calls += "copy $text" }
    }

    private val store = FakeStore()
    private val system = FakeSystem()
    private var content: Result<FileText, ReadFailure> = Result.Success(FileText("text"))
    private val readFiles = mutableListOf<String>()
    private val contents = object : ItemContentReader {
        override suspend fun read(item: Item, file: String) = content.also { readFiles += file }
    }

    private val koin = koinApplication {
        modules(
            syncModule,
            module {
                single<SourceLocalDataSource> { store }
                single<ItemLocalDataSource> { store }
            },
        )
    }.koin
    private val library: LibraryObserver = koin.get()

    private val created = mutableListOf<ItemDetailViewModel>()

    @BeforeTest
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterTest
    fun tearDown() {
        created.forEach { it.viewModelScope.cancel() }
        koin.close()
        Dispatchers.resetMain()
    }

    private fun TestScope.show(id: String) =
        ItemDetailViewModel(library, store, contents, DisplayPaths("/home/sam"), system).also { viewModel ->
            created += viewModel
            viewModel.show(ItemId(id))
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.state.collect() }
        }

    /** Waits for the first state that fits, and fails the test when there is none. */
    private suspend fun stateOf(
        viewModel: ItemDetailViewModel,
        fits: (ItemDetailState) -> Boolean = { it.item != null && it.content != ContentUi.Loading },
    ): ItemDetailState = viewModel.state.first(fits)

    private fun summary(of: Item, text: String) =
        Summary(of.fingerprint, text, "Claude Code", null, Instant.fromEpochMilliseconds(0))

    @Test
    fun `an item is shown with its content, summary and override`() = runTest(timeout = 10.seconds) {
        val global = item("g", SourceId.Global)
        val own = item("a")
        store.items.value = listOf(global, own)
        store.summaries.value = listOf(summary(own, "Reviews."))

        val state = stateOf(show("a"))

        assertThat(state.content).isEqualTo(ContentUi.Text("text"))
        val shown = checkNotNull(state.item)
        assertThat(shown.agent).isEqualTo("OpenCode")
        assertThat(shown.shownPath).isEqualTo("~/app/a")
        assertThat(shown.summary).isEqualTo("Reviews.")
        assertThat(shown.summaryAgent).isEqualTo("Claude Code")
        assertThat(shown.isSummaryOld).isFalse()
        assertThat(shown.replaces).containsExactly(RelatedItemUi(ItemId("g"), SourceId.Global.toUiText(DisplayPaths(""))))
        assertThat(stateOf(show("g")).item?.replacedBy)
            .isEqualTo(listOf(RelatedItemUi(ItemId("a"), UiText.plain("app"))))
    }

    @Test
    fun `a summary of older content is marked until a new one is written`() = runTest(timeout = 10.seconds) {
        val item = item("a")
        store.items.value = listOf(item)
        store.last = summary(item("older"), "Old.")
        val viewModel = show("a")
        assertThat(stateOf(viewModel).item?.summary to stateOf(viewModel).item?.isSummaryOld)
            .isEqualTo("Old." to true)

        store.summaries.value = listOf(summary(item, "New."))

        assertThat(stateOf(viewModel) { it.item?.summary == "New." }.item?.isSummaryOld).isEqualTo(false)
    }

    @Test
    fun `a hook shows its facts and the content of its script`() = runTest(timeout = 10.seconds) {
        val hook = ItemDetails.Hook("Stop", null, "bash done.sh", "/home/sam/bin/done.sh")
        store.items.value = listOf(item("h", details = hook, fingerprint = fingerprint("hook", "hook", "done.sh")))

        val shown = stateOf(show("h")).item

        assertThat(shown?.hook).isEqualTo(HookUi("Stop", null, "bash done.sh", "~/bin/done.sh"))
        assertThat(readFiles).containsExactly("done.sh")
    }

    @Test
    fun `a file that cannot be read leaves the facts visible`() = runTest(timeout = 10.seconds) {
        store.items.value = listOf(item("a"))
        content = Result.Error(ReadFailure.NO_PERMISSION)

        val state = stateOf(show("a"))

        assertThat(state.item).isNotNull()
        assertThat(state.content).isEqualTo(ContentUi.Failure(ReadFailure.NO_PERMISSION.toUiText()))
    }

    @Test
    fun `an item that disappears is reported as missing`() = runTest(timeout = 10.seconds) {
        store.items.value = listOf(item("a"))
        val viewModel = show("a")

        stateOf(viewModel)
        store.items.value = emptyList()

        assertThat(stateOf(viewModel) { it.item == null }.isLoading).isFalse()
    }

    @Test
    fun `copying uses the full path and is confirmed for a moment`() = runTest(timeout = 10.seconds) {
        store.items.value = listOf(item("a"))
        val viewModel = show("a")

        stateOf(viewModel)
        viewModel.onAction(ItemDetailAction.OnCopyPathClick)
        runCurrent()

        assertThat(system.calls).containsExactly("copy /home/sam/app/a")
        assertThat(stateOf(viewModel) { it.isPathCopied }.item).isNotNull()
        assertThat(stateOf(viewModel) { !it.isPathCopied }.item).isNotNull()
        assertThat(currentTime).isEqualTo(2_000L)
    }

    @Test
    fun `a failed action is explained and forgotten with the next item`() = runTest(timeout = 10.seconds) {
        store.items.value = listOf(item("a"), item("b"))
        system.works = false
        val viewModel = show("a")

        stateOf(viewModel)
        viewModel.onAction(ItemDetailAction.OnOpenFolderClick)
        assertThat(stateOf(viewModel) { it.notice != null }.item?.id).isEqualTo(ItemId("a"))
        viewModel.show(ItemId("b"))

        assertThat(stateOf(viewModel) { it.item?.id == ItemId("b") }.notice).isNull()
    }
}
