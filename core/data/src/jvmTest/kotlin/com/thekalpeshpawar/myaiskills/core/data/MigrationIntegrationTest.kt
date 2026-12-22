package com.thekalpeshpawar.myaiskills.core.data

import androidx.room.Room
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import androidx.sqlite.execSQL
import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import com.thekalpeshpawar.myaiskills.core.database.AppDatabase
import com.thekalpeshpawar.myaiskills.core.database.open
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.AppScale
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class MigrationIntegrationTest {
    private val folder: File = createTempDirectory("myaiskills").toFile()
    private val file = File(folder, "test.db")

    @AfterTest
    fun tearDown() {
        folder.deleteRecursively()
    }

    private fun JsonObject.text(key: String) = getValue(key).jsonPrimitive.content

    /** Creates a database of an earlier version from its exported schema. */
    private fun createDatabase(version: Int, vararg statements: String) {
        val schema = File("../database/schemas/${AppDatabase::class.qualifiedName}/$version.json").readText()
        val tables = Json.parseToJsonElement(schema).jsonObject.getValue("database").jsonObject
            .getValue("entities").jsonArray.map { it.jsonObject }
        val create = tables.flatMap { table ->
            val indices = table["indices"]?.jsonArray.orEmpty().map { it.jsonObject }
            (listOf(table) + indices).map { it.text("createSql").replace("\${TABLE_NAME}", table.text("tableName")) }
        }
        val connection = BundledSQLiteDriver().open(file.absolutePath)
        (create + statements + "PRAGMA user_version = $version").forEach(connection::execSQL)
        connection.close()
    }

    @Test
    fun `an old database keeps its sources and choices and drops everything about AI services`() = runTest {
        val settings = mapOf(
            1 to listOf("INSERT INTO summary_settings VALUES ('claude', 'sonnet', 7, 0)"),
            2 to listOf(
                "INSERT INTO summary_settings VALUES ('provider:deepseek', NULL, 7, 0)",
                "INSERT INTO provider_settings VALUES ('deepseek', 'API_KEY', 'flash', NULL, 0)",
            ),
        )
        settings.forEach { (version, statements) ->
            createDatabase(
                version,
                "INSERT INTO source VALUES ('/work/app', NULL, 1)",
                "INSERT INTO selected_agent VALUES ('/work/app', 'grok')",
                "INSERT INTO item (id, agent, sourceId, type, name, path, mainFile) " +
                    "VALUES ('a', 'grok', '/work/app', 'SKILL', 'review', '/work/app/.grok/a', 'SKILL.md')",
                "INSERT INTO summary VALUES ('{}', 'Old text.', 'local', 'small', 5)",
                "INSERT INTO summarized_item VALUES ('a', '{}')",
                *statements.toTypedArray(),
            )

            val database = Room.databaseBuilder<AppDatabase>(file.absolutePath).open(Dispatchers.IO)

            val sources = RoomSourceDataSource(database.sourceDao(), PathStyle.LINUX, emptySet())
            val app = sources.sources.first().last().id
            assertThat(app.toKey(), name = "version $version").isEqualTo("/work/app")
            assertThat(sources.selection.first().agentsFor(app)).isEqualTo(setOf(AgentId("grok")))
            assertThat(RoomItemDataSource(database.itemDao(), PathStyle.LINUX).items.first().map { it.name })
                .containsExactly("review")
            assertThat(RoomSummaryDataSource(database.summaryDao()).summaries.first()).isEmpty()
            database.close()
            folder.listFiles().orEmpty().forEach { it.delete() }
        }
    }

    @Test
    fun `a database of version 3 keeps its summaries`() = runTest {
        val fingerprint = """{"mainFile":"SKILL.md","files":[{"path":"SKILL.md","hash":"1"}]}"""
        createDatabase(
            version = 3,
            "INSERT INTO source VALUES ('/work/app', NULL, 0)",
            "INSERT INTO summary VALUES ('$fingerprint', 'Reviews code.', 'Claude Code', NULL, 5)",
            "INSERT INTO summarized_item VALUES ('a', '$fingerprint')",
        )

        val database = Room.databaseBuilder<AppDatabase>(file.absolutePath).open(Dispatchers.IO)

        assertThat(RoomSummaryDataSource(database.summaryDao()).summaries.first().map { it.text })
            .containsExactly("Reviews code.")
        assertThat(database.sourceDao().getSources().map { it.id }).containsExactly("/work/app")
        assertThat(RoomSettingsDataSource(database.settingDao(), PathStyle.LINUX).scale.first()).isEqualTo(AppScale.Normal)
        database.close()
    }
}
