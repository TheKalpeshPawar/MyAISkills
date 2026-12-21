package com.thekalpeshpawar.myaiskills

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.thekalpeshpawar.myaiskills.core.designsystem.AppTab
import com.thekalpeshpawar.myaiskills.core.designsystem.AppTheme
import com.thekalpeshpawar.myaiskills.core.designsystem.AppTopBar
import com.thekalpeshpawar.myaiskills.core.model.AppScale
import com.thekalpeshpawar.myaiskills.feature.itemdetail.ItemDetailPane
import com.thekalpeshpawar.myaiskills.feature.library.LibraryRoute
import com.thekalpeshpawar.myaiskills.feature.library.SyncAllButton
import com.thekalpeshpawar.myaiskills.feature.library.libraryGraph
import com.thekalpeshpawar.myaiskills.feature.sources.sourcesGraph
import com.thekalpeshpawar.myaiskills.resources.Res
import com.thekalpeshpawar.myaiskills.resources.app_name
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** The whole app in the size that the user chose: the top bar and the current screen. */
@Composable
fun App(darkTheme: Boolean = isSystemInDarkTheme()) {
    val scaler: AppScaler = koinInject()
    val scale by scaler.scale.collectAsStateWithLifecycle()
    AppTheme(darkTheme) {
        Surface(Modifier.fillMaxSize()) {
            val shown = scale ?: return@Surface
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density * shown.factor, density.fontScale)) {
                Content(scaler, shown)
            }
        }
    }
}

@Composable
private fun Content(scaler: AppScaler, scale: AppScale) {
    val navController = rememberNavController()
    Column {
        AppTopBar(
            appName = stringResource(Res.string.app_name),
            tabs = { NavigationTabs(navController) },
            actions = {
                ScaleControl(scale, scaler::makeSmaller, scaler::makeBigger, scaler::reset)
                SyncAllButton()
            },
        )
        NavHost(navController, startDestination = LibraryRoute) {
            libraryGraph(
                itemPane = { id, onClose, onOpenItem, modifier ->
                    ItemDetailPane(id, onClose, onOpenItem, modifier)
                },
                onOpenSources = { navController.open(TopLevelDestination.SOURCES) },
            )
            sourcesGraph()
        }
    }
}

@Composable
private fun NavigationTabs(navController: NavHostController) {
    val currentEntry by navController.currentBackStackEntryAsState()
    TopLevelDestination.entries.forEach { destination ->
        AppTab(
            text = stringResource(destination.label),
            isSelected = currentEntry?.destination?.hasRoute(destination.route::class) == true,
            onClick = { navController.open(destination) },
        )
    }
}

private fun NavHostController.open(destination: TopLevelDestination) {
    navigate(destination.route) {
        popUpTo<LibraryRoute>()
        launchSingleTop = true
    }
}
