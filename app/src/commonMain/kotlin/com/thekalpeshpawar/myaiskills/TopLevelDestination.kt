package com.thekalpeshpawar.myaiskills

import com.thekalpeshpawar.myaiskills.feature.library.LibraryRoute
import com.thekalpeshpawar.myaiskills.feature.sources.SourcesRoute
import com.thekalpeshpawar.myaiskills.resources.Res
import com.thekalpeshpawar.myaiskills.resources.nav_library
import com.thekalpeshpawar.myaiskills.resources.nav_sources
import org.jetbrains.compose.resources.StringResource

/** A screen that the user can open from the top bar. */
internal enum class TopLevelDestination(val route: Any, val label: StringResource) {
    LIBRARY(LibraryRoute, Res.string.nav_library),
    SOURCES(SourcesRoute, Res.string.nav_sources),
}
