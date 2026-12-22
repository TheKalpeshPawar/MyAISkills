package com.thekalpeshpawar.myaiskills

import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.model.pathStyleOf
import com.thekalpeshpawar.myaiskills.core.ui.DesktopSystemActions
import com.thekalpeshpawar.myaiskills.core.ui.DisplayPaths
import com.thekalpeshpawar.myaiskills.core.ui.SystemActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module

/** Values that depend on the computer the app runs on. */
val platformModule = module {
    single { pathStyleOf() }
    single { DisplayPaths(home = System.getProperty("user.home")) }
    single {
        AppScaler(
            settings = get(),
            usesCommandKey = get<PathStyle>() == PathStyle.MACOS,
            scope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
        )
    }
    single<SystemActions> { DesktopSystemActions(ioDispatcher = Dispatchers.IO) }
}
