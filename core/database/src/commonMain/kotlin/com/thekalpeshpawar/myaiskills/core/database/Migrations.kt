package com.thekalpeshpawar.myaiskills.core.database

import androidx.room.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** Replaces the agent that writes summaries with a writer. The batch size is kept, and nobody writes summaries. */
internal object SummaryWriterMigration : Migration(1, 2) {
    override fun migrate(connection: SQLiteConnection) {
        listOf(
            "ALTER TABLE summary_settings RENAME TO old_summary_settings",
            "CREATE TABLE summary_settings (writer TEXT, localModel TEXT, batchSize INTEGER NOT NULL, " +
                "id INTEGER NOT NULL, PRIMARY KEY(id))",
            "INSERT INTO summary_settings (batchSize, id) SELECT batchSize, id FROM old_summary_settings",
            "DROP TABLE old_summary_settings",
            "CREATE TABLE provider_settings (provider TEXT NOT NULL, connection TEXT, model TEXT, address TEXT, " +
                "settingsId INTEGER NOT NULL, PRIMARY KEY(provider))",
            "DROP TABLE summary",
            "CREATE TABLE summary (fingerprint TEXT NOT NULL, text TEXT NOT NULL, writer TEXT NOT NULL, " +
                "model TEXT NOT NULL, createdAt INTEGER NOT NULL, PRIMARY KEY(fingerprint))",
            "DELETE FROM summarized_item",
        ).forEach(connection::execSQL)
    }
}

/** Removes the settings for AI services, and lets a summary name an agent without its model. */
internal object AgentSummaryMigration : Migration(2, 3) {
    override fun migrate(connection: SQLiteConnection) {
        listOf(
            "DROP TABLE summary_settings",
            "DROP TABLE provider_settings",
            "DROP TABLE summary",
            "CREATE TABLE summary (fingerprint TEXT NOT NULL, text TEXT NOT NULL, writer TEXT NOT NULL, " +
                "model TEXT, createdAt INTEGER NOT NULL, PRIMARY KEY(fingerprint))",
            "DELETE FROM summarized_item",
        ).forEach(connection::execSQL)
    }
}

/** Adds the table for settings. */
internal object SettingMigration : Migration(3, 4) {
    override fun migrate(connection: SQLiteConnection) =
        connection.execSQL("CREATE TABLE setting (name TEXT NOT NULL, value TEXT NOT NULL, PRIMARY KEY(name))")
}
