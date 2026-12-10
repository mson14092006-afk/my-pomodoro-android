package com.mypomodoro.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp
import com.mypomodoro.ui.theme.*

@Composable
fun Ring(progress: Float, modifier: Modifier = Modifier, complete: Boolean = false) {
    val sweep by animateFloatAsState(progress, tween(450), label = "ring")
    Canvas(modifier) {
        val stroke = if (complete) 5.dp.toPx() else 8.dp.toPx()
        val radius = size.minDimension / 2 - stroke
        if (complete) drawCircle(Pale, radius)
        drawCircle(if (complete) Sage else Track, radius, style = Stroke(stroke))
        if (complete) {
            val check = Path().apply {
                moveTo(center.x - radius * .40f, center.y)
                lineTo(center.x - radius * .12f, center.y + radius * .28f)
                lineTo(center.x + radius * .44f, center.y - radius * .31f)
            }
            drawPath(check, Sage, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        } else if (sweep > 0f) {
            drawArc(Sage, -90f, sweep * 360f, false,
                Offset(center.x - radius, center.y - radius), Size(radius * 2, radius * 2),
                style = Stroke(stroke, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun LockMark() {
    Canvas(Modifier.size(36.dp)) {
        val unit = size.width / 36
        drawRoundRect(Sage, Offset(11 * unit, 4 * unit), Size(14 * unit, 21 * unit),
            CornerRadius(7 * unit), style = Stroke(3 * unit))
        drawRoundRect(Sage, Offset(6 * unit, 18 * unit), Size(24 * unit, 16 * unit), CornerRadius(4 * unit))
    }
}

@Composable
fun Flame(modifier: Modifier = Modifier, animated: Boolean = false) {
    val flicker = if (animated) {
        rememberInfiniteTransition(label = "flame").animateFloat(.96f, 1.04f,
            infiniteRepeatable(tween(840, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "height").value
    } else 1f
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        scale(1f, flicker, Offset(w / 2, h)) {
            val outer = Path().apply {
                moveTo(.50f * w, .03f * h)
                cubicTo(.57f*w, .28f*h, .93f*w, .36f*h, .91f*w, .64f*h)
                cubicTo(.90f*w, 1.11f*h, .10f*w, 1.11f*h, .09f*w, .66f*h)
                cubicTo(.08f*w, .45f*h, .38f*w, .26f*h, .50f*w, .03f*h)
            }
            drawPath(outer, Color(0xFFF19A54))
            val inner = Path().apply {
                moveTo(.52f*w, .51f*h)
                cubicTo(.62f*w, .73f*h, .77f*w, .80f*h, .64f*w, .94f*h)
                cubicTo(.56f*w, 1.03f*h, .32f*w, .99f*h, .31f*w, .86f*h)
                cubicTo(.30f*w, .75f*h, .44f*w, .66f*h, .52f*w, .51f*h)
            }
            drawPath(inner, Color(0xFFFFD783))
        }
    }
}
