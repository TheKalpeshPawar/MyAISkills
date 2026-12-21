package com.thekalpeshpawar.myaiskills.feature.library

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.thekalpeshpawar.myaiskills.core.data.SourceLocalDataSource
import com.thekalpeshpawar.myaiskills.core.designsystem.AppButton
import com.thekalpeshpawar.myaiskills.core.designsystem.AppIcons
import com.thekalpeshpawar.myaiskills.core.designsystem.ButtonStyle
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import com.thekalpeshpawar.myaiskills.core.sync.SyncRunner
import com.thekalpeshpawar.myaiskills.feature.library.resources.Res
import com.thekalpeshpawar.myaiskills.feature.library.resources.library_sync_all
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

/** Syncs all sources from any screen, and shows progress while a sync runs. It is hidden until the user adds a folder. */
@Composable
fun SyncAllButton(modifier: Modifier = Modifier) {
    val runner: SyncRunner = koinInject()
    val sources: SourceLocalDataSource = koinInject()
    val state by runner.state.collectAsStateWithLifecycle()
    val hasFolder by remember(sources) { sources.sources.map { all -> all.any { it.id is SourceId.Directory } } }
        .collectAsStateWithLifecycle(initialValue = false)
    if (!hasFolder) return
    AppButton(
        text = stringResource(Res.string.library_sync_all),
        onClick = { runner.sync() },
        modifier = modifier,
        style = ButtonStyle.PRIMARY,
        icon = AppIcons.Sync,
        isLoading = state.isRunning,
    )
}
