package com.thekalpeshpawar.myaiskills.core.data

import androidx.room.Room
import androidx.sqlite.SQLiteException
import app.cash.turbine.test
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.containsExactlyInAnyOrder
import assertk.assertions.hasSize
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.database.AppDatabase
import com.thekalpeshpawar.myaiskills.core.database.open
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.AgentSelection
import com.thekalpeshpawar.myaiskills.core.model.AppScale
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
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest

class LocalDataIntegrationTest {
    private val folder: File = createTempDirectory("myaiskills").toFile()
    private lateinit var database: AppDatabase

    private val claude = AgentId("claude")
    private val grok = AgentId("grok")
    private val app = SourceId.Directory(path("/work/app"))

    private val sources get() = RoomSourceDataSource(database.sourceDao(), PathStyle.LINUX, setOf(claude, grok))
    private val items get() = RoomItemDataSource(database.itemDao(), PathStyle.LINUX)
    private val settings get() = RoomSettingsDataSource(database.settingDao(), PathStyle.LINUX)
    private val summaries get() = RoomSummaryDataSource(database.summaryDao())

    @BeforeTest
    fun setUp() = openDatabase()

    @AfterTest
    fun tearDown() {
        database.close()
        folder.deleteRecursively()
    }

    private fun openDatabase() {
        database = Room.databaseBuilder<AppDatabase>(File(folder, "test.db").absolutePath).open(Dispatchers.IO)
    }

    private fun restart() {
        database.close()
        openDatabase()
    }

    private fun path(raw: String) = checkNotNull(DirectoryPath.parse(raw, PathStyle.LINUX))

    private fun fingerprint(vararg files: Pair<String, String>) =
        ContentFingerprint("SKILL.md", files.associate { (path, hash) -> path to ContentHash(hash) })

    private fun item(
        id: String,
        source: SourceId = app,
        details: ItemDetails = ItemDetails.Skill,
        fingerprint: ContentFingerprint = fingerprint("SKILL.md" to "1", "run.sh" to "2"),
    ) = Item(
        id = ItemId(id),
        agent = claude,
        source = source,
        name = "review 👨‍👩‍👧",
        description = null,
        path = "/work/app/.claude/$id",
        originalPath = "/shared/$id",
        details = details,
        fingerprint = fingerprint,
    )

    private fun summary(fingerprint: ContentFingerprint, text: String = "Reviews code.", model: String? = null) =
        Summary(fingerprint, text, writer = "Claude Code", model, createdAt = Instant.fromEpochMilliseconds(5))

    @Test
    fun `everything the user set survives a restart`() = runTest {
        sources.addDirectory(path("/work/app"), repositoryRoot = path("/work"))
        sources.setGlobalChoice(setOf(claude, grok))
        sources.setOwnChoice(app, setOf(grok))
        items.replaceItems(app, listOf(item("a")))
        summaries.saveSummary(ItemId("a"), summary(item("a").fingerprint))

        restart()

        assertThat(sources.sources.first())
            .containsExactly(Source(SourceId.Global), Source(app, path("/work")))
        assertThat(sources.selection.first())
            .isEqualTo(AgentSelection(setOf(claude, grok), mapOf(app to setOf(grok))))
        assertThat(items.items.first()).containsExactly(item("a"))
        assertThat(summaries.summaries.first()).containsExactly(summary(item("a").fingerprint))
    }

    @Test
    fun `the size of the app survives a restart`() = runTest {
        assertThat(settings.scale.first()).isEqualTo(AppScale.Normal)
        settings.saveScale(AppScale.of(150))
        settings.saveScale(AppScale.of(130))

        restart()

        assertThat(settings.scale.first()).isEqualTo(AppScale.of(130))
    }

    @Test
    fun `collapsed groups survive a restart until their folder is removed`() = runTest {
        val other = SourceId.Directory(path("/work/50%_done"))
        listOf(app, other).forEach { sources.addDirectory(it.path, repositoryRoot = null) }
        settings.saveScale(AppScale.of(130))
        listOf(SourceId.Global, app, other).forEach { settings.saveCollapsed(it, isCollapsed = true) }
        settings.saveCollapsed(SourceId.Global, isCollapsed = false)

        restart()
        assertThat(settings.collapsedSources.first()).isEqualTo(setOf(app, other))
        sources.removeDirectory(app)
        sources.addDirectory(app.path, repositoryRoot = null)

        assertThat(settings.collapsedSources.first()).isEqualTo(setOf(other))
        assertThat(settings.scale.first()).isEqualTo(AppScale.of(130))
    }

    @Test
    fun `a summary keeps who wrote it`() = runTest {
        val written = summary(fingerprint("SKILL.md" to "1"), model = "opus")
        summaries.saveSummary(ItemId("a"), written)

        assertThat(summaries.getLastSummary(ItemId("a"))).isEqualTo(Result.Success(written))
    }

    @Test
    fun `a new database has the global source`() = runTest {
        assertThat(sources.sources.first()).containsExactly(Source(SourceId.Global))
        assertThat(sources.selection.first()).isEqualTo(AgentSelection(setOf(claude, grok)))
    }

