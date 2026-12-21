package com.thekalpeshpawar.myaiskills.core.catalogue

import com.thekalpeshpawar.myaiskills.core.model.Agent
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.model.OverridePolicy
import com.thekalpeshpawar.myaiskills.core.model.OverrideRule
import com.thekalpeshpawar.myaiskills.core.model.ParentReach

/** The AI agents that the app knows. */
object AgentCatalogue {
    val entries: List<CatalogueEntry> = listOf(
        claude(),
        openCode(),
        codex(),
        gemini(),
        copilot(),
        cursor(),
        grok(),
        qwen(),
        sharedAgents(),
    )

    /** Returns an agent's name, for example `Claude Code`, or its key when the agent is not known. */
    fun nameOf(id: AgentId): String = entries.firstOrNull { it.agent.id == id }?.agent?.name ?: id.value
}

private val allApply = OverridePolicy(OverrideRule.ALL_APPLY)

private fun nearestWins(reach: ParentReach) = OverridePolicy(OverrideRule.NEAREST_WINS, reach)

private fun skills(nesting: Nesting = Nesting.NONE) =
    ItemLocation(ItemType.SKILL, "skills", ItemFormat.SKILL_FOLDERS, nesting)

private fun markdownAgents(nesting: Nesting = Nesting.NONE) =
    ItemLocation(ItemType.AGENT, "agents", ItemFormat.MARKDOWN_FILES, nesting)

private fun markdownCommands(nesting: Nesting) =
    ItemLocation(ItemType.COMMAND, "commands", ItemFormat.MARKDOWN_FILES, nesting, usesFileName = true)

private fun hookFile(path: String) = ItemLocation(ItemType.HOOK, path, ItemFormat.JSON_HOOK_FILE)

private fun hookFolder() = ItemLocation(ItemType.HOOK, "hooks", ItemFormat.JSON_HOOK_FOLDER)

private fun pluginFolders(path: String) = ItemLocation(ItemType.PLUGIN, path, ItemFormat.PLUGIN_FOLDERS)

private fun claude(): CatalogueEntry {
    val shared = listOf(
        skills(),
        markdownAgents(Nesting.UNNAMED),
        markdownCommands(Nesting.COLON),
        hookFile("settings.json"),
    )
    return CatalogueEntry(
        agent = Agent(
            id = AgentId("claude"),
            name = "Claude Code",
            overridePolicies = mapOf(
                ItemType.SKILL to OverridePolicy(OverrideRule.GLOBAL_WINS),
                ItemType.AGENT to nearestWins(ParentReach.REPOSITORY),
                ItemType.COMMAND to OverridePolicy(OverrideRule.GLOBAL_WINS),
                ItemType.HOOK to allApply,
            ),
        ),
        projectFolder = AgentFolder(".claude", shared + hookFile("settings.local.json")),
        globalFolder = AgentFolder(
            path = ".claude",
            locations = shared + ItemLocation(
                ItemType.PLUGIN,
                "plugins/installed_plugins.json",
                ItemFormat.PLUGIN_REGISTRY,
            ),
            variable = "CLAUDE_CONFIG_DIR",
        ),
    )
}

private fun openCode(): CatalogueEntry {
    val locations = listOf(
        skills(Nesting.UNNAMED),
        markdownAgents(Nesting.SLASH),
        markdownCommands(Nesting.SLASH),
        ItemLocation(ItemType.PLUGIN, "plugins", ItemFormat.PLUGIN_SCRIPTS),
    )
    return CatalogueEntry(
        agent = Agent(
            id = AgentId("opencode"),
            name = "OpenCode",
            overridePolicies = mapOf(
                ItemType.SKILL to nearestWins(ParentReach.FILESYSTEM),
                ItemType.AGENT to nearestWins(ParentReach.FILESYSTEM),
                ItemType.COMMAND to nearestWins(ParentReach.FILESYSTEM),
            ),
        ),
        projectFolder = AgentFolder(".opencode", locations),
        globalFolder = AgentFolder(".config/opencode", locations),
    )
}

