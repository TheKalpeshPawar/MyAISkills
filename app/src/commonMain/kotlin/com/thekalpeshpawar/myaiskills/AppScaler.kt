package com.thekalpeshpawar.myaiskills

import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isAltPressed
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.type
import com.thekalpeshpawar.myaiskills.core.data.SettingsLocalDataSource
import com.thekalpeshpawar.myaiskills.core.model.AppScale
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Changes and saves the size of the app.
 *
 * @param usesCommandKey Whether the keys need Cmd, as on macOS, and not Ctrl.
 */
class AppScaler(
    private val settings: SettingsLocalDataSource,
    private val usesCommandKey: Boolean,
    private val scope: CoroutineScope,
) {
    private val mutableScale = MutableStateFlow<AppScale?>(null)
    private val saving = Mutex()

    /** The current size, or null until the saved one is loaded. */
    val scale: StateFlow<AppScale?> = mutableScale.asStateFlow()

    init {
        scope.launch {
            val saved = settings.scale.first()
            mutableScale.compareAndSet(expect = null, update = saved)
        }
    }

    fun makeBigger() = change(AppScale::bigger)

    fun makeSmaller() = change(AppScale::smaller)

    fun reset() = change { AppScale.Normal }

    /** Handles the keys for bigger, smaller and normal. Returns false for all other keys. */
    fun onKeyEvent(event: KeyEvent): Boolean {
        val isShortcut = if (usesCommandKey) event.isMetaPressed else event.isCtrlPressed
        if (!isShortcut || event.isAltPressed) return false
        val action = when (event.key) {
            Key.Plus, Key.Equals, Key.NumPadAdd -> ::makeBigger
            Key.Minus, Key.NumPadSubtract -> ::makeSmaller
            Key.Zero, Key.NumPad0 -> ::reset
            else -> return false
        }
        if (event.type == KeyEventType.KeyDown) action()
        return true
    }

    private fun change(change: (AppScale) -> AppScale) {
        val before = mutableScale.getAndUpdate { it?.let(change) }
        if (before == null || before == mutableScale.value) return
        scope.launch {
            saving.withLock { mutableScale.value?.let { settings.saveScale(it) } }
        }
    }
}