    @Test
    fun `every item type keeps its details`() = runTest {
        val all = listOf(
            item("skill"),
            item("agent", details = ItemDetails.Agent),
            item("command", details = ItemDetails.Command),
            item("plugin", details = ItemDetails.Plugin("1.2.0")),
            item("unversioned", details = ItemDetails.Plugin(null)),
            item("hook", details = ItemDetails.Hook("PreToolUse", "Bash", "run.sh", "/run.sh")),
            item("bare hook", details = ItemDetails.Hook("Stop", null, "", null)),
        )

        items.replaceItems(app, all)

        assertThat(items.items.first()).containsExactlyInAnyOrder(*all.toTypedArray())
    }

    @Test
    fun `replacing the items of one source keeps those of others`() = runTest {
        items.replaceItems(SourceId.Global, listOf(item("g", SourceId.Global)))
        items.replaceItems(app, listOf(item("old")))

        items.replaceItems(app, listOf(item("new")))

        assertThat(items.items.first().map { it.id.value }).containsExactlyInAnyOrder("g", "new")
    }

    @Test
    fun `a failed replace keeps the previous items`() = runTest {
        items.replaceItems(app, listOf(item("old")))

        val result = items.replaceItems(app, listOf(item("same"), item("same")))

        assertThat(result).isEqualTo(Result.Error(DataError.Local.UNKNOWN))
        assertThat(items.items.first()).containsExactly(item("old"))
    }

    @Test
    fun `an unknown item is not found`() = runTest {
        assertThat(items.getItem(ItemId("missing"))).isEqualTo(Result.Error(DataError.Local.NOT_FOUND))
    }

    @Test
    fun `adding the same directory twice keeps its choice and adds no second source`() = runTest {
        sources.addDirectory(path("/work/app"), null)
        sources.setOwnChoice(app, setOf(grok))

        sources.addDirectory(path("/work/app/"), null)

        assertThat(sources.sources.first()).hasSize(2)
        assertThat(sources.selection.first().agentsFor(app)).isEqualTo(setOf(grok))
    }

    @Test
    fun `removing a directory removes its items and choice but keeps summaries`() = runTest {
        sources.addDirectory(path("/work/app"), null)
        sources.setOwnChoice(app, setOf(grok))
        items.replaceItems(app, listOf(item("a")))
        summaries.saveSummary(ItemId("a"), summary(item("a").fingerprint))

        sources.removeDirectory(app)
        sources.addDirectory(path("/work/app"), null)

        assertThat(items.items.first()).isEmpty()
        assertThat(sources.selection.first().followsGlobal(app)).isEqualTo(true)
        assertThat(summaries.summaries.first()).hasSize(1)
    }

    @Test
    fun `the global source can be switched off and follow the global choice again`() = runTest {
        sources.setGlobalChoice(setOf(claude))

        sources.setOwnChoice(SourceId.Global, emptySet())
        assertThat(sources.selection.first().agentsFor(SourceId.Global)).isEmpty()

        sources.setOwnChoice(SourceId.Global, null)
        assertThat(sources.selection.first().agentsFor(SourceId.Global)).isEqualTo(setOf(claude))
        assertThat(sources.sources.first()).containsExactly(Source(SourceId.Global))
    }

    @Test
    fun `equal content shares a summary and changed content keeps the last one`() = runTest {
        val written = fingerprint("SKILL.md" to "1", "run.sh" to "2")
        summaries.saveSummary(ItemId("a"), summary(written))

        val reordered = fingerprint("run.sh" to "2", "SKILL.md" to "1")
        val changed = fingerprint("SKILL.md" to "9", "run.sh" to "2")

        assertThat(summaries.getSummary(reordered)).isEqualTo(Result.Success(summary(written)))
        assertThat(summaries.getSummary(changed)).isEqualTo(Result.Success(null))
        assertThat(summaries.getLastSummary(ItemId("a"))).isEqualTo(Result.Success(summary(written)))
        assertThat(summaries.getLastSummary(ItemId("b"))).isEqualTo(Result.Success(null))
    }

    @Test
    fun `choosing no agent at all is kept`() = runTest {
        sources.setGlobalChoice(emptySet())

        restart()

        assertThat(sources.selection.first()).isEqualTo(AgentSelection(emptySet()))
        assertThat(sources.sources.first()).containsExactly(Source(SourceId.Global))
    }

    @Test
    fun `observers see new items`() = runTest {
        items.items.test {
            assertThat(awaitItem()).isEmpty()
            items.replaceItems(app, listOf(item("a")))
            assertThat(awaitItem()).hasSize(1)
        }
    }

    @Test
    fun `a full disk is reported as such`() {
        assertThat(SQLiteException("Error code: 13, message: database or disk is full").toDataError())
            .isEqualTo(DataError.Local.DISK_FULL)
        assertThat(SQLiteException("Error code: 1, message: near line 13").toDataError())
            .isEqualTo(DataError.Local.UNKNOWN)
    }
}
