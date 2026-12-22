package com.thekalpeshpawar.myaiskills.core.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

/** Sources and the agents chosen for them. */
@Dao
interface SourceDao {
    @Query("DELETE FROM setting WHERE name = :name")
    suspend fun deleteSetting(name: String)

    @Query("SELECT * FROM source ORDER BY id")
    fun observeSources(): Flow<List<SourceEntity>>

    @Query("SELECT * FROM source")
    suspend fun getSources(): List<SourceEntity>

    @Query("SELECT * FROM selected_agent")
    fun observeSelectedAgents(): Flow<List<SelectedAgentEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertSource(source: SourceEntity)

    @Query("UPDATE source SET hasOwnSelection = :hasOwnSelection WHERE id = :id")
    suspend fun updateHasOwnSelection(id: String, hasOwnSelection: Boolean): Int

    @Query("DELETE FROM source WHERE id = :id")
    suspend fun deleteSource(id: String)

    @Query("DELETE FROM item WHERE sourceId = :id")
    suspend fun deleteItems(id: String)

    @Query("DELETE FROM selected_agent WHERE owner = :owner")
    suspend fun deleteSelectedAgents(owner: String)

    @Insert
    suspend fun insertSelectedAgents(agents: List<SelectedAgentEntity>)

    @Transaction
    suspend fun replaceSelectedAgents(owner: String, agents: List<SelectedAgentEntity>) {
        deleteSelectedAgents(owner)
        insertSelectedAgents(agents)
    }

    /** Stores a source's own choice, or removes it when [agents] is null. */
    @Transaction
    suspend fun replaceOwnSelection(id: String, agents: List<SelectedAgentEntity>?) {
        if (updateHasOwnSelection(id, hasOwnSelection = agents != null) == 0) return
        replaceSelectedAgents(id, agents.orEmpty())
    }

    /** Deletes a source, its items, its choice of agents and the setting [settingName]. */
    @Transaction
    suspend fun deleteSourceWithContent(id: String, settingName: String) {
        deleteSetting(settingName)
        deleteItems(id)
        deleteSelectedAgents(id)
        deleteSource(id)
    }
}

/** The scanned items. */
@Dao
interface ItemDao {
    @Transaction
    @Query("SELECT * FROM item")
    fun observeItems(): Flow<List<ItemWithFiles>>

    @Transaction
    @Query("SELECT * FROM item WHERE id = :id")
    suspend fun getItem(id: String): ItemWithFiles?

    @Query("DELETE FROM item WHERE sourceId = :sourceId")
    suspend fun deleteItems(sourceId: String)

    @Insert
    suspend fun insertItems(items: List<ItemEntity>)

    @Insert
    suspend fun insertFiles(files: List<ItemFileEntity>)

    @Transaction
    suspend fun replaceItems(sourceId: String, items: List<ItemWithFiles>) {
        deleteItems(sourceId)
        insertItems(items.map { it.item })
        insertFiles(items.flatMap { it.files })
    }
}

/** Summaries and the content they describe. */
@Dao
interface SummaryDao {
    @Query("SELECT * FROM summary")
    fun observeSummaries(): Flow<List<SummaryEntity>>

    @Query("SELECT * FROM summary WHERE fingerprint = :fingerprint")
    suspend fun getSummary(fingerprint: String): SummaryEntity?

    @Query(
        "SELECT summary.* FROM summary JOIN summarized_item " +
            "ON summary.fingerprint = summarized_item.fingerprint WHERE itemId = :itemId",
    )
    suspend fun getLastSummary(itemId: String): SummaryEntity?

    @Upsert
    suspend fun upsertSummary(summary: SummaryEntity)

    @Upsert
    suspend fun upsertSummarizedItem(item: SummarizedItemEntity)

    @Transaction
    suspend fun saveSummary(summary: SummaryEntity, itemId: String) {
        upsertSummary(summary)
        upsertSummarizedItem(SummarizedItemEntity(itemId, summary.fingerprint))
    }
}

/** The app's settings. */
@Dao
interface SettingDao {
    @Query("SELECT value FROM setting WHERE name = :name")
    fun observeValue(name: String): Flow<String?>

    @Query("SELECT name FROM setting WHERE substr(name, 1, length(:prefix)) = :prefix")
    fun observeNames(prefix: String): Flow<List<String>>

    @Query("DELETE FROM setting WHERE name = :name")
    suspend fun deleteSetting(name: String)

    @Upsert
    suspend fun upsertSetting(setting: SettingEntity)
}
