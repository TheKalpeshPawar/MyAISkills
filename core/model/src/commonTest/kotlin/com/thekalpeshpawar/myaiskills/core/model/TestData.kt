package com.thekalpeshpawar.myaiskills.core.model

internal val claude = AgentId("claude")
internal val openCode = AgentId("opencode")

internal fun linuxPath(raw: String): DirectoryPath = checkNotNull(DirectoryPath.parse(raw, PathStyle.LINUX))

internal fun directory(raw: String, repositoryRoot: String? = null): Source =
    Source(SourceId.Directory(linuxPath(raw)), repositoryRoot?.let(::linuxPath))

internal val globalSource = Source(SourceId.Global)

internal fun fingerprint(vararg files: Pair<String, String>): ContentFingerprint =
    ContentFingerprint("SKILL.md", files.associate { (path, hash) -> path to ContentHash(hash) })

internal fun item(
    id: String,
    source: Source,
    name: String = "review",
    agent: AgentId = claude,
    details: ItemDetails = ItemDetails.Skill,
    plugin: String? = null,
): Item = Item(
    id = ItemId(id),
    agent = agent,
    source = source.id,
    name = name,
    description = null,
    path = "/$id",
    plugin = plugin?.let(::ItemId),
    details = details,
    fingerprint = fingerprint("SKILL.md" to id),
)
