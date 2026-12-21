package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.foundation.ScrollbarStyle
import androidx.compose.foundation.VerticalScrollbar
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.rememberScrollbarAdapter
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
actual fun AppScrollbar(state: LazyListState, modifier: Modifier) {
    VerticalScrollbar(
        adapter = rememberScrollbarAdapter(state),
        modifier = modifier,
        style = ScrollbarStyle(
            minimalHeight = 32.dp,
            thickness = 10.dp,
            shape = RoundedCornerShape(0.dp),
            hoverDurationMillis = 150,
            unhoverColor = MaterialTheme.colorScheme.outlineVariant,
            hoverColor = MaterialTheme.colorScheme.outline,
        ),
    )
}
