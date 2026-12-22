package com.thekalpeshpawar.myaiskills

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.KeyInjectionScope
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.v2.runComposeUiTest
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.unit.dp
import assertk.assertThat
import assertk.assertions.isEqualTo
import assertk.assertions.isNull
import com.thekalpeshpawar.myaiskills.core.common.DataError
import com.thekalpeshpawar.myaiskills.core.common.EmptyResult
import com.thekalpeshpawar.myaiskills.core.common.Result
import com.thekalpeshpawar.myaiskills.core.data.SettingsLocalDataSource
import com.thekalpeshpawar.myaiskills.core.model.AppScale
import com.thekalpeshpawar.myaiskills.core.model.SourceId
import kotlin.test.Test
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

@OptIn(ExperimentalTestApi::class)
class AppScalerTest {
    private class FakeSettings : SettingsLocalDataSource {
        val stored = CompletableDeferred<AppScale>()
        var saved: AppScale? = null
        override val scale: Flow<AppScale> = flow { emit(stored.await()) }
        override val collapsedSources: Flow<Set<SourceId>> = flow { emit(emptySet()) }
        override suspend fun saveCollapsed(source: SourceId, isCollapsed: Boolean) = error("not used")
        override suspend fun saveScale(scale: AppScale): EmptyResult<DataError.Local> {
            saved = scale
            return Result.Success(Unit)
        }
    }

    private val settings = FakeSettings()

    private fun scaler(usesCommandKey: Boolean = false) =
        AppScaler(settings, usesCommandKey, CoroutineScope(Dispatchers.Unconfined))

    @Test
    fun `the saved size is loaded first and changes are saved`() {
        val scaler = scaler()
        scaler.makeBigger()
        assertThat(scaler.scale.value).isNull()

        settings.stored.complete(AppScale.of(190))
        scaler.makeBigger()
        assertThat(settings.saved).isEqualTo(AppScale.Biggest)
        settings.saved = null
        scaler.makeBigger()

        assertThat(scaler.scale.value).isEqualTo(AppScale.Biggest)
        assertThat(settings.saved).isNull()
    }

    private fun percentAfter(scaler: AppScaler, keys: KeyInjectionScope.() -> Unit): Int? {
        runComposeUiTest {
            val focus = FocusRequester()
            setContent { Box(Modifier.size(9.dp).onPreviewKeyEvent(scaler::onKeyEvent).focusRequester(focus).focusable()) }
            runOnIdle { focus.requestFocus() }
            onRoot().performKeyInput(keys)
        }
        return scaler.scale.value?.percent
    }

    @Test
    fun `keys change the size only together with ctrl`() {
        settings.stored.complete(AppScale.Normal)
        val scaler = scaler()

        assertThat(percentAfter(scaler) { pressKey(Key.Plus); pressKey(Key.Zero) }).isEqualTo(100)
        assertThat(percentAfter(scaler) { withKeyDown(Key.CtrlLeft) { pressKey(Key.Equals); pressKey(Key.NumPadAdd) } }).isEqualTo(120)
        assertThat(percentAfter(scaler) { withKeyDown(Key.CtrlLeft) { pressKey(Key.Minus) } }).isEqualTo(110)
        assertThat(percentAfter(scaler) { withKeyDown(Key.CtrlLeft) { pressKey(Key.A) } }).isEqualTo(110)
        assertThat(percentAfter(scaler) { withKeyDown(Key.CtrlLeft) { pressKey(Key.Zero) } }).isEqualTo(100)
    }

    @Test
    fun `on macOS the keys need cmd`() {
        settings.stored.complete(AppScale.Normal)
        val scaler = scaler(usesCommandKey = true)

        assertThat(percentAfter(scaler) { withKeyDown(Key.CtrlLeft) { pressKey(Key.Plus) } }).isEqualTo(100)
        assertThat(percentAfter(scaler) { withKeyDown(Key.MetaLeft) { pressKey(Key.Plus) } }).isEqualTo(110)
    }
}
