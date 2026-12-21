package com.thekalpeshpawar.myaiskills.feature.sources

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Provides the Sources screen. */
val sourcesModule: Module = module {
    viewModelOf(::SourcesViewModel)
}
