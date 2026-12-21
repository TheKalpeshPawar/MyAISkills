package com.thekalpeshpawar.myaiskills

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.thekalpeshpawar.myaiskills.core.designsystem.AppButton
import com.thekalpeshpawar.myaiskills.core.designsystem.AppIconButton
import com.thekalpeshpawar.myaiskills.core.designsystem.AppIcons
import com.thekalpeshpawar.myaiskills.core.model.AppScale
import com.thekalpeshpawar.myaiskills.resources.Res
import com.thekalpeshpawar.myaiskills.resources.scale_bigger
import com.thekalpeshpawar.myaiskills.resources.scale_percent
import com.thekalpeshpawar.myaiskills.resources.scale_reset
import com.thekalpeshpawar.myaiskills.resources.scale_smaller
import org.jetbrains.compose.resources.stringResource

/** Shows the size of the app, with buttons to change it. A click on the number goes back to 100%. */
@Composable
internal fun ScaleControl(
    scale: AppScale,
    onSmallerClick: () -> Unit,
    onBiggerClick: () -> Unit,
    onResetClick: () -> Unit,
) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppIconButton(
            icon = AppIcons.Minus,
            contentDescription = stringResource(Res.string.scale_smaller),
            onClick = onSmallerClick,
            enabled = scale != AppScale.Smallest,
        )
        val description = stringResource(Res.string.scale_reset, scale.percent)
        AppButton(
            text = stringResource(Res.string.scale_percent, scale.percent),
            onClick = onResetClick,
            modifier = Modifier.widthIn(min = 60.dp).semantics { contentDescription = description },
        )
        AppIconButton(
            icon = AppIcons.Plus,
            contentDescription = stringResource(Res.string.scale_bigger),
            onClick = onBiggerClick,
            enabled = scale != AppScale.Biggest,
        )
    }
}
