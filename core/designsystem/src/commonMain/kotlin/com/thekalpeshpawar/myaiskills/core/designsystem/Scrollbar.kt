package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** The scrollbar of a list. It is hidden when everything fits. */
@Composable
expect fun AppScrollbar(state: LazyListState, modifier: Modifier = Modifier)
