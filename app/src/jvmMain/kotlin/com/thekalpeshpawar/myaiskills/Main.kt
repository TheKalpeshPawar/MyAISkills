package com.thekalpeshpawar.myaiskills

import androidx.compose.ui.ComposeUiFlags
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.pollSystemTheme
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import co.touchlab.kermit.Logger
import com.thekalpeshpawar.myaiskills.core.handover.LibraryExporter
import com.thekalpeshpawar.myaiskills.core.handover.SummaryImporter
import com.thekalpeshpawar.myaiskills.core.sync.SyncRunner
import com.thekalpeshpawar.myaiskills.resources.Res
import com.thekalpeshpawar.myaiskills.resources.app_icon
import com.thekalpeshpawar.myaiskills.resources.app_name
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.core.Koin
import org.koin.core.context.startKoin

/** Starts the exchange with AI agents and reads all sources, so that the list is current without a click. */
internal fun Koin.startServices() {
    get<LibraryExporter>().start()
    get<SummaryImporter>().start()
    get<SyncRunner>().sync()
}

/** Starts the app. The theme follows changes of the system on Linux too, where Compose does not look for them by default. */
@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    ComposeUiFlags.pollSystemTheme = true
    Logger.setTag("MyAISkills")
    val koin = startKoin { modules(appModules) }.koin
    koin.startServices()
    val scaler = koin.get<AppScaler>()
    Logger.i { "Started on ${System.getProperty("os.name")} with Java ${System.getProperty("java.version")}" }

    application {
        Window(
            onCloseRequest = ::exitApplication,
            state = rememberWindowState(size = DpSize(1280.dp, 860.dp)),
            title = stringResource(Res.string.app_name),
            icon = painterResource(Res.drawable.app_icon),
            onPreviewKeyEvent = scaler::onKeyEvent,
        ) {
            App()
        }
    }
}
