package com.thekalpeshpawar.myaiskills.core.sync

import com.thekalpeshpawar.myaiskills.core.model.SourceId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The syncs since the app was started.
 *
 * @property latest The reports of the latest finished sync.
 * @property reports The latest report of each source.
 */
data class SyncState(
    val isRunning: Boolean = false,
    val latest: List<SourceReport> = emptyList(),
    val reports: Map<SourceId, SourceReport> = emptyMap(),
)

/** Runs syncs in the background, so they go on while the user opens another screen. */
class SyncRunner internal constructor(
    private val engine: SyncEngine,
    private val scope: CoroutineScope,
) {
    private val running = MutableStateFlow(false)
    private val waiting = MutableStateFlow(emptySet<SourceId>())
    private val mutableState = MutableStateFlow(SyncState())

    val state: StateFlow<SyncState> = mutableState.asStateFlow()

    /** The running scan, or null when there is none. */
    val progress: StateFlow<ScanProgress?> = engine.progress

    /** Starts a sync of one source, or of all when [only] is null. It is ignored while another one runs. */
    fun sync(only: SourceId? = null) {
        if (!running.compareAndSet(expect = false, update = true)) return
        mutableState.update { it.copy(isRunning = true) }
        scope.launch { complete { engine.scan(only) } }
    }

    /** Syncs sources as soon as no other sync runs. Sources that wait at the same time are synced together. */
    fun syncWhenFree(sources: Set<SourceId>) {
        waiting.update { it + sources }
        scope.launch {
            while (waiting.value.isNotEmpty()) {
                if (running.compareAndSet(expect = false, update = true)) {
                    mutableState.update { it.copy(isRunning = true) }
                    complete { engine.scan(waiting.getAndUpdate { emptySet() }) }
                } else {
                    running.first { isBusy -> !isBusy }
                }
            }
        }
    }

    private suspend fun complete(scan: suspend () -> List<SourceReport>) {
        try {
            val latest = scan()
            mutableState.update { it.copy(latest = latest, reports = it.reports + latest.associateBy { report -> report.source }) }
        } finally {
            mutableState.update { it.copy(isRunning = false) }
            running.value = false
        }
    }
}
