package com.thekalpeshpawar.myaiskills.core.handover

import androidx.room.Room
import assertk.assertThat
import assertk.assertions.isEqualTo
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.data.ItemLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SummaryLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.dataModule
import com.thekalpeshpawar.myaiskills.core.database.AppDatabase
import com.thekalpeshpawar.myaiskills.core.database.databaseModule
import com.thekalpeshpawar.myaiskills.core.database.open
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.scan.AgentDetector
import com.thekalpeshpawar.myaiskills.core.scan.scanModule
import com.thekalpeshpawar.myaiskills.core.sync.SyncRunner
import com.thekalpeshpawar.myaiskills.core.sync.syncModule
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class SummaryImporterIntegrationTest {
    private val root: File = createTempDirectory("import").toFile().canonicalFile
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
                single { PathStyle.LINUX }
                single { files }
                single { Room.inMemoryDatabaseBuilder<AppDatabase>().open(Dispatchers.IO) }
            },
        )
    }.koin

    private val runner = koin.get<SyncRunner>()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val importer = SummaryImporter(koin.get(), koin.get(), runner, files, scope, interval = 50.milliseconds)

    @AfterTest
    fun tearDown() {
        scope.cancel()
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

    private suspend fun sync(source: SourceId) {
        runner.sync(source)
        withTimeout(10.seconds) { runner.state.first { !it.isRunning } }
    }

    private suspend fun items() = koin.get<ItemLocalDataSource>().items.first()

    private suspend fun keyOf(name: String) = items().first { it.name == name }.fingerprint.toContentKey()

    private suspend fun summariesByName(): Map<String, String?> = items().associate { item ->
        item.name to (koin.get<SummaryLocalDataSource>().getSummary(item.fingerprint) as Result.Success).data?.text
    }

    private fun entry(content: String, summary: String) = """{"content":"$content","summary":"$summary","agent":"Claude Code"}"""

    private fun write(vararg entries: String) = writeText("""{"version":1,"summaries":[${entries.joinToString(",")}]}""")

    private fun writeText(text: String) {
        files.folder.mkdirs()
        files.summaries.writeText(text)
    }

    private suspend fun reportWhere(fits: (ImportReport) -> Boolean) =
        withTimeout(10.seconds) { importer.report.first { it != null && fits(it) } }

    @Test
    fun `summaries are imported without a click and equal items share them`() = runBlocking {
        skill("one", "same")
        skill("copy", "same")
        skill("two", "2")
        sync(addApp())
        importer.start()

        write(entry(keyOf("one"), "First."), entry("gone", "Lost."))
        assertThat(reportWhere { it.imported == 1 })
            .isEqualTo(ImportReport(imported = 1, refused = mapOf(RefusalReason.OUTDATED to 1)))
        assertThat(summariesByName()).isEqualTo(mapOf("one" to "First.", "copy" to "First.", "two" to null))

        write(entry(keyOf("one"), "Better."), entry(keyOf("two"), "Second."))
        reportWhere { it.imported == 2 }
        assertThat(summariesByName()).isEqualTo(mapOf("one" to "Better.", "copy" to "Better.", "two" to "Second."))
    }

    @Test
    fun `a file from before the start waits for the sync that finds its items`() = runBlocking {
        skill("one", "1")
        val source = addApp()
        sync(source)
        val key = keyOf("one")
        write(entry(key, "First."))
        skill("one", "changed")
        sync(source)
        importer.start()
        reportWhere { it.refused == mapOf(RefusalReason.OUTDATED to 1) }

        skill("one", "1")
        runner.sync(source)
        reportWhere { it.imported == 1 }
        assertThat(summariesByName()).isEqualTo(mapOf("one" to "First."))
    }

    @Test
    fun `a broken file changes nothing and a repaired one is used`() = runBlocking {
        skill("one", "1")
        sync(addApp())
        write(entry(keyOf("one"), "First."))
        importer.start()
        reportWhere { it.imported == 1 }

        writeText("""{"version":1,"summaries":[{"content":""")
        reportWhere { it.problem == ImportProblem.Unreadable }
        writeText("""{"version":2,"summaries":[]}""")
        reportWhere { it.problem == ImportProblem.OtherVersion }
        assertThat(summariesByName()).isEqualTo(mapOf("one" to "First."))

        write(entry(keyOf("one"), "Second."))
        reportWhere { it.imported == 1 }
        assertThat(summariesByName()).isEqualTo(mapOf("one" to "Second."))

        files.summaries.delete()
        withTimeout(10.seconds) { importer.report.first { it == null } }
        assertThat(summariesByName()).isEqualTo(mapOf("one" to "Second."))
    }
}
