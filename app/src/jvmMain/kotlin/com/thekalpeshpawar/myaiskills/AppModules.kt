package com.thekalpeshpawar.myaiskills

import com.thekalpeshpawar.myaiskills.core.data.dataModule
import com.thekalpeshpawar.myaiskills.core.database.databaseModule
import com.thekalpeshpawar.myaiskills.core.handover.handoverModule
import com.thekalpeshpawar.myaiskills.core.scan.scanModule
import com.thekalpeshpawar.myaiskills.core.sync.syncModule
import com.thekalpeshpawar.myaiskills.feature.itemdetail.itemDetailModule
import com.thekalpeshpawar.myaiskills.feature.library.libraryModule
import com.thekalpeshpawar.myaiskills.feature.sources.sourcesModule
import org.koin.core.module.Module

/** All Koin modules of the app. */
val appModules: List<Module> = listOf(
    platformModule,
    databaseModule,
    dataModule,
    scanModule,
    syncModule,
    handoverModule,
    libraryModule,
    itemDetailModule,
    sourcesModule,
)
