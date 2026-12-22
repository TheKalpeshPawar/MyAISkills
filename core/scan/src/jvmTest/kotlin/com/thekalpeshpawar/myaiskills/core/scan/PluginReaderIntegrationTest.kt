package com.thekalpeshpawar.myaiskills.core.scan

import assertk.assertThat
import assertk.assertions.containsExactly
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.thekalpeshpawar.myaiskills.core.catalogue.AgentCatalogue
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.DetectedFolder
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.pathStyleOf
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import java.io.File
import kotlin.io.path.createTempDirectory
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest

class PluginReaderIntegrationTest {
    private val home: File = createTempDirectory("plugins").toFile().canonicalFile
    private val reader = CatalogueItemReader(AgentCatalogue.entries, locationReaders(home.path), Dispatchers.IO)

    @AfterTest
    fun tearDown() {
        home.deleteRecursively()
    }

    private fun file(path: String, text: String = "x"): File =
        File(home, path).apply { parentFile.mkdirs() }.apply { writeText(text) }

    private suspend fun readGlobal(agent: String, folder: String): ReadResult {
        val path = checkNotNull(DirectoryPath.parse(File(home, folder).path, pathStyleOf()))
        return reader.read(DetectedFolder(AgentId(agent), SourceId.Global, path))
    }

    private fun registry(vararg installs: Pair<String, String>) = file(
        ".claude/plugins/installed_plugins.json",
        installs.joinToString(",", """{"version": 2, "plugins": {""", "}}") { (key, path) ->
            """"$key": [{"scope": "user", "installPath": "${path.replace('\\', '/')}", "version": "1.2.0"}]"""
        },
    )

    @Test
    fun `an installed plugin is listed with everything inside it`() = runTest {
        val plugin = ".claude/plugins/cache/market/tools/1.2.0"
        file("$plugin/.claude-plugin/plugin.json", """{"name": "team-tools", "description": "Helps the team."}""")
        file("$plugin/README.md")
        file("$plugin/.in_use/123")
        file("$plugin/skills/review/SKILL.md", "---\nname: review\n---\n")
        file("$plugin/agents/team/a.md", "---\nname: helper\n---\n")
        file("$plugin/commands/git/commit.md")
        file("$plugin/hooks/hooks.json", """{"hooks": {"Stop": [{"hooks": [{"command": "${'$'}{CLAUDE_PLUGIN_ROOT}/bin/done.sh"}]}]}}""")
        val script = file("$plugin/bin/done.sh")
        registry("tools@market" to "$home/$plugin")

        val items = readGlobal("claude", ".claude").items

        assertThat(items.map { it.name }).containsExactly(
            "team-tools",
            "team-tools:review",
            "team-tools:helper",
            "team-tools:git:commit",
            "team-tools:done",
        )
        val main = items.first()
        assertThat(main.details).isEqualTo(ItemDetails.Plugin("1.2.0"))
        assertThat(main.description).isEqualTo("Helps the team.")
        assertThat(main.fingerprint.mainFile).isEqualTo("README.md")
        assertThat(main.fingerprint.files.keys.any { it.startsWith(".in_use") }).isEqualTo(false)
        assertThat(main.originalPath).isNull()
        assertThat(items.drop(1).map { it.plugin }.toSet()).isEqualTo(setOf(main.id))
        assertThat((items.last().details as ItemDetails.Hook).scriptPath).isEqualTo(script.path)
    }

    @Test
    fun `a plugin without a description file uses its registry name`() = runTest {
        file("cache/plain/skills/a/SKILL.md")
        registry("plain@market" to "$home/cache/plain")

        assertThat(readGlobal("claude", ".claude").items.map { it.name }).containsExactly("plain", "plain:a")
    }

    @Test
    fun `a missing plugin and a broken registry are reported`() = runTest {
        registry("gone@market" to "$home/gone")
        assertThat(readGlobal("claude", ".claude"))
            .isEqualTo(ReadResult(problems = listOf(ReadProblem(File(home, "gone").path, ReadFailure.BROKEN_LINK))))

        val broken = file(".claude/plugins/installed_plugins.json", "{")
        assertThat(readGlobal("claude", ".claude"))
            .isEqualTo(ReadResult(problems = listOf(ReadProblem(broken.path, ReadFailure.UNREADABLE))))
    }

    @Test
    fun `the same plugin installed for two projects is listed once`() = runTest {
        file("cache/shared/plugin.json", """{"name": "shared"}""")
        file(
            ".claude/plugins/installed_plugins.json",
            """{"plugins": {"shared@m": [{"installPath": "${home.invariantSeparatorsPath}/cache/shared"}, {"installPath": "${home.invariantSeparatorsPath}/cache/shared"}]}}""",
        )

        assertThat(readGlobal("claude", ".claude").items.map { it.name }).containsExactly("shared")
    }

    @Test
    fun `plugin folders are found below a marketplace folder`() = runTest {
        file(".copilot/installed-plugins/market/one/plugin.json", """{"name": "one", "version": "2.0"}""")
        file(".copilot/installed-plugins/_direct/two/skills/x/SKILL.md")
        file(".copilot/installed-plugins/empty/readme.txt")
        file(".gemini/extensions/ext/gemini-extension.json", """{"name": "ext"}""")
        file(".gemini/extensions/ext/commands/go.toml", "description = \"Goes.\"")

        assertThat(readGlobal("copilot", ".copilot").items.map { it.name }).containsExactly("two", "two:x", "one")
        assertThat(readGlobal("gemini", ".gemini").items.map { it.name to it.description })
            .containsExactly("ext" to null, "ext:go" to "Goes.")
    }

    @Test
    fun `OpenCode plugins are script files and package folders`() = runTest {
        file(".config/opencode/plugins/notify.js")
        file(".config/opencode/plugins/reviewer/index.ts")
        file(".config/opencode/plugins/acme/package.json", """{"name": "@acme/plugin", "version": "3.1.0"}""")
        file(".config/opencode/plugins/notes.txt")
        file(".config/opencode/plugins/data/file.json")

        val items = readGlobal("opencode", ".config/opencode").items

        assertThat(items.map { it.name }).containsExactly("@acme/plugin", "notify", "reviewer")
        assertThat(items[0].details).isEqualTo(ItemDetails.Plugin("3.1.0"))
        assertThat(items[1].fingerprint.files.keys).isEqualTo(setOf("notify.js"))
    }
}
