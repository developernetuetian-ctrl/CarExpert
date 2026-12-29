package com.example.carlauncher

import android.content.Context
import android.content.Intent
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.roundToInt

private val TBg = Color(0xFF000000)
private val TPanel = Color(0xFF0E0F11)
private val TLine = Color(0xFF26282C)
private val TGray = Color(0xFF8B8E94)
private val TBlue = Color(0xFF3E6AE1)
private val TRed = Color(0xFFE31937)
private val TGreen = Color(0xFF3DDC84)

private fun tgo(ctx: Context, i: Intent, fail: String) {
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { Toast.makeText(ctx, fail, Toast.LENGTH_SHORT).show() }
}

@Composable
private fun TIco(v: ImageVector, size: Dp = 24.dp, tint: Color = Color.White, onClick: () -> Unit) {
    Icon(v, null, tint = tint, modifier = Modifier.size(size).clickable(onClick = onClick))
}

@Composable
private fun TTemp(v: Float, dec: () -> Unit, inc: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(Icons.Default.ChevronLeft, null, tint = TGray, modifier = Modifier.size(22.dp).clickable(onClick = dec))
        Text("%.1f".format(v), color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Light)
        Icon(Icons.Default.ChevronRight, null, tint = TGray, modifier = Modifier.size(22.dp).clickable(onClick = inc))
    }
}

