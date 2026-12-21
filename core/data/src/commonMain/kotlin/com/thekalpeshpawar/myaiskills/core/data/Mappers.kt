package com.thekalpeshpawar.myaiskills.core.data

import com.thekalpeshpawar.myaiskills.core.database.ItemEntity
import com.thekalpeshpawar.myaiskills.core.database.ItemFileEntity
import com.thekalpeshpawar.myaiskills.core.database.ItemWithFiles
import com.thekalpeshpawar.myaiskills.core.database.SummaryEntity
import com.thekalpeshpawar.myaiskills.core.model.AgentId
import com.thekalpeshpawar.myaiskills.core.model.ContentFingerprint
import com.thekalpeshpawar.myaiskills.core.model.ContentHash
import com.thekalpeshpawar.myaiskills.core.model.DirectoryPath
import com.thekalpeshpawar.myaiskills.core.model.Item
import com.thekalpeshpawar.myaiskills.core.model.ItemDetails
import com.thekalpeshpawar.myaiskills.core.model.ItemId
import com.thekalpeshpawar.myaiskills.core.model.ItemType
import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.model.Summary
import kotlin.time.Instant
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val GLOBAL_ID = "global"

internal fun SourceId.toKey(): String = when (this) {
    SourceId.Global -> GLOBAL_ID
    is SourceId.Directory -> path.value
}

internal fun String.toSourceId(style: PathStyle): SourceId? =
    if (this == GLOBAL_ID) SourceId.Global else DirectoryPath.parse(this, style)?.let(SourceId::Directory)

internal fun Item.toItemWithFiles(): ItemWithFiles {
    val hook = details as? ItemDetails.Hook
    return ItemWithFiles(
        item = ItemEntity(
            id = id.value,
            agent = agent.value,
            sourceId = source.toKey(),
            type = type.name,
            name = name,
            description = description,
            path = path,
            originalPath = originalPath,
            pluginId = plugin?.value,
            mainFile = fingerprint.mainFile,
            pluginVersion = (details as? ItemDetails.Plugin)?.version,
            hookEvent = hook?.event,
            hookMatcher = hook?.matcher,
            hookCommand = hook?.command,
            hookScriptPath = hook?.scriptPath,
        ),
        files = fingerprint.files.map { (path, hash) -> ItemFileEntity(id.value, path, hash.value) },
    )
}

internal fun ItemWithFiles.toItem(style: PathStyle): Item? {
    val source = item.sourceId.toSourceId(style) ?: return null
    return Item(
        id = ItemId(item.id),
        agent = AgentId(item.agent),
        source = source,
        name = item.name,
        description = item.description,
        path = item.path,
        originalPath = item.originalPath,
        plugin = item.pluginId?.let(::ItemId),
        details = item.toDetails(),
        fingerprint = ContentFingerprint(item.mainFile, files.associate { it.path to ContentHash(it.hash) }),
    )
}

private fun ItemEntity.toDetails(): ItemDetails = when (ItemType.valueOf(type)) {
    ItemType.SKILL -> ItemDetails.Skill
    ItemType.AGENT -> ItemDetails.Agent
    ItemType.COMMAND -> ItemDetails.Command
    ItemType.PLUGIN -> ItemDetails.Plugin(pluginVersion)
    ItemType.HOOK -> ItemDetails.Hook(
        event = hookEvent.orEmpty(),
        matcher = hookMatcher,
        command = hookCommand.orEmpty(),
        scriptPath = hookScriptPath,
    )
}

/** The stored form of a fingerprint. Files are sorted, so equal content gives equal text. */
@Serializable
private data class StoredFingerprint(val mainFile: String, val files: List<StoredFile>)

@Serializable
private data class StoredFile(val path: String, val hash: String)

internal fun ContentFingerprint.toKey(): String = Json.encodeToString(
    StoredFingerprint(
        mainFile = mainFile,
        files = files.map { (path, hash) -> StoredFile(path, hash.value) }.sortedBy { it.path },
    ),
)

private fun String.toFingerprint(): ContentFingerprint {
    val stored = Json.decodeFromString<StoredFingerprint>(this)
    return ContentFingerprint(stored.mainFile, stored.files.associate { it.path to ContentHash(it.hash) })
}

internal fun Summary.toEntity(): SummaryEntity = SummaryEntity(
    fingerprint = fingerprint.toKey(),
    text = text,
    writer = writer,
    model = model,
    createdAt = createdAt.toEpochMilliseconds(),
)

internal fun SummaryEntity.toSummary(): Summary = Summary(
    fingerprint = fingerprint.toFingerprint(),
    text = text,
    writer = writer,
    model = model,
    createdAt = Instant.fromEpochMilliseconds(createdAt),
)
