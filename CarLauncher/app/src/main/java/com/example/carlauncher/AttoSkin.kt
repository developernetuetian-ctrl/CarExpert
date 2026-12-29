package com.example.carlauncher

import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val AccentOn = Color(0xFF4DA3FF)
private val Dim = Color(0xFFB8C0CC)

private fun go(ctx: Context, i: Intent, fail: String) {
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { Toast.makeText(ctx, fail, Toast.LENGTH_SHORT).show() }
}

@Composable
private fun FanIcon(level: Int, size: Dp, tint: Color) {
    val t = rememberInfiniteTransition(label = "fan")
    val spin by t.animateFloat(0f, 360f, infiniteRepeatable(tween(if (level == 0) 100000 else 1800 / level, easing = LinearEasing), RepeatMode.Restart), label = "spin")
    Canvas(Modifier.size(size)) {
        val c = center; val r = this.size.minDimension / 2f
        rotate(if (level == 0) 0f else spin, c) {
            for (k in 0 until 4) rotate(k * 90f, c) {
                val p = Path().apply { moveTo(c.x, c.y); cubicTo(c.x + r * .1f, c.y - r * .5f, c.x + r * .75f, c.y - r * .95f, c.x + r * .95f, c.y - r * .45f); cubicTo(c.x + r * .6f, c.y - r * .25f, c.x + r * .3f, c.y - r * .1f, c.x, c.y) }
                drawPath(p, tint, style = Stroke(r * .11f, cap = StrokeCap.Round))
            }
        }
        drawCircle(tint, r * .13f, c, style = Stroke(r * .1f))
    }
}

@Composable
private fun DefrostIcon(front: Boolean, on: Boolean, size: Dp) {
    val col = if (on) AccentOn else Color.White
    Canvas(Modifier.size(size)) {
        val w = this.size.width; val h = this.size.height; val sw = w * .07f
        val body = Path().apply {
            if (front) { moveTo(w * .1f, h * .1f); lineTo(w * .9f, h * .1f); lineTo(w, h * .75f); lineTo(0f, h * .75f); close() }
            else { addRoundRect(androidx.compose.ui.geometry.RoundRect(w * .05f, h * .08f, w * .95f, h * .75f, androidx.compose.ui.geometry.CornerRadius(w * .08f))) }
        }
        drawPath(body, col, style = Stroke(sw, cap = StrokeCap.Round))
        for (i in 0 until 3) {
            val x = w * (.28f + i * .22f); val p = Path().apply { moveTo(x, h * .62f); cubicTo(x - w * .07f, h * .5f, x + w * .07f, h * .4f, x, h * .28f) }
            drawPath(p, col, style = Stroke(sw * .8f, cap = StrokeCap.Round))
        }
        drawLine(col, Offset(w * .2f, h * .92f), Offset(w * .8f, h * .92f), sw, StrokeCap.Round)
    }
}

@Composable
private fun ParkIcon(on: Boolean, size: Dp) {
    val tm = rememberTextMeasurer(); val col = if (on) Color(0xFFFF2D2D) else Color(0xFF5A2A2A)
    Canvas(Modifier.size(size)) {
        val c = center; val r = this.size.minDimension / 2f
        drawArc(col, 40f, 100f, false, androidx.compose.ui.geometry.Offset(r * .02f, r * .02f), androidx.compose.ui.geometry.Size(r * 1.96f, r * 1.96f), style = Stroke(r * .1f, cap = StrokeCap.Round))
        drawArc(col, 220f, 100f, false, androidx.compose.ui.geometry.Offset(r * .02f, r * .02f), androidx.compose.ui.geometry.Size(r * 1.96f, r * 1.96f), style = Stroke(r * .1f, cap = StrokeCap.Round))
        drawCircle(col, r * .66f, c, style = Stroke(r * .1f))
        centerText(tm, "P", c, TextStyle(col, (r * .9f).toSp(), FontWeight.Bold))
    }
}

@Composable
private fun Ico(v: ImageVector, size: Dp = 26.dp, tint: Color = Color.White, onClick: () -> Unit) {
    Icon(v, null, tint = tint, modifier = Modifier.size(size).clickable(onClick = onClick))
}

