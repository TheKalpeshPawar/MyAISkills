package com.thekalpeshpawar.myaiskills

import com.thekalpeshpawar.myaiskills.core.model.PathStyle
import com.thekalpeshpawar.myaiskills.core.ui.DesktopSystemActions
import com.thekalpeshpawar.myaiskills.core.ui.DisplayPaths
import com.thekalpeshpawar.myaiskills.core.ui.SystemActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.dsl.module

/** Values that depend on the computer the app runs on. */
val platformModule = module {
    single { pathStyleOf(System.getProperty("os.name")) }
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

/** Returns the path style for a Java `os.name` value, for example `Windows 11`. */
internal fun pathStyleOf(osName: String): PathStyle = when {
    osName.startsWith("Windows", ignoreCase = true) -> PathStyle.WINDOWS
    osName.startsWith("Mac", ignoreCase = true) -> PathStyle.MACOS
    else -> PathStyle.LINUX
}
