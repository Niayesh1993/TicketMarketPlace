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
 * The app's signature component: a card shaped like a physical ticket stub,
 * with two circular notches cut into the left/right edges and a dashed
 * "tear line" separating two content areas. Reused across the event list,
 * ticket selection rows, and the wallet, so every screen reads as part of
 * one consistent object rather than five unrelated screens.
 *
 * Implementation note: the notches are drawn as solid circles filled with
 * the screen's background color, not a true transparent cutout. That keeps
 * the drawing simple and avoids offscreen-compositing edge cases, at the
 * cost of only looking correct when placed directly on the screen
 * background — which is true everywhere it's used in this app.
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
