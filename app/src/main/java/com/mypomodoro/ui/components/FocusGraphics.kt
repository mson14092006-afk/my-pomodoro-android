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
import androidx.compose.material3.MaterialTheme

@Composable
fun Ring(progress: Float, modifier: Modifier = Modifier, complete: Boolean = false) {
    val sweep by animateFloatAsState(progress, tween(450), label = "ring")
    val colors = MaterialTheme.colorScheme
    Canvas(modifier) {
        val stroke = if (complete) 5.dp.toPx() else 8.dp.toPx()
        val radius = size.minDimension / 2 - stroke
        if (complete) drawCircle(colors.secondaryContainer, radius)
        drawCircle(if (complete) colors.primary else colors.surfaceVariant, radius, style = Stroke(stroke))
        if (complete) {
            val check = Path().apply {
                moveTo(center.x - radius * .40f, center.y)
                lineTo(center.x - radius * .12f, center.y + radius * .28f)
                lineTo(center.x + radius * .44f, center.y - radius * .31f)
            }
            drawPath(check, colors.primary, style = Stroke(8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        } else if (sweep > 0f) {
            drawArc(colors.primary, -90f, sweep * 360f, false,
                Offset(center.x - radius, center.y - radius), Size(radius * 2, radius * 2),
                style = Stroke(stroke, cap = StrokeCap.Round))
        }
    }
}

@Composable
fun LockMark() {
    val accent = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(36.dp)) {
        val unit = size.width / 36
        drawRoundRect(accent, Offset(11 * unit, 4 * unit), Size(14 * unit, 21 * unit),
            CornerRadius(7 * unit), style = Stroke(3 * unit))
        drawRoundRect(accent, Offset(6 * unit, 18 * unit), Size(24 * unit, 16 * unit), CornerRadius(4 * unit))
    }
}

@Composable
fun Flame(modifier: Modifier = Modifier, animated: Boolean = false, blazing: Boolean = false) {
    val motion = if (animated) {
        val movement = rememberInfiniteTransition(label = "flame")
        movement.animateFloat(0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)),
            label = "embers")
    } else null
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val time = motion?.value ?: 0f
        val wave = kotlin.math.sin(time * 2f * kotlin.math.PI.toFloat())
        val sway = kotlin.math.sin(time * 4f * kotlin.math.PI.toFloat() + 1f)
        val warm = if (blazing) Color(0xFFF75C26) else Color(0xFFED8046)
        val gold = Color(0xFFFFBA45)
        if (animated) {
            val core = Offset(w * .5f, h * .62f)
            val radius = minOf(w, h) * .64f
            drawCircle(Brush.radialGradient(listOf(warm.copy(alpha = if (blazing) .42f else .23f),
                Color.Transparent), core, radius), radius, core)
            repeat(if (blazing) 22 else 8) { index ->
                val life = (time + index * .137f) % 1f
                val shift = ((index * 37 % 17) - 8) * .035f
                val point = Offset(w * (.5f + shift * (1f + life)), h * (.65f - life * .64f))
                drawCircle(gold.copy(alpha = (1f - life) * .9f),
                    w * (.010f + (index % 3) * .004f) * (1f - life * .6f), point)
            }
        }
        scale(1f, .93f + wave * if (animated) .07f else 0f, Offset(w / 2, h)) {
            val outer = Path().apply {
                moveTo((.50f + sway * .07f) * w, .03f * h)
                cubicTo(.57f*w, .20f*h, .70f*w, .40f*h, .72f*w, .44f*h)
                cubicTo(.79f*w, .42f*h, .76f*w, .34f*h, (.78f + wave * .05f)*w, .30f*h)
                cubicTo(.84f*w, .43f*h, .93f*w, .49f*h, .91f*w, .64f*h)
                cubicTo(.90f*w, 1.11f*h, .10f*w, 1.11f*h, .09f*w, .66f*h)
                cubicTo(.08f*w, .49f*h, .23f*w, .37f*h, (.23f + sway * .03f)*w, .27f*h)
                cubicTo(.28f*w, .38f*h, .28f*w, .48f*h, .33f*w, .46f*h)
                cubicTo(.34f*w, .32f*h, .49f*w, .20f*h, (.50f + sway * .07f)*w, .03f*h)
                close()
            }
            drawPath(outer, Brush.verticalGradient(listOf(gold, warm, Color(0xFFE65631)), endY = h))
            val inner = Path().apply {
                moveTo((.52f + wave * .055f)*w, (.44f + sway * .06f)*h)
                cubicTo(.62f*w, .73f*h, .77f*w, .80f*h, .64f*w, .94f*h)
                cubicTo(.56f*w, 1.03f*h, .32f*w, .99f*h, .31f*w, .86f*h)
                cubicTo(.30f*w, .75f*h, .44f*w, .66f*h, (.52f + wave * .055f)*w, (.44f + sway * .06f)*h)
                close()
            }
            drawPath(inner, Brush.verticalGradient(listOf(Color(0xFFFFCD57), Color(0xFFFFF6C5)), startY = h * .42f, endY = h))
        }
    }
}
