package com.thekalpeshpawar.myaiskills

import androidx.room.Room
import com.thekalpeshpawar.myaiskills.core.data.ItemLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.data.SummaryLocalDataSource
import com.thekalpeshpawar.myaiskills.core.database.AppDatabase
import com.thekalpeshpawar.myaiskills.core.database.open
import com.thekalpeshpawar.myaiskills.core.handover.LibraryExporter
import com.thekalpeshpawar.myaiskills.core.handover.SummaryImporter
import com.thekalpeshpawar.myaiskills.core.scan.AgentDetector
import com.thekalpeshpawar.myaiskills.core.scan.ItemReader
import com.thekalpeshpawar.myaiskills.core.sync.LibraryObserver
import com.thekalpeshpawar.myaiskills.core.sync.SyncEngine
import com.thekalpeshpawar.myaiskills.core.sync.SyncRunner
import com.thekalpeshpawar.myaiskills.feature.itemdetail.ItemDetailViewModel
import com.thekalpeshpawar.myaiskills.feature.library.LibraryViewModel
import com.thekalpeshpawar.myaiskills.feature.sources.SourcesViewModel
import kotlin.test.Test
import kotlinx.coroutines.Dispatchers
import org.koin.dsl.koinApplication
import org.koin.dsl.module

class KoinModulesTest {
    @Test
    fun `every shared class can be created`() {
        val testDatabase = module {
            single { Room.inMemoryDatabaseBuilder<AppDatabase>().open(Dispatchers.IO) }
        }
        val koin = koinApplication {
            modules(appModules + testDatabase)
        }.koin

        koin.get<SourceLocalDataSource>()
        koin.get<ItemLocalDataSource>()
        koin.get<SummaryLocalDataSource>()
        koin.get<AgentDetector>()
        koin.get<ItemReader>()
        koin.get<SyncEngine>()
        koin.get<SyncRunner>()
        koin.get<LibraryObserver>()
        koin.get<LibraryExporter>()
        koin.get<SummaryImporter>()
        koin.get<LibraryViewModel>()
        koin.get<SourcesViewModel>()
        koin.get<ItemDetailViewModel>()
        koin.get<AppDatabase>().close()
        koin.close()
    }
}
