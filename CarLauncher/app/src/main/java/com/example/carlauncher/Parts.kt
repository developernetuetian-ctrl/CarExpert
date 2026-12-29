package com.example.carlauncher

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.util.*
import kotlin.math.*

val Orange = Color(0xFFFFA000)
val Steel = Color(0xFF8A8A90)
val Panel = Color(0xFF17171A)

@Composable
fun rememberNow(): State<Date> {
    val s = remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) { while (true) { s.value = Date(); delay(100) } }
    return s
}

fun DrawScope.centerText(tm: TextMeasurer, s: String, c: Offset, style: TextStyle) {
    val r = tm.measure(s, style)
    drawText(r, topLeft = Offset(c.x - r.size.width / 2f, c.y - r.size.height / 2f))
}

private fun pt(c: Offset, r: Float, deg: Float): Offset {
    val a = Math.toRadians(deg.toDouble())
    return Offset(c.x + (cos(a) * r).toFloat(), c.y + (sin(a) * r).toFloat())
}

fun fmtTrip(sec: Int) = if (sec >= 3600) "%d:%02d".format(sec / 3600, sec / 60 % 60) else "%02d:%02d".format(sec / 60, sec % 60)

@Composable
fun AnalogClock(size: Dp, accent: Color = Orange, light: Boolean = false, watch: Boolean = false) {
    val now by rememberNow(); val tm = rememberTextMeasurer()
    val cal = Calendar.getInstance().apply { time = now }
    val h = cal.get(Calendar.HOUR); val m = cal.get(Calendar.MINUTE)
    val s = cal.get(Calendar.SECOND) + cal.get(Calendar.MILLISECOND) / 1000f
    val day = cal.get(Calendar.DAY_OF_MONTH)
    val mon = cal.getDisplayName(Calendar.MONTH, Calendar.SHORT, Locale.getDefault())?.uppercase().orEmpty()
    val dow = cal.getDisplayName(Calendar.DAY_OF_WEEK, Calendar.SHORT, Locale.getDefault())?.uppercase().orEmpty()
    Canvas(Modifier.size(size)) {
        val w = this.size.minDimension; val c = Offset(w / 2, w / 2); val R = w / 2
        val fg = if (light) Color(0xFF14141A) else Color.White
        drawCircle(Brush.radialGradient(if (light) listOf(Color.White, Color(0xFFD8D8DC)) else listOf(Color(0xFF2E2E33), Color(0xFF0A0A0C)), c, R), R, c)
        drawCircle(Brush.sweepGradient(listOf(Color(0xFFB0B0B8), Color(0xFF3A3A40), Color(0xFFB0B0B8))), R - w * .012f, c, style = Stroke(w * .03f))
        for (i in 0 until 60) {
            val major = i % 5 == 0
            drawLine(if (major) fg else Color(0xFF9A9AA0), pt(c, R * if (major) .80f else .86f, i * 6f - 90), pt(c, R * .92f, i * 6f - 90), if (major) w * .014f else w * .006f)
        }
        val ns = TextStyle(fg, (w * .085f).toSp(), FontWeight.Medium)
        for (n in 1..12) centerText(tm, "$n", pt(c, R * .68f, n * 30f - 90), ns)
        centerText(tm, "$day", pt(c, R * .30f, 0f).copy(y = c.y - w * .02f), TextStyle(fg, (w * .13f).toSp(), FontWeight.Bold))
        centerText(tm, mon, Offset(c.x + R * .30f, c.y + w * .08f), TextStyle(accent, (w * .06f).toSp(), FontWeight.Bold))
        centerText(tm, dow, Offset(c.x, c.y + R * .38f), TextStyle(Steel, (w * .06f).toSp()))
        fun hand(deg: Float, len: Float, wd: Float, col: Color) = drawLine(col, pt(c, -R * .12f, deg), pt(c, R * len, deg), wd, StrokeCap.Round)
        hand((h + m / 60f) * 30f - 90, .48f, w * .035f, fg)
        hand((m + s / 60f) * 6f - 90, .72f, w * .024f, fg)
        if (watch) {
            drawRoundRect(Color.Black, Offset(c.x - w * .2f, c.y + R * .52f), Size(w * .4f, w * .12f), CornerRadius(w * .02f))
            drawRoundRect(Steel, Offset(c.x - w * .2f, c.y + R * .52f), Size(w * .4f, w * .12f), CornerRadius(w * .02f), style = Stroke(2f))
            centerText(tm, "${cal.get(Calendar.YEAR)}", Offset(c.x, c.y + R * .52f + w * .06f), TextStyle(Color.White, (w * .085f).toSp(), FontWeight.Bold))
        }
        hand(s * 6f - 90, .80f, w * .012f, accent)
        drawCircle(accent, w * .035f, c); drawCircle(Color.Black, w * .012f, c)
    }
}

