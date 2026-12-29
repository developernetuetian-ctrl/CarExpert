package com.example.carlauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

private const val START = 135f
private const val SWEEP = 270f

@Composable
fun Gauge(value: Float, max: Float, unit: String, theme: CarTheme, size: Dp, color: Color = theme.accent) {
    val frac = (value / max).coerceIn(0f, 1f)
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = this.size.minDimension
            val stroke = w * 0.07f
            val arc = Size(w - 2 * stroke, w - 2 * stroke)
            val tl = Offset(stroke, stroke)
            val c = Offset(w / 2, w / 2)
            when (theme.gauge) {
                GaugeStyle.ARC -> {
                    drawArc(theme.panel, START, SWEEP, false, tl, arc, style = Stroke(stroke, cap = StrokeCap.Round))
                    drawArc(color, START, SWEEP * frac, false, tl, arc, style = Stroke(stroke, cap = StrokeCap.Round))
                }
                GaugeStyle.SEGMENTS -> {
                    val n = 40
                    for (i in 0 until n) {
                        val a = Math.toRadians((START + SWEEP * i / (n - 1)).toDouble())
                        val on = i / (n - 1f) <= frac
                        val r1 = w / 2 - stroke * 2.2f
                        val r2 = w / 2 - stroke * 0.6f
                        drawLine(
                            if (on) color else theme.panel,
                            c + Offset((cos(a) * r1).toFloat(), (sin(a) * r1).toFloat()),
                            c + Offset((cos(a) * r2).toFloat(), (sin(a) * r2).toFloat()),
                            strokeWidth = w * 0.014f, cap = StrokeCap.Round,
                        )
                    }
                }
                GaugeStyle.NEEDLE -> {
                    drawArc(theme.subText.copy(alpha = .35f), START, SWEEP, false, tl, arc, style = Stroke(stroke * .25f))
                    for (i in 0..10) {
                        val a = Math.toRadians((START + SWEEP * i / 10f).toDouble())
                        val r1 = w / 2 - stroke * 2.4f
                        val r2 = w / 2 - stroke * 1.2f
                        drawLine(theme.text,
                            c + Offset((cos(a) * r1).toFloat(), (sin(a) * r1).toFloat()),
                            c + Offset((cos(a) * r2).toFloat(), (sin(a) * r2).toFloat()), strokeWidth = w * 0.012f)
                    }
                    val a = Math.toRadians((START + SWEEP * frac).toDouble())
                    val len = w / 2 - stroke * 3f
                    drawLine(color, c, c + Offset((cos(a) * len).toFloat(), (sin(a) * len).toFloat()),
                        strokeWidth = w * 0.025f, cap = StrokeCap.Round)
                    drawCircle(theme.panel, w * 0.06f, c)
                    drawCircle(color, w * 0.03f, c)
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            Text(value.toInt().toString(), color = theme.text, fontSize = (size.value * 0.28f).sp, fontWeight = FontWeight.Bold)
            Text(unit, color = theme.subText, fontSize = (size.value * 0.08f).sp)
        }
    }
}
