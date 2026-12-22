package com.thekalpeshpawar.myaiskills.core.handover

import androidx.room.Room
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import assertk.assertions.isTrue
import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SummaryLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.dataModule
import com.thekalpeshpawar.myaiskills.core.database.AppDatabase
import com.thekalpeshpawar.myaiskills.core.database.databaseModule
import com.thekalpeshpawar.myaiskills.core.database.open
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.pathStyleOf
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.model.Summary
import com.thekalpeshpawar.myaiskills.core.scan.AgentDetector
import com.thekalpeshpawar.myaiskills.core.scan.scanModule
import com.thekalpeshpawar.myaiskills.core.sync.LibraryObserver
import com.thekalpeshpawar.myaiskills.core.sync.SyncRunner
import com.thekalpeshpawar.myaiskills.core.sync.syncModule
import java.io.File
import java.io.IOException
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.seconds
import kotlin.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class LibraryExporterIntegrationTest {
    private val root: File = createTempDirectory("export").toFile().canonicalFile
    private val app = File(root, "app")
    private val files = HandoverFiles(File(root, "data"))

    private val koin = koinApplication {
        allowOverride(true)
        modules(
            databaseModule,
            dataModule,
            scanModule,
            syncModule,
            handoverModule,
            module {
                single { pathStyleOf() }
                single { files }
                single { Room.inMemoryDatabaseBuilder<AppDatabase>().open(Dispatchers.IO) }
            },
        )
    }.koin

    private val runner = koin.get<SyncRunner>()
    private val exporter = koin.get<LibraryExporter>()

    @AfterTest
    fun tearDown() {
        koin.get<AppDatabase>().close()
        koin.close()
        root.deleteRecursively()
    }

    private fun skill(name: String, text: String) =
        File(app, ".claude/skills/$name/SKILL.md").apply { parentFile.mkdirs() }.writeText(text)

    private suspend fun addApp(): SourceId {
        val sources = koin.get<SourceLocalDataSource>()
        val picked = (koin.get<AgentDetector>().resolve(app.path) as Result.Success).data
        sources.addDirectory(picked.path, picked.repositoryRoot)
        sources.setGlobalChoice(setOf(AgentId("claude")))
        return SourceId.Directory(picked.path)
    }

    private suspend fun waitUntil(isDone: () -> Boolean) = withTimeout(10.seconds) { while (!isDone()) delay(10) }

    /** Returns the status of each item, or nothing while the file is missing or being replaced. */
    private fun statuses(): Map<String, SummaryStatus> = try {
        Json.decodeFromString<LibraryFile>(files.library.readText()).items.associate { it.name to it.status }
    } catch (_: IOException) {
        emptyMap()
    }

    @Test
    fun `the file follows scans and summaries and returns after it was deleted`() = runBlocking {
        skill("one", "1")
        skill("two", "2")
        val source = addApp()
        exporter.start()
        waitUntil { files.library.exists() }

        runner.sync(source)
        waitUntil { statuses() == mapOf("one" to SummaryStatus.NEW, "two" to SummaryStatus.NEW) }

        val one = koin.get<LibraryObserver>().library.first().groups.flatMap { it.items }.single { it.name == "one" }
        koin.get<SummaryLocalDataSource>().saveSummary(
            one.id,
            Summary(one.fingerprint, "First.", "Claude Code", model = null, createdAt = Instant.fromEpochMilliseconds(0)),
        )
        waitUntil { statuses()["one"] == SummaryStatus.DONE }

        skill("one", "changed")
        runner.sync(source)
        waitUntil { statuses()["one"] == SummaryStatus.CHANGED }

        files.library.delete()
        runner.sync(source)
        waitUntil { statuses().size == 2 }
        assertThat(files.folder.list().orEmpty().toList()).containsExactly("library.json")
        assertThat(exporter.problem.value).isNull()
    }

    @Test
    fun `a file that another program reads is replaced once it is closed`() = runBlocking {
        skill("one", "1")
        val source = addApp()
        exporter.start()
        waitUntil { files.library.exists() }

        files.library.inputStream().use {
            runner.sync(source)
            withTimeout(10.seconds) { runner.state.first { it.latest.isNotEmpty() && !it.isRunning } }
            delay(300)
        }

        waitUntil { statuses().size == 1 }
        assertThat(exporter.problem.value).isNull()
    }

    @Test
    fun `a file that cannot be written is reported and does not stop the scan`() = runBlocking {
        skill("one", "1")
        val source = addApp()
        files.folder.parentFile.mkdirs()
        files.folder.writeText("This file is in the way.")
        exporter.start()
        withTimeout(10.seconds) { exporter.problem.first { it == DataError.Local.UNKNOWN } }

        runner.sync(source)
        withTimeout(10.seconds) { runner.state.first { it.latest.isNotEmpty() && !it.isRunning } }
        assertThat(runner.state.value.latest.single().added.size).isEqualTo(1)

        assertThat(files.folder.delete()).isTrue()
        runner.sync(source)
        waitUntil { statuses().size == 1 }
        withTimeout(10.seconds) { exporter.problem.first { it == null } }
        Unit
    }
}
