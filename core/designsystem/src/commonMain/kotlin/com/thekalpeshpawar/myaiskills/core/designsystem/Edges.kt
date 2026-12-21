package com.thekalpeshpawar.myaiskills.core.designsystem

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

private val edge = 1.dp

/** Draws the inner edges of a control: [topStart] along the top and left, [bottomEnd] opposite. */
internal fun Modifier.bevel(topStart: Color, bottomEnd: Color): Modifier = drawWithContent {
    drawContent()
    val line = edge.toPx()
    val inner = Size(size.width - 2 * line, size.height - 2 * line)
    drawRect(topStart, Offset(line, line), Size(inner.width, line))
    drawRect(topStart, Offset(line, 2 * line), Size(line, inner.height - line))
    drawRect(bottomEnd, Offset(line, size.height - 2 * line), Size(inner.width, line))
    drawRect(bottomEnd, Offset(size.width - 2 * line, line), Size(line, inner.height - line))
}

/** Draws the focus outline around a control. */
internal fun Modifier.focusRing(visible: Boolean, color: Color): Modifier =
    if (!visible) this else drawWithContent {
        drawContent()
        val width = 2 * edge.toPx()
        drawRect(
            color = color,
            topLeft = Offset(-width / 2, -width / 2),
            size = Size(size.width + width, size.height + width),
            style = Stroke(width),
        )
    }
