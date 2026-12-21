package com.thekalpeshpawar.myaiskills.core.data

import com.thekalpeshpawar.myaiskills.core.catalogue.AgentCatalogue
import org.koin.core.module.Module
import org.koin.core.module.dsl.bind
import org.koin.core.module.dsl.singleOf
import org.koin.dsl.module

/** Provides the local data sources. */
val dataModule: Module = module {
    single<SourceLocalDataSource> {
        RoomSourceDataSource(
            dao = get(),
            pathStyle = get(),
            initialAgents = AgentCatalogue.entries.map { it.agent.id }.toSet(),
        )
    }
    singleOf(::RoomItemDataSource) { bind<ItemLocalDataSource>() }
    singleOf(::RoomSummaryDataSource) { bind<SummaryLocalDataSource>() }
    singleOf(::RoomSettingsDataSource) { bind<SettingsLocalDataSource>() }
}