@Composable
fun AnalogSpeedo(speed: Float, size: Dp, max: Float = 160f) {
    val tm = rememberTextMeasurer()
    val v by animateFloatAsState(speed, label = "needle")
    Canvas(Modifier.size(size)) {
        val w = this.size.minDimension; val c = Offset(w / 2, w / 2); val R = w / 2
        fun a(f: Float) = 135f + 270f * f
        drawCircle(Brush.radialGradient(listOf(Color(0xFF26262A), Color(0xFF050506)), c, R), R, c)
        drawCircle(Brush.sweepGradient(listOf(Color(0xFFB0B0B8), Color(0xFF3A3A40), Color(0xFFB0B0B8))), R - w * .012f, c, style = Stroke(w * .03f))
        val band = Size(w * .84f, w * .84f); val tl = Offset(w * .08f, w * .08f)
        drawArc(Color(0xFF1E6BFF), a(0f), 270f * .5f, false, tl, band, style = Stroke(w * .018f))
        drawArc(Color(0xFF2EC24A), a(.5f), 270f * .2f, false, tl, band, style = Stroke(w * .018f))
        drawArc(Color(0xFFE53935), a(.7f), 270f * .3f, false, tl, band, style = Stroke(w * .018f))
        var k = 0
        while (k <= max) {
            val f = k / max; val major = k % 20 == 0
            drawLine(Color.White, pt(c, R * if (major) .70f else .76f, a(f)), pt(c, R * .82f, a(f)), if (major) w * .012f else w * .006f)
            if (major) centerText(tm, "$k", pt(c, R * .57f, a(f)), TextStyle(Color.White, (w * .075f).toSp(), FontWeight.Medium))
            k += 10
        }
        val mc = Offset(c.x, c.y - R * .08f); val mr = R * .30f
        drawCircle(Color(0xFF0C0C0E), mr, mc); drawCircle(Color(0xFFFFC107), mr, mc, style = Stroke(w * .012f))
        for (i in 0 until 12) drawLine(Color(0xFFFFC107), pt(mc, mr * .78f, i * 30f), pt(mc, mr * .94f, i * 30f), w * .006f)
        val ma = 135f + 270f * ((v / max) * 5f % 1f)
        drawLine(Color(0xFFFFC107), mc, pt(mc, mr * .8f, ma), w * .012f, StrokeCap.Round)
        centerText(tm, "M", Offset(mc.x, mc.y + mr * .35f), TextStyle(Color(0xFFFFC107), (w * .05f).toSp(), FontWeight.Bold))
        centerText(tm, "Km/H", Offset(c.x, c.y + R * .44f), TextStyle(Color.White, (w * .07f).toSp(), FontWeight.Bold))
        val ang = a((v / max).coerceIn(0f, 1.02f))
        drawLine(Color.White, pt(c, -R * .15f, ang), pt(c, R * .78f, ang), w * .03f, StrokeCap.Round)
        drawLine(Color(0xFFE53935), pt(c, -R * .12f, ang), pt(c, R * .76f, ang), w * .018f, StrokeCap.Round)
        drawCircle(Color(0xFF222226), w * .06f, c); drawCircle(Color(0xFFE53935), w * .025f, c)
    }
}

@Composable
private fun animateFloatAsState(t: Float, label: String): State<Float> =
    androidx.compose.animation.core.animateFloatAsState(t, androidx.compose.animation.core.tween(400), label = label)

