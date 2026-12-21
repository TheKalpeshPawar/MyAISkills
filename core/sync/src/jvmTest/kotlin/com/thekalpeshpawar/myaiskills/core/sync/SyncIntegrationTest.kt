package com.thekalpeshpawar.myaiskills.core.sync

import androidx.room.Room
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.dataModule
import com.thekalpeshpawar.myaiskills.core.database.AppDatabase
import com.thekalpeshpawar.myaiskills.core.database.databaseModule
import com.thekalpeshpawar.myaiskills.core.database.open
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.scan.AgentDetector
import com.thekalpeshpawar.myaiskills.core.scan.scanModule
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class SyncIntegrationTest {
    private val root: File = createTempDirectory("sync").toFile().canonicalFile
    private val app = File(root, "app")

    private val koin = koinApplication {
        modules(
            databaseModule,
            dataModule,
            scanModule,
            syncModule,
            module {
                single { PathStyle.LINUX }
                single { Room.inMemoryDatabaseBuilder<AppDatabase>().open(Dispatchers.IO) }
            },
        )
    }.koin

    @AfterTest
    fun tearDown() {
        koin.get<AppDatabase>().close()
        koin.close()
        root.deleteRecursively()
    }

    private fun skill(name: String, text: String): ItemId {
        val folder = File(app, ".claude/skills/$name").apply { mkdirs() }
        File(folder, "SKILL.md").writeText(text)
        return ItemId(folder.path)
    }

    @Test
    fun `real files are scanned, saved and compared`() = runTest {
        val edited = skill("edited", "one")
        val deleted = skill("deleted", "one")
        val same = skill("same", "one")
        val sources = koin.get<SourceLocalDataSource>()
        val engine = koin.get<SyncEngine>()
        val picked = (koin.get<AgentDetector>().resolve(app.path) as Result.Success).data
        sources.addDirectory(picked.path, picked.repositoryRoot)
        sources.setGlobalChoice(setOf(AgentId("claude")))
        val source = SourceId.Directory(picked.path)

        assertThat(engine.scan(source)).containsExactly(SourceReport(source, added = setOf(edited, deleted, same)))

        skill("edited", "two")
        File(deleted.value).deleteRecursively()
        val new = skill("new", "one")

        assertThat(engine.scan(source)).containsExactly(
            SourceReport(source, added = setOf(new), changed = setOf(edited), removed = setOf(deleted)),
        )
        val group = koin.get<LibraryObserver>().library.first().groups.single { it.source == source }
        assertThat(group.items.map { it.name }).isEqualTo(listOf("edited", "new", "same"))
    }
}