@Composable
fun AttoSkin(d: CarData, onApps: () -> Unit, onThemes: () -> Unit) {
    val ctx = LocalContext.current
    val now by rememberNow()
    var volDlg by remember { mutableStateOf(false) }
    var rename by remember { mutableStateOf(false) }
    val k = if (d.useMph) 0.621371f else 1f
    val su = if (d.useMph) "mph" else "km/h"; val du = if (d.useMph) "mi" else "km"
    val spd = (d.speed * k).roundToInt()
    val hours = d.tripSec / 3600f
    val avg = if (d.tripSec > 30 && d.tripKm > 0.05f) "%.0f".format(d.tripKm / hours * k) else "--"
    val modeName = listOf("Eco", "Normal", "Sport")
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF0B1226), Color(0xFF070B18), Color(0xFF02040A))))) {
        val H = maxHeight
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width; val h = size.height
            val m = Path().apply { moveTo(0f, h * .58f); lineTo(w * .1f, h * .52f); lineTo(w * .2f, h * .56f); lineTo(w * .3f, h * .49f); lineTo(w * .4f, h * .55f); lineTo(w * .7f, h * .55f); lineTo(w * .8f, h * .5f); lineTo(w * .9f, h * .54f); lineTo(w, h * .5f); lineTo(w, h * .66f); lineTo(0f, h * .66f); close() }
            drawPath(m, Color(0xFF141C2E))
            drawRect(Brush.verticalGradient(listOf(Color(0xFF1A2236), Color(0xFF060912)), h * .62f, h * .82f), Offset(0f, h * .62f), androidx.compose.ui.geometry.Size(w, h * .2f))
        }
        Box(Modifier.fillMaxSize().border(3.dp, Color(0xFF7E8492), RoundedCornerShape(20.dp)))

        // ---- top-left cluster
        Row(Modifier.align(Alignment.TopStart).padding(start = 26.dp, top = 10.dp), horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.Top) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(if (d.speed < 1f) "P" else "D", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Medium, lineHeight = 32.sp)
                Text(su, color = Dim, fontSize = 10.sp)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Outlined.DirectionsCar, null, tint = Color.White, modifier = Modifier.size(30.dp))
                Text("$spd $su", color = Dim, fontSize = 10.sp)
            }
            Text(if (d.live) "READY" else "DEMO", color = if (d.live) Color(0xFF22E05A) else Color(0xFFFFB020), fontSize = 24.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 4.dp))
            Icon(Icons.Outlined.Speed, null, tint = Color.White, modifier = Modifier.padding(top = 6.dp).size(30.dp).clickable { d.useMph = !d.useMph })
            Box(Modifier.padding(top = 6.dp)) { ParkIcon(d.speed < 1f, 30.dp) }
        }
        // ---- top-right cluster
        Row(Modifier.align(Alignment.TopEnd).padding(end = 26.dp, top = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.clickable { d.ventTop = !d.ventTop }) { FanIcon(if (d.ventTop) 2 else 0, 24.dp, if (d.ventTop) AccentOn else Color.White) }
            Ico(Icons.Outlined.NotificationsActive, 24.dp) { go(ctx, Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName), "Can't open notifications") }
            Ico(Icons.Outlined.GridView, 24.dp) { onThemes() }
            Ico(Icons.Outlined.Videocam, 24.dp) { go(ctx, Intent(MediaStore.ACTION_VIDEO_CAPTURE), "No camera app") }
            Ico(Icons.AutoMirrored.Outlined.VolumeUp, 24.dp) { volDlg = true }
            Ico(Icons.Outlined.Language, 24.dp) { go(ctx, Intent(Settings.ACTION_WIRELESS_SETTINGS), "Can't open network settings") }
            Text(SimpleDateFormat("HH:mm", Locale.US).format(now), color = Color.White, fontSize = 20.sp)
        }
        // ---- left panel
        Column(Modifier.align(Alignment.CenterStart).padding(start = 26.dp).offset(y = -H * .03f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Energy Consumption", color = Color.White, fontSize = 15.sp)
            Row(verticalAlignment = Alignment.Bottom) { Text("—", color = Color.White, fontSize = 18.sp); Text("  kWh/100km", color = Color.White, fontSize = 17.sp) }
            Row(verticalAlignment = Alignment.Bottom) { Text("—", color = Color.White, fontSize = 18.sp); Text("  L/100km", color = Color.White, fontSize = 17.sp) }
            Spacer(Modifier.height(4.dp))
            Text(if (d.tempC != null) "${d.tempC}°C" else "°C", color = Color.White, fontSize = 26.sp, fontWeight = FontWeight.Light)
            Row(verticalAlignment = Alignment.Bottom) { Text("${d.battPct}", color = Color.White, fontSize = 18.sp); Text("  %", color = Color.White, fontSize = 17.sp) }
        }
        // ---- right panel
        Column(Modifier.align(Alignment.CenterEnd).padding(end = 26.dp).width(190.dp).offset(y = -H * .06f), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Since Start-up", color = Color.White, fontSize = 14.sp, modifier = Modifier.padding(bottom = 4.dp))
            @Composable fun row(l: String, v: String, u: String) = Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
                Text(l, color = Color.White, fontSize = 14.sp)
                Row(verticalAlignment = Alignment.Bottom) { Text(v, color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light); Text(" $u", color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(bottom = 3.dp)) }
            }
            row("Distance", "%.1f".format(d.tripKm * k), du)
            row("Time", "%d:%02d".format(d.tripSec / 3600, d.tripSec / 60 % 60), "h")
            row("Avg. Speed", avg, su)
        }
        // ---- car
        Canvas(Modifier.align(Alignment.Center).offset(y = H * .2f).fillMaxWidth(.5f).height(H * .1f)) {
            drawOval(Brush.radialGradient(listOf(Color(0xFF5F7AA8).copy(alpha = .35f), Color.Transparent), center, size.width * .5f), Offset.Zero, size)
        }
        CarViewer(Modifier.align(Alignment.Center).offset(y = -H * .02f).fillMaxWidth(.34f).fillMaxHeight(.42f))
        Text(d.carName.uppercase(), Modifier.align(Alignment.BottomCenter).padding(bottom = H * .2f).clickable { rename = true },
            color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold, letterSpacing = 4.sp)

        // ---- bottom bar
        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = H * .17f).fillMaxWidth().height(1.dp).background(Color(0x22FFFFFF)))
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(H * .17f).padding(horizontal = 20.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Ico(Icons.Outlined.Home, 28.dp) { onApps() }
            Ico(Icons.Outlined.PhotoCamera, 28.dp) { go(ctx, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "No camera app") }
            Box(Modifier.clickable { d.defFront = !d.defFront }) { DefrostIcon(true, d.defFront, 28.dp) }
            Ico(Icons.Outlined.DirectionsCar, 28.dp) { rename = true }
            Box(Modifier.width(1.dp).height(30.dp).background(Color(0x33FFFFFF)))
            TempControl(d.tempL, { d.tempL = (d.tempL - .5f).coerceAtLeast(16f) }, { d.tempL = (d.tempL + .5f).coerceAtMost(30f) })
            Box(Modifier.clickable { d.fanLevel = (d.fanLevel + 1) % 4 }) { FanIcon(d.fanLevel, 28.dp, if (d.fanLevel > 0) AccentOn else Color.White) }
            TempControl(d.tempR, { d.tempR = (d.tempR - .5f).coerceAtLeast(16f) }, { d.tempR = (d.tempR + .5f).coerceAtMost(30f) })
            Box(Modifier.width(1.dp).height(30.dp).background(Color(0x33FFFFFF)))
            Box(Modifier.clickable { d.defRear = !d.defRear }) { DefrostIcon(false, d.defRear, 28.dp) }
            Ico(Icons.Outlined.Phone, 28.dp) { go(ctx, Intent(Intent.ACTION_DIAL), "No dialer") }
            Ico(Icons.Outlined.DirectionsCar, 28.dp, if (d.driveMode == 2) Color(0xFFFF6B4A) else if (d.driveMode == 0) Color(0xFF22E05A) else Color.White) {
                d.driveMode = (d.driveMode + 1) % 3; Toast.makeText(ctx, "Drive mode: ${modeName[d.driveMode]}", Toast.LENGTH_SHORT).show()
            }
            Ico(if (d.locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen, 28.dp, if (d.locked) Color.White else AccentOn) {
                d.locked = !d.locked; Toast.makeText(ctx, if (d.locked) "Doors locked" else "Doors unlocked", Toast.LENGTH_SHORT).show()
            }
        }
        if (volDlg) VolumeDialog(d) { volDlg = false }
        if (rename) RenameDialog(d.carName, { d.renameCar(it) }) { rename = false }
    }
}

@Composable
private fun TempControl(v: Float, dec: () -> Unit, inc: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(Icons.Default.ChevronLeft, null, tint = Color.White, modifier = Modifier.size(26.dp).clickable(onClick = dec))
        Text("%.1f".format(v), color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Light)
        Icon(Icons.Default.ChevronRight, null, tint = Color.White, modifier = Modifier.size(26.dp).clickable(onClick = inc))
    }
}

@Composable
private fun VolumeDialog(d: CarData, onClose: () -> Unit) {
    var v by remember { mutableFloatStateOf(d.volume()) }
    androidx.compose.material3.AlertDialog(onDismissRequest = onClose, title = { Text("Volume") },
        text = { Slider(v, { v = it; d.setVolume(it) }) },
        confirmButton = { androidx.compose.material3.TextButton(onClose) { Text("Done") } })
}
