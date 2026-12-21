package com.thekalpeshpawar.myaiskills.feature.library

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Provides the Library screen. */
val libraryModule: Module = module {
    viewModelOf(::LibraryViewModel)
}
