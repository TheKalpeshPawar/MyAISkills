package com.thekalpeshpawar.myaiskills.core.catalogue

import assertk.assertThat
import assertk.assertions.contains
import assertk.assertions.containsNone
import assertk.assertions.isEmpty
import assertk.assertions.isEqualTo
import assertk.assertions.isNotEmpty
import assertk.assertions.isTrue
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.model.OverrideRule
import kotlin.test.Test

class AgentCatalogueTest {
    private val entries = AgentCatalogue.entries
    private val folders = entries.flatMap { listOfNotNull(it.projectFolder, it.globalFolder) }

    private fun entry(id: String) = entries.single { it.agent.id.value == id }

    @Test
    fun `ids and names are unique`() {
        assertThat(entries.map { it.agent.id }.toSet().size).isEqualTo(entries.size)
        assertThat(entries.map { it.agent.name }.toSet().size).isEqualTo(entries.size)
    }

    @Test
    fun `no two agents claim the same folder`() {
        val project = entries.mapNotNull { it.projectFolder?.path }
        val global = entries.mapNotNull { it.globalFolder?.path }

        assertThat(project.toSet().size).isEqualTo(project.size)
        assertThat(global.toSet().size).isEqualTo(global.size)
    }

    @Test
    fun `paths are relative and stay inside their folder`() {
        val paths = folders.map { it.path } + folders.flatMap { it.locations }.map { it.path }

        paths.forEach { path ->
            val names = path.split("/")
            assertThat(names, name = path).containsNone("", ".", "..", "~")
            assertThat('\\' !in path && ':' !in path, name = path).isTrue()
        }
    }

    @Test
    fun `every folder has locations and lists none of them twice`() {
        folders.forEach { folder ->
            assertThat(folder.locations, name = folder.path).isNotEmpty()
            assertThat(folder.locations.map { it.path }.toSet().size, name = folder.path)
                .isEqualTo(folder.locations.size)
        }
    }

    @Test
    fun `an override policy exists only for a type the agent has`() {
        entries.forEach { entry ->
            val types = listOfNotNull(entry.projectFolder, entry.globalFolder)
                .flatMap { it.locations }
                .map { it.type }
                .toSet()
            assertThat(entry.agent.overridePolicies.keys - types, name = entry.agent.name).isEmpty()
        }
    }

    @Test
    fun `hooks never override each other`() {
        entries.mapNotNull { it.agent.overridePolicies[ItemType.HOOK] }.forEach { policy ->
            assertThat(policy.rule).isEqualTo(OverrideRule.ALL_APPLY)
        }
    }

    @Test
    fun `formats match the type of their location`() {
        val expected = mapOf(
            ItemFormat.SKILL_FOLDERS to setOf(ItemType.SKILL),
            ItemFormat.MARKDOWN_FILES to setOf(ItemType.AGENT, ItemType.COMMAND),
            ItemFormat.TOML_FILES to setOf(ItemType.AGENT, ItemType.COMMAND),
            ItemFormat.JSON_HOOK_FILE to setOf(ItemType.HOOK),
            ItemFormat.JSON_HOOK_FOLDER to setOf(ItemType.HOOK),
            ItemFormat.TOML_HOOK_FILE to setOf(ItemType.HOOK),
            ItemFormat.PLUGIN_FOLDERS to setOf(ItemType.PLUGIN),
            ItemFormat.PLUGIN_SCRIPTS to setOf(ItemType.PLUGIN),
            ItemFormat.PLUGIN_REGISTRY to setOf(ItemType.PLUGIN),
        )

        folders.flatMap { it.locations }.forEach { location ->
            assertThat(expected.getValue(location.format), name = location.path).contains(location.type)
        }
    }

    @Test
    fun `OpenCode keeps global items outside its project folder name`() {
        assertThat(entry("opencode").projectFolder?.path).isEqualTo(".opencode")
        assertThat(entry("opencode").globalFolder?.path).isEqualTo(".config/opencode")
    }

    @Test
    fun `Claude lets global skills win but nearest agents win`() {
        val policies = entry("claude").agent.overridePolicies

        assertThat(policies[ItemType.SKILL]?.rule).isEqualTo(OverrideRule.GLOBAL_WINS)
        assertThat(policies[ItemType.AGENT]?.rule).isEqualTo(OverrideRule.NEAREST_WINS)
    }
}
