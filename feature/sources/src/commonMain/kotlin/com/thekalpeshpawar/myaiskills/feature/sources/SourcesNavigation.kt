package com.thekalpeshpawar.myaiskills.feature.sources

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import kotlinx.serialization.Serializable

@Serializable
data object SourcesRoute

fun NavGraphBuilder.sourcesGraph() {
    composable<SourcesRoute> {
        SourcesRoot()
    }
}