private fun codex(): CatalogueEntry {
    val shared = listOf(
        ItemLocation(ItemType.AGENT, "agents", ItemFormat.TOML_FILES),
        hookFile("hooks.json"),
        ItemLocation(ItemType.HOOK, "config.toml", ItemFormat.TOML_HOOK_FILE),
    )
    return CatalogueEntry(
        agent = Agent(
            id = AgentId("codex"),
            name = "Codex",
            overridePolicies = mapOf(ItemType.HOOK to allApply),
        ),
        projectFolder = AgentFolder(".codex", shared),
        globalFolder = AgentFolder(
            path = ".codex",
            locations = shared + ItemLocation(
                ItemType.COMMAND,
                "prompts",
                ItemFormat.MARKDOWN_FILES,
                usesFileName = true,
            ),
            variable = "CODEX_HOME",
        ),
    )
}

private fun gemini(): CatalogueEntry {
    val shared = listOf(
        skills(),
        markdownAgents(),
        ItemLocation(ItemType.COMMAND, "commands", ItemFormat.TOML_FILES, Nesting.COLON, usesFileName = true),
        hookFile("settings.json"),
    )
    return CatalogueEntry(
        agent = Agent(
            id = AgentId("gemini"),
            name = "Gemini CLI",
            overridePolicies = mapOf(
                ItemType.SKILL to nearestWins(ParentReach.NONE),
                ItemType.COMMAND to nearestWins(ParentReach.NONE),
                ItemType.HOOK to allApply,
            ),
        ),
        projectFolder = AgentFolder(".gemini", shared),
        globalFolder = AgentFolder(".gemini", shared + pluginFolders("extensions")),
    )
}

private fun copilot(): CatalogueEntry {
    val shared = listOf(skills(), markdownAgents().copy(usesFileName = true), hookFolder())
    return CatalogueEntry(
        agent = Agent(
            id = AgentId("copilot"),
            name = "GitHub Copilot",
            overridePolicies = mapOf(
                ItemType.SKILL to nearestWins(ParentReach.REPOSITORY),
                ItemType.AGENT to OverridePolicy(OverrideRule.GLOBAL_THEN_NEAREST),
                ItemType.HOOK to allApply,
            ),
        ),
        projectFolder = AgentFolder(".github", shared),
        globalFolder = AgentFolder(
            path = ".copilot",
            locations = shared + hookFile("settings.json") + pluginFolders("installed-plugins"),
            variable = "COPILOT_HOME",
        ),
    )
}

private fun cursor(): CatalogueEntry {
    val shared = listOf(skills(), markdownAgents(), hookFile("hooks.json"))
    return CatalogueEntry(
        agent = Agent(
            id = AgentId("cursor"),
            name = "Cursor",
            overridePolicies = mapOf(
                ItemType.AGENT to nearestWins(ParentReach.NONE),
                ItemType.HOOK to allApply,
            ),
        ),
        projectFolder = AgentFolder(".cursor", shared),
        globalFolder = AgentFolder(".cursor", shared + pluginFolders("plugins/local")),
    )
}

private fun grok(): CatalogueEntry {
    val locations = listOf(
        skills(),
        markdownAgents(),
        markdownCommands(Nesting.NONE),
        pluginFolders("plugins"),
        hookFolder(),
    )
    return CatalogueEntry(
        agent = Agent(
            id = AgentId("grok"),
            name = "Grok",
            overridePolicies = mapOf(
                ItemType.SKILL to nearestWins(ParentReach.REPOSITORY),
                ItemType.COMMAND to nearestWins(ParentReach.REPOSITORY),
                ItemType.HOOK to allApply,
            ),
        ),
        projectFolder = AgentFolder(".grok", locations),
        globalFolder = AgentFolder(".grok", locations, variable = "GROK_HOME"),
    )
}

private fun qwen(): CatalogueEntry {
    val shared = listOf(
        skills(),
        markdownAgents(),
        markdownCommands(Nesting.COLON),
        hookFile("settings.json"),
    )
    return CatalogueEntry(
        agent = Agent(
            id = AgentId("qwen"),
            name = "Qwen Code",
            overridePolicies = mapOf(
                ItemType.AGENT to nearestWins(ParentReach.NONE),
                ItemType.COMMAND to nearestWins(ParentReach.NONE),
                ItemType.HOOK to allApply,
            ),
        ),
        projectFolder = AgentFolder(".qwen", shared),
        globalFolder = AgentFolder(".qwen", shared + pluginFolders("extensions")),
    )
}

private fun sharedAgents(): CatalogueEntry {
    val folder = AgentFolder(".agents", listOf(skills()))
    return CatalogueEntry(
        agent = Agent(id = AgentId("agents"), name = "Shared (.agents)"),
        projectFolder = folder,
        globalFolder = folder,
    )
}
