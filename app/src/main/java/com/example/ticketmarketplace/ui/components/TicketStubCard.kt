package com.example.ticketmarketplace.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.unit.dp

/**
 * A card shaped like a ticket stub — notches on the sides, dashed tear line
 * down the middle. Reused everywhere a ticket/event shows up.
 *
 * The notches are solid circles painted in the screen background color, not
 * real cutouts, so this only looks right sitting directly on that
 * background — true everywhere it's used here.
 */
@Composable
fun TicketStubCard(
    modifier: Modifier = Modifier,
    leftContent: @Composable RowScope.() -> Unit,
    rightContent: @Composable RowScope.() -> Unit
) {
    val hairline = MaterialTheme.colorScheme.outline
    val screenBackground = MaterialTheme.colorScheme.background

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .border(1.dp, hairline, RoundedCornerShape(12.dp))
            .drawWithContent {
                drawContent()
                val notchRadius = 8.dp.toPx()
                drawCircle(
                    color = screenBackground,
                    radius = notchRadius,
                    center = Offset(0f, size.height / 2f)
                )
                drawCircle(
                    color = screenBackground,
                    radius = notchRadius,
                    center = Offset(size.width, size.height / 2f)
                )
            },
        verticalAlignment = Alignment.CenterVertically
    ) {
        leftContent()
        Box(
            Modifier
                .fillMaxHeight()
                .padding(vertical = 10.dp)
                .width(1.dp)
                .drawBehind {
                    drawLine(
                        color = hairline,
                        start = Offset(0f, 0f),
                        end = Offset(0f, size.height),
                        strokeWidth = 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f))
                    )
                }
        )
        rightContent()
    }
}
