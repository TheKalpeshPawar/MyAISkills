package com.thekalpeshpawar.myaiskills.core.database

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

/**
 * A place that is scanned.
 *
 * @property id `global`, the directory's path, or `default` for the choice that applies to all sources.
 * @property hasOwnSelection Whether the source has its own choice of agents.
 */
@Entity(tableName = "source")
data class SourceEntity(
    @PrimaryKey val id: String,
    val repositoryRoot: String?,
    val hasOwnSelection: Boolean = false,
)

/**
 * An agent that the user chose to sync.
 *
 * @property owner A source id, or `default` for the choice that applies to all sources.
 */
@Entity(tableName = "selected_agent", primaryKeys = ["owner", "agent"])
data class SelectedAgentEntity(
    val owner: String,
    val agent: String,
)

/** A scanned item. The hook and plugin columns are null for other types. */
@Entity(tableName = "item", indices = [Index("sourceId")])
data class ItemEntity(
    @PrimaryKey val id: String,
    val agent: String,
    val sourceId: String,
    val type: String,
    val name: String,
    val description: String?,
    val path: String,
    val originalPath: String?,
    val pluginId: String?,
    val mainFile: String,
    val pluginVersion: String?,
    val hookEvent: String?,
    val hookMatcher: String?,
    val hookCommand: String?,
    val hookScriptPath: String?,
)

/** The hash of one file of an item. */
@Entity(
    tableName = "item_file",
    primaryKeys = ["itemId", "path"],
    foreignKeys = [
        ForeignKey(
            entity = ItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["itemId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ItemFileEntity(
    val itemId: String,
    val path: String,
    val hash: String,
)

/** An item together with its files. */
data class ItemWithFiles(
    @Embedded val item: ItemEntity,
    @Relation(parentColumn = "id", entityColumn = "itemId") val files: List<ItemFileEntity>,
)

/**
 * A summary of some content.
 *
 * @property fingerprint The summarized content as canonical JSON.
 * @property writer The agent that wrote it, for example `Claude Code`.
 * @property createdAt Milliseconds since 1970.
 */
@Entity(tableName = "summary")
data class SummaryEntity(
    @PrimaryKey val fingerprint: String,
    val text: String,
    val writer: String,
    val model: String?,
    val createdAt: Long,
)

/** The content of an item that was last summarized. */
@Entity(tableName = "summarized_item")
data class SummarizedItemEntity(
    @PrimaryKey val itemId: String,
    val fingerprint: String,
)

/**
 * A setting of the app.
 *
 * @property name What is set, for example `scale`.
 */
@Entity(tableName = "setting")
data class SettingEntity(
    @PrimaryKey val name: String,
    val value: String,
)