@Composable
fun CompassDial(heading: Float, altitude: Float, size: Dp) {
    val tm = rememberTextMeasurer()
    Canvas(Modifier.size(size)) {
        val w = this.size.minDimension; val c = Offset(w / 2, w / 2); val R = w / 2
        drawCircle(Brush.radialGradient(listOf(Color(0xFF26262A), Color(0xFF050506)), c, R), R, c)
        drawCircle(Brush.sweepGradient(listOf(Color(0xFFB0B0B8), Color(0xFF3A3A40), Color(0xFFB0B0B8))), R - w * .012f, c, style = Stroke(w * .03f))
        for (d in 0 until 360 step 10) {
            val ang = d - heading - 90f
            val card = d % 90 == 0
            drawLine(if (d == 0) Color(0xFFE53935) else Color.White, pt(c, R * if (card) .72f else .80f, ang), pt(c, R * .88f, ang), w * if (card) .014f else .007f)
            if (card) centerText(tm, listOf("N", "E", "S", "W")[d / 90], pt(c, R * .58f, ang), TextStyle(if (d == 0) Color(0xFFE53935) else Color.White, (w * .1f).toSp(), FontWeight.Bold))
            else if (d % 30 == 0) centerText(tm, "$d", pt(c, R * .62f, ang), TextStyle(Steel, (w * .055f).toSp()))
        }
        val p = Path().apply { moveTo(c.x, c.y - R * .42f); lineTo(c.x - w * .04f, c.y); lineTo(c.x + w * .04f, c.y); close() }
        drawPath(p, Color(0xFFFFD54F)); drawCircle(Color(0xFF222226), w * .03f, c)
        centerText(tm, "ALT", Offset(c.x, c.y + R * .34f), TextStyle(Steel, (w * .06f).toSp()))
        centerText(tm, "${altitude.roundToInt()} m", Offset(c.x, c.y + R * .50f), TextStyle(Color.White, (w * .08f).toSp(), FontWeight.Bold))
    }
}

@Composable
fun SmallGauge(frac: Float, label: String, value: String, size: Dp, accent: Color = Color(0xFFE53935)) {
    val tm = rememberTextMeasurer()
    Canvas(Modifier.size(size)) {
        val w = this.size.minDimension; val c = Offset(w / 2, w / 2); val R = w / 2
        drawCircle(Brush.radialGradient(listOf(Color(0xFF26262A), Color(0xFF050506)), c, R), R, c)
        drawCircle(Color(0xFF6A6A70), R - w * .01f, c, style = Stroke(w * .03f))
        drawArc(Color(0xFF3A3A40), 135f, 270f, false, Offset(w * .14f, w * .14f), Size(w * .72f, w * .72f), style = Stroke(w * .035f))
        drawArc(accent, 135f, 270f * frac.coerceIn(0f, 1f), false, Offset(w * .14f, w * .14f), Size(w * .72f, w * .72f), style = Stroke(w * .035f))
        val ang = 135f + 270f * frac.coerceIn(0f, 1f)
        drawLine(Color.White, c, pt(c, R * .6f, ang), w * .025f, StrokeCap.Round)
        drawCircle(Color(0xFF222226), w * .05f, c)
        centerText(tm, value, Offset(c.x, c.y + R * .45f), TextStyle(Color.White, (w * .13f).toSp(), FontWeight.Bold))
        centerText(tm, label, Offset(c.x, c.y - R * .42f), TextStyle(Steel, (w * .11f).toSp(), FontWeight.Bold))
    }
}

@Composable
fun FlipDigits(value: Int, digits: Int = 3, height: Dp = 44.dp) {
    val s = value.coerceIn(0, 10.0.pow(digits).toInt() - 1).toString().padStart(digits, '0')
    Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        s.forEach { ch ->
            Box(Modifier.size(height * .66f, height).clip(RoundedCornerShape(4.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2C2C30), Color(0xFF0C0C0E)))), contentAlignment = Alignment.Center) {
                Text("$ch", color = Color.White, fontSize = (height.value * .7f).sp, fontWeight = FontWeight.Bold)
                Box(Modifier.fillMaxWidth().height(1.dp).background(Color.Black))
            }
        }
    }
}

@Composable
fun Tag(text: String, modifier: Modifier = Modifier) {
    Text(text, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
        modifier = modifier.background(Color(0xFF55555A), RoundedCornerShape(3.dp)).padding(horizontal = 14.dp, vertical = 2.dp))
}

@Composable
fun TopClockBar(modifier: Modifier = Modifier, week: Boolean = true) {
    val now by rememberNow()
    val cal = Calendar.getInstance().apply { time = now }
    val dow = (cal.get(Calendar.DAY_OF_WEEK) + 5) % 7  // Mon = 0
    Column(modifier.clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
        .background(Brush.verticalGradient(listOf(Color(0xFF3A3A3F), Color(0xFF0E0E10))))
        .padding(horizontal = 28.dp, vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("%02d:%02d".format(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)), color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
        if (week) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEachIndexed { i, d ->
                Text(d, fontSize = 9.sp, color = if (i == dow) Color.White else Color(0xFF777780), fontWeight = if (i == dow) FontWeight.Bold else FontWeight.Normal,
                    modifier = if (i == dow) Modifier.background(Color(0xFF55555A), RoundedCornerShape(2.dp)).padding(horizontal = 2.dp) else Modifier)
            }
        }
    }
}

