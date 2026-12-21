package com.thekalpeshpawar.myaiskills.core.handover

import com.thekalpeshpawar.myaiskills.core.model.dataFolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.core.module.Module
import org.koin.dsl.module

/** Provides the exchange of files with the user's AI agent. */
val handoverModule: Module = module {
    single {
        HandoverFiles(dataFolder(style = get(), home = System.getProperty("user.home"), environment = System::getenv))
    }
    single {
        LibraryExporter(
            library = get(),
            summaries = get(),
            runner = get(),
            files = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )
    }
    single {
        SummaryImporter(
            items = get(),
            summaries = get(),
            runner = get(),
            files = get(),
            scope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
        )
    }
    single { HandoverStatus(get<LibraryExporter>().problem, get<SummaryImporter>().report) }
}
