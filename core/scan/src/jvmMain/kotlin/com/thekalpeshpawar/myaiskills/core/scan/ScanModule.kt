package com.thekalpeshpawar.myaiskills.core.scan

import com.thekalpeshpawar.myaiskills.core.catalogue.AgentCatalogue
import kotlinx.coroutines.Dispatchers
import org.koin.core.module.Module
import org.koin.dsl.module

/** Returns a reader for every format of the catalogue. */
internal fun locationReaders(home: String): List<LocationReader> {
    val itemReaders = listOf(SkillFolderReader(), SingleFileReader(), HookReader(home))
    return itemReaders + PluginReader(itemReaders)
}

/** Provides the search for agent folders and the readers of their items. */
val scanModule: Module = module {
    single<AgentDetector> {
        FileSystemAgentDetector(
            catalogue = AgentCatalogue.entries,
            style = get(),
            home = System.getProperty("user.home"),
            environment = System::getenv,
            ioDispatcher = Dispatchers.IO,
        )
    }
    single<ItemContentReader> { FileContentReader(ioDispatcher = Dispatchers.IO) }
    single<ItemReader> {
        CatalogueItemReader(
            catalogue = AgentCatalogue.entries,
            readers = locationReaders(home = System.getProperty("user.home")),
            ioDispatcher = Dispatchers.IO,
        )
    }
}