@Composable
fun MediaBar(d: CarData, modifier: Modifier = Modifier, showTitle: Boolean = true, onPick: (() -> Unit)? = null) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (showTitle) Text(
            if (d.title.isNotEmpty()) "${d.title}${if (d.artist.isNotEmpty()) " – " + d.artist else ""}" else if (d.mediaAccess) "Nothing playing" else "Tap the palette to enable music info",
            color = Color(0xFFB0B0B8), fontSize = 11.sp, maxLines = 1)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(28.dp).clickable { d.prev() })
            Box(Modifier.size(38.dp).border(2.dp, Color.White, CircleShape).clip(CircleShape).clickable { d.playPause() }, contentAlignment = Alignment.Center) {
                Icon(if (d.playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(24.dp))
            }
            Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(28.dp).clickable { d.next() })
        }
    }
}

@Composable
fun SideBars(playing: Boolean, modifier: Modifier = Modifier, fromRight: Boolean = false) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (true) { t += .18f; delay(60) } }
    Canvas(modifier) {
        val rows = 16; val rh = size.height / rows
        for (i in 0 until rows) {
            val f = if (playing) abs(sin(t * 1.3f + i * .8f)) * .75f + .2f else .12f
            val col = lerp(Color(0xFFE53935), Color(0xFF2EC24A), i / (rows - 1f))
            val len = size.width * f
            drawRect(col.copy(alpha = if (playing) .95f else .4f), Offset(if (fromRight) size.width - len else 0f, i * rh + rh * .12f), Size(len, rh * .76f))
        }
    }
}

@Composable
fun RoadCar(speed: Float, tunnel: Boolean, modifier: Modifier = Modifier, accent: Color = Color(0xFF3DA5FF), skyline: Boolean = false) {
    var phase by remember { mutableFloatStateOf(0f) }
    val sp by rememberUpdatedState(speed)
    LaunchedEffect(Unit) {
        var last = 0L
        while (true) withFrameNanos { n ->
            if (last != 0L) phase = (phase + (n - last) / 1e9f * (.15f + sp / 120f)) % 1f
            last = n
        }
    }
    Canvas(modifier) {
        val w = size.width; val h = size.height; val hy = h * .25f; val cx = w / 2
        drawRect(Brush.radialGradient(listOf(Color(0xFF55555C).copy(alpha = .55f), Color.Transparent), Offset(cx, hy), w * .5f), Offset(0f, 0f), Size(w, h))
        if (skyline) {
            var x = 0f; var k = 0
            while (x < w) { val bw = w * (.05f + (k * 37 % 7) * .008f); val bh = h * (.12f + (k * 53 % 9) * .035f)
                drawRect(Color(0xFF1B1B1F), Offset(x, hy - bh), Size(bw, bh)); x += bw + 2f; k++ }
        }
        val road = Path().apply { moveTo(cx - w * .04f, hy); lineTo(cx + w * .04f, hy); lineTo(cx + w * .5f, h); lineTo(cx - w * .5f, h); close() }
        drawPath(road, Brush.verticalGradient(listOf(Color(0xFF050506), Color(0xFF2A2A2E)), hy, h))
        drawLine(Color(0xFFCCCCCC).copy(alpha = .6f), Offset(cx - w * .04f, hy), Offset(cx - w * .5f, h), 2f)
        drawLine(Color(0xFFCCCCCC).copy(alpha = .6f), Offset(cx + w * .04f, hy), Offset(cx + w * .5f, h), 2f)
        val n = 8
        for (i in 0 until n) {
            val t = ((i + phase) % n) / n; val t2 = t * t
            val y = hy + (h - hy) * t2; val ww = 1.5f + w * .02f * t2 * 3; val len = (h - hy) * .09f * (t2 + .1f)
            drawRect(Color.White.copy(alpha = .35f + .6f * t), Offset(cx - ww / 2, y), Size(ww, len))
        }
        if (tunnel) for (k in 0 until 7) {
            val t = ((k + phase) % 7) / 7f; val s = t.pow(1.7f)
            val rw = w * .95f * s + w * .03f; val rh = (h - hy) * .95f * s + h * .03f
            drawRoundRect(accent.copy(alpha = (1f - s * .6f) * .8f), Offset(cx - rw / 2, hy - rh * .25f + rh * .1f), Size(rw, rh), CornerRadius(rw * .1f), style = Stroke(1.5f + 3f * s))
        }
        val cw = w * .30f; val ch = cw * .62f; val by = h * .985f
        drawOval(Color.Black.copy(alpha = .6f), Offset(cx - cw * .6f, by - ch * .15f), Size(cw * 1.2f, ch * .3f))
        for (sx in listOf(-1, 1)) drawRoundRect(Color(0xFF050506), Offset(cx + sx * cw * .5f - cw * .07f, by - ch * .32f), Size(cw * .14f, ch * .32f), CornerRadius(4f))
        drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF2A2A30), Color(0xFF0E0E10)), by - ch * .6f, by - ch * .1f), Offset(cx - cw * .5f, by - ch * .62f), Size(cw, ch * .5f), CornerRadius(cw * .1f))
        val cab = Path().apply {
            moveTo(cx - cw * .38f, by - ch * .58f); lineTo(cx - cw * .28f, by - ch); lineTo(cx + cw * .28f, by - ch); lineTo(cx + cw * .38f, by - ch * .58f); close()
        }
        drawPath(cab, Color(0xFF1C1C21))
        val win = Path().apply {
            moveTo(cx - cw * .32f, by - ch * .62f); lineTo(cx - cw * .24f, by - ch * .94f); lineTo(cx + cw * .24f, by - ch * .94f); lineTo(cx + cw * .32f, by - ch * .62f); close()
        }
        drawPath(win, Color(0xFF08080A))
        for (sx in listOf(-1, 1)) drawRoundRect(Color(0xFFFF2A2A), Offset(cx + sx * cw * .36f - cw * .13f, by - ch * .5f), Size(cw * .26f, ch * .09f), CornerRadius(3f))
        drawRoundRect(Color.White.copy(alpha = .25f), Offset(cx - cw * .5f, by - ch * .62f), Size(cw, ch * .5f), CornerRadius(cw * .1f), style = Stroke(1.5f))
    }
}