@Composable
fun TeslaSkin(d: CarData, onApps: () -> Unit, onThemes: () -> Unit, onNav: () -> Unit) {
    val ctx = LocalContext.current
    val now by rememberNow()
    var rename by remember { mutableStateOf(false) }
    var volDlg by remember { mutableStateOf(false) }
    val k = if (d.useMph) 0.621371f else 1f
    val su = if (d.useMph) "mph" else "km/h"
    val spd = (d.speed * k).roundToInt()
    val gear = if (d.speed < 1f) "P" else "D"
    val modeName = listOf("Chill", "Standard", "Sport")

    BoxWithConstraints(Modifier.fillMaxSize().background(TBg)) {
        val H = maxHeight
        // ---- top status bar
        Row(Modifier.align(Alignment.TopStart).fillMaxWidth().height(H * .1f).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            TIco(if (d.locked) Icons.Outlined.Lock else Icons.Outlined.LockOpen, 18.dp, if (d.locked) Color.White else TBlue) {
                d.locked = !d.locked; Toast.makeText(ctx, if (d.locked) "Doors locked" else "Doors unlocked", Toast.LENGTH_SHORT).show()
            }
            Text(d.carName, color = Color.White, fontSize = 13.sp, modifier = Modifier.clickable { rename = true })
            Spacer(Modifier.weight(1f))
            Text(SimpleDateFormat("h:mm a", Locale.US).format(now).lowercase(), color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            d.tempC?.let { Text("$it°C", color = Color.White, fontSize = 13.sp) }
            Icon(Icons.Outlined.Wifi, null, tint = if (d.wifiOn) Color.White else Color(0xFF4A4C50), modifier = Modifier.size(16.dp))
            Icon(Icons.Outlined.Bluetooth, null, tint = if (d.btOn) Color.White else Color(0xFF4A4C50), modifier = Modifier.size(16.dp))
            TIco(Icons.Outlined.Settings, 18.dp, TGray) { onThemes() }
        }

        // ---- left: vehicle panel
        Column(Modifier.align(Alignment.TopStart).padding(top = H * .1f).fillMaxWidth(.4f).fillMaxHeight().padding(start = 18.dp, bottom = H * .15f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                listOf("P", "R", "N", "D").forEach { g ->
                    Text(g, color = if (g == gear) Color.White else Color(0xFF4A4C50), fontSize = 18.sp, fontWeight = if (g == gear) FontWeight.Bold else FontWeight.Normal)
                }
                Spacer(Modifier.weight(1f))
                Icon(Icons.Outlined.BatteryFull, null, tint = if (d.battPct < 20) TRed else TGreen, modifier = Modifier.size(18.dp))
                Text("${d.battPct}%", color = Color.White, fontSize = 14.sp)
            }
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(top = 4.dp)) {
                Text("$spd", color = Color.White, fontSize = 76.sp, fontWeight = FontWeight.Light, lineHeight = 76.sp, modifier = Modifier.clickable { d.useMph = !d.useMph })
                Text(su, color = TGray, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp, bottom = 12.dp))
            }
            Box(Modifier.fillMaxWidth().weight(1f)) {
                Canvas(Modifier.align(Alignment.BottomCenter).fillMaxWidth(.9f).height(H * .08f)) {
                    drawOval(Brush.radialGradient(listOf(Color(0xFF3A3D44).copy(alpha = .6f), Color.Transparent), center, size.width * .5f), Offset.Zero, size)
                }
                CarViewer(Modifier.align(Alignment.Center).fillMaxSize().padding(bottom = 6.dp))
            }
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("TRIP" to "%.1f %s".format(d.tripKm * k, if (d.useMph) "mi" else "km"), "TIME" to "%d:%02d".format(d.tripSec / 3600, d.tripSec / 60 % 60), "MODE" to modeName[d.driveMode.coerceIn(0, 2)]).forEach { (a, b) ->
                    Column(Modifier.clickable { if (a == "TRIP") d.resetTrip() else if (a == "MODE") { d.driveMode = (d.driveMode + 1) % 3 } }) {
                        Text(a, color = TGray, fontSize = 9.sp, letterSpacing = 1.sp)
                        Text(b, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Light)
                    }
                }
            }
        }

        // ---- right: map card with nav overlay
        Box(Modifier.align(Alignment.TopEnd).padding(top = H * .1f).fillMaxWidth(.58f).fillMaxHeight().padding(end = 10.dp, bottom = H * .15f).clip(RoundedCornerShape(14.dp)).background(TPanel)) {
            MapPanel(d, Modifier.fillMaxSize())
            if (d.route == null) Box(Modifier.fillMaxSize().clickable(onClick = onNav))
            Row(Modifier.align(Alignment.TopStart).padding(10.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xE60E0F11)).clickable(onClick = onNav).padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(if (d.navManeuver.isNotEmpty()) maneuverVector(d.navManeuver) else Icons.Outlined.Navigation, null, tint = Color.White, modifier = Modifier.size(24.dp))
                Column(Modifier.padding(start = 10.dp)) {
                    Text(d.navTitle.ifEmpty { "Navigate" }, color = Color.White, fontSize = 14.sp, maxLines = 1, modifier = Modifier.widthIn(max = 220.dp))
                    Text(if (d.navActive) listOf(d.navText, d.navSub).filter { it.isNotEmpty() }.joinToString(" · ") else "Tap to set destination", color = TGray, fontSize = 10.sp, maxLines = 1, modifier = Modifier.widthIn(max = 220.dp))
                }
            }
            // media pill
            Row(Modifier.align(Alignment.BottomStart).padding(10.dp).clip(RoundedCornerShape(50)).background(Color(0xE60E0F11)).padding(horizontal = 14.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                TIco(Icons.Outlined.SkipPrevious, 20.dp) { d.prev() }
                TIco(if (d.playing) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, 24.dp) { d.playPause() }
                TIco(Icons.Outlined.SkipNext, 20.dp) { d.next() }
                Text(d.title.ifEmpty { "Nothing playing" }, color = Color.White, fontSize = 12.sp, maxLines = 1, modifier = Modifier.widthIn(max = 160.dp))
            }
        }

        // ---- bottom dock
        Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(1.dp).offset(y = -H * .14f).background(TLine))
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(H * .14f).padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            TIco(Icons.Outlined.DirectionsCar, 26.dp) { rename = true }
            TTemp(d.tempL, { d.tempL = (d.tempL - .5f).coerceAtLeast(16f) }, { d.tempL = (d.tempL + .5f).coerceAtMost(30f) })
            TIco(Icons.Outlined.Air, 24.dp, if (d.fanLevel > 0) TBlue else Color.White) { d.fanLevel = (d.fanLevel + 1) % 4 }
            TTemp(d.tempR, { d.tempR = (d.tempR - .5f).coerceAtLeast(16f) }, { d.tempR = (d.tempR + .5f).coerceAtMost(30f) })
            Box(Modifier.width(1.dp).height(26.dp).background(TLine))
            TIco(Icons.Outlined.Navigation, 24.dp) { onNav() }
            TIco(Icons.Outlined.MusicNote, 24.dp) { d.playPause() }
            TIco(Icons.Outlined.Phone, 24.dp) { tgo(ctx, Intent(Intent.ACTION_DIAL), "No dialer") }
            TIco(Icons.Outlined.PhotoCamera, 24.dp) { tgo(ctx, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "No camera app") }
            TIco(Icons.AutoMirrored.Outlined.VolumeUp, 24.dp) { volDlg = true }
            TIco(Icons.Outlined.GridView, 24.dp) { onApps() }
        }
        if (volDlg) androidx.compose.material3.AlertDialog(onDismissRequest = { volDlg = false }, title = { Text("Volume") },
            text = { var v by remember { mutableFloatStateOf(d.volume()) }; androidx.compose.material3.Slider(v, { v = it; d.setVolume(it) }) },
            confirmButton = { androidx.compose.material3.TextButton({ volDlg = false }) { Text("Done") } })
        if (rename) RenameDialog(d.carName, { d.renameCar(it) }) { rename = false }
    }
}
