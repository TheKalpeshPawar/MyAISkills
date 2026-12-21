package com.thekalpeshpawar.myaiskills.feature.itemdetail

import org.koin.core.module.Module
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

/** Provides the detail pane of an item. */
val itemDetailModule: Module = module {
    viewModelOf(::ItemDetailViewModel)
}
