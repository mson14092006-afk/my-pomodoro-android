package com.mypomodoro.ui.components

import androidx.compose.foundation.Canvas
import com.mypomodoro.ui.theme.LocalDarkAppearance
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.unit.dp

@Composable
fun Scene(meditation: Boolean) {
    val night = LocalDarkAppearance.current
    Canvas(Modifier.fillMaxWidth().aspectRatio(2f).clip(RoundedCornerShape(28.dp))) {
        scale(size.width / 360f, pivot = Offset.Zero) {
            val sky = when {
                night && meditation -> listOf(Color(0xFF25233E), Color(0xFF4E4366), Color(0xFF755A78))
                night -> listOf(Color(0xFF172E35), Color(0xFF33525A), Color(0xFF5D7472))
                meditation -> listOf(Color(0xFF958BC9), Color(0xFFFFB7AB), Color(0xFFFFDEA9))
                else -> listOf(Color(0xFF6DB9CA), Color(0xFFBBE3D6), Color(0xFFFFE8AE))
            }
            val far = if (night) Color(0xFF4B6671) else if (meditation) Color(0xFF9985B2) else Color(0xFF78B1AA)
            val mid = if (meditation) Color(0xFF655F91) else Color(0xFF367976)
            val dark = if (meditation) Color(0xFF352F59) else Color(0xFF173F46)
            val light = if (night) Color(0xFFE9E8FF) else Color(0xFFFFF0BF)
            fun polygon(color: Color, vararg points: Int) {
                drawPath(Path().apply {
                    moveTo(points[0].toFloat(), points[1].toFloat())
                    for (i in 2 until points.size step 2) lineTo(points[i].toFloat(), points[i+1].toFloat())
                    close()
                }, color)
            }
            drawRect(Brush.verticalGradient(sky, endY = 122f), size = Size(360f, 180f))
            val sun = Offset(if (meditation) 180f else 255f, 66f)
            for (r in listOf(62f, 48f, 34f)) drawCircle(light.copy(alpha = if (r > 34) .23f else 1f), r, sun)
            polygon(far, 0,73, 52,41, 100,77, 124,65, 194,105, 255,61, 275,67, 337,26, 360,47, 360,135, 0,135)
            polygon(mid, 0,49, 85,99, 111,92, 190,121, 255,95, 290,91, 360,58, 360,134, 0,134)
            drawRect(Brush.verticalGradient(listOf(sky.last(), far), 116f, 180f), Offset(0f,116f), Size(360f,64f))
            repeat(21) {
                val x = (it * 83 % 340).toFloat()
                val y = 120f + it * 17 % 58
                drawLine(light.copy(.65f), Offset(x,y), Offset(x+27,y), 1.6f)
            }
            for (x in listOf(82f, 106f, 118f)) {
                val y = 24f + x % 17
                drawLine(mid, Offset(x-5,y-2), Offset(x,y+1), 1.7f)
                drawLine(mid, Offset(x,y+1), Offset(x+5,y-3), 1.7f)
            }
            if (meditation) {
                drawOval(dark, Offset(93f,149f), Size(174f,39f))
                drawOval(mid, Offset(103f,145f), Size(154f,23f))
                drawCircle(dark, 8f, Offset(180f,44f))
                drawCircle(dark, 15f, Offset(180f,61f))
                polygon(dark, 174,70, 186,70, 188,79, 202,85, 196,116, 205,139, 155,139, 164,116, 158,85, 172,79)
                for (side in listOf(-1f,1f)) {
                    val elbow = Offset(180+side*31,117f)
                    drawLine(dark, Offset(180+side*16,91f), elbow, 13f, StrokeCap.Round)
                    drawLine(dark, elbow, Offset(180+side*53,126f), 10f, StrokeCap.Round)
                    drawLine(dark, Offset(180+side*45,137f), Offset(180-side*11,146f), 24f, StrokeCap.Round)
                    drawLine(mid, Offset(180+side*40,137f), Offset(180+side*9,144f), 2f)
                }
                polygon(far, 161,86, 170,81, 197,112, 196,120)
            } else {
                polygon(dark, 0,113, 98,124, 200,132, 360,166, 360,180, 0,180)
                polygon(Color(0xFFB66440), 132,107, 170,65, 203,107, 203,144, 132,144)
                polygon(Color(0xFF743E34), 203,107, 238,107, 238,144, 203,144)
                polygon(dark, 118,110, 169,52, 207,52, 247,110, 201,110, 169,70, 135,110)
                drawRect(light, Offset(158f,102f), Size(20f,28f))
                drawRect(light, Offset(211f,116f), Size(15f,13f))
                drawLine(dark, Offset(168f,102f), Offset(168f,130f), 2f)
            }
            for (x in listOf(0, 27, 50, 315, 341, 360)) {
                val bottom = 154 + x % 23
                val top = bottom - 57 - x * 17 % 71
                repeat(3) { i ->
                    val w = 14 + 6*i
                    val y = top + (bottom-top)*i/4
                    polygon(dark, x,y, x-w,y+(bottom-top)/2, x+w,y+(bottom-top)/2)
                }
                drawRect(dark, Offset(x-3f,bottom-12f), Size(6f,42f))
            }
            drawOval(dark, Offset(-80f,150f), Size(200f,76f))
            drawOval(dark, Offset(249f,157f), Size(188f,76f))
        }
    }
}