@Composable
fun CarSide(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height
        fun P(x: Float, y: Float) = Offset(x * w, y * h)
        val body = Path().apply {
            moveTo(w * .04f, h * .72f); lineTo(w * .04f, h * .54f); quadraticBezierTo(w * .05f, h * .46f, w * .20f, h * .44f)
            lineTo(w * .34f, h * .40f); quadraticBezierTo(w * .42f, h * .14f, w * .54f, h * .12f); lineTo(w * .72f, h * .12f)
            quadraticBezierTo(w * .86f, h * .18f, w * .92f, h * .42f); lineTo(w * .96f, h * .50f); quadraticBezierTo(w * .98f, h * .58f, w * .97f, h * .72f); close()
        }
        drawOval(Color.Black.copy(alpha = .7f), P(.02f, .80f), Size(w * .96f, h * .14f))
        drawPath(body, Brush.verticalGradient(listOf(Color(0xFF55555B), Color(0xFF17171A), Color(0xFF0A0A0C))))
        val win = Path().apply {
            moveTo(w * .40f, h * .40f); lineTo(w * .46f, h * .20f); lineTo(w * .53f, h * .17f); lineTo(w * .53f, h * .40f); close()
            moveTo(w * .56f, h * .17f); lineTo(w * .71f, h * .17f); lineTo(w * .83f, h * .40f); lineTo(w * .56f, h * .40f); close()
        }
        drawPath(win, Color(0xFF0B0B0D))
        drawPath(body, Color.White.copy(alpha = .22f), style = Stroke(2f))
        drawRoundRect(Color(0xFFFFE082), P(.05f, .50f), Size(w * .07f, h * .06f), CornerRadius(4f))
        drawRoundRect(Color(0xFFFF2A2A), P(.94f, .50f), Size(w * .03f, h * .08f), CornerRadius(3f))
        for (cx in listOf(.22f, .78f)) {
            drawCircle(Color(0xFF050506), h * .19f, P(cx, .72f)); drawCircle(Color(0xFF55555B), h * .12f, P(cx, .72f)); drawCircle(Color(0xFF16161A), h * .06f, P(cx, .72f))
        }
    }
}



