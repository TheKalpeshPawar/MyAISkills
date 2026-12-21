package com.thekalpeshpawar.myaiskills.core.database

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlin.coroutines.CoroutineContext

/** The app's local database. */
@Database(
    entities = [
        SourceEntity::class,
        SelectedAgentEntity::class,
        ItemEntity::class,
        ItemFileEntity::class,
        SummaryEntity::class,
        SummarizedItemEntity::class,
        SettingEntity::class,
    ],
    version = 4,
)
@ConstructedBy(AppDatabaseConstructor::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sourceDao(): SourceDao
    abstract fun itemDao(): ItemDao
    abstract fun summaryDao(): SummaryDao
    abstract fun settingDao(): SettingDao
}

/** Creates the generated database class. */
@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AppDatabaseConstructor : RoomDatabaseConstructor<AppDatabase> {
    override fun initialize(): AppDatabase
}

/** Opens the database with the bundled SQLite driver. */
fun RoomDatabase.Builder<AppDatabase>.open(queryContext: CoroutineContext): AppDatabase =
    setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(queryContext)
        .addMigrations(SummaryWriterMigration, AgentSummaryMigration, SettingMigration)
        .build()
