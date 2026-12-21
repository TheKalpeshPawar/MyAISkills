package com.thekalpeshpawar.myaiskills.core.sync

import com.thekalpeshpawar.myaiskills.core.catalogue.AgentCatalogue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

/** Provides the scan of all sources and the library that it fills. */
val syncModule: Module = module {
    single { SyncEngine(detector = get(), reader = get(), sources = get(), items = get()) }
    single { SyncRunner(engine = get(), scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)) }
    single { LibraryObserver(sources = get(), items = get(), agents = AgentCatalogue.entries.map { it.agent }) }
}
