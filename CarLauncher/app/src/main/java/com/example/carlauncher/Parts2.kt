package com.example.carlauncher

import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.MapStyleOptions
import com.google.maps.android.compose.*
import androidx.compose.ui.graphics.vector.ImageVector
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

val Num = FontFamily(Typeface.create("sans-serif-condensed", Typeface.BOLD))
private val MetalTop = Color(0xFF55555B)
private val MetalBot = Color(0xFF0E0E10)

/** Panel with slanted sides: wide edge on top (hanging from the top bezel) or on the bottom. */
fun slantShape(fromTop: Boolean) = GenericShape { s, _ ->
    val ins = s.height * .9f
    if (fromTop) { moveTo(0f, 0f); lineTo(s.width, 0f); lineTo(s.width - ins, s.height); lineTo(ins, s.height) }
    else { moveTo(ins, 0f); lineTo(s.width - ins, 0f); lineTo(s.width, s.height); lineTo(0f, s.height) }
    close()
}

@Composable
fun HeaderPanel(modifier: Modifier = Modifier, fromTop: Boolean = true, content: @Composable BoxScope.() -> Unit) {
    val shape = slantShape(fromTop)
    Box(modifier.clip(shape).background(Brush.verticalGradient(if (fromTop) listOf(MetalTop, MetalBot) else listOf(MetalBot, MetalTop)))
        .border(1.dp, Color(0xFF9A9AA2), shape).padding(horizontal = 34.dp, vertical = 2.dp), contentAlignment = Alignment.Center, content = content)
}

/** Dark cockpit frame with metallic edge, like the reference screens. */
@Composable
fun Bezel(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width; val h = size.height; val rr = h * .12f
        val metal = Brush.verticalGradient(listOf(Color(0xFF8A8A92), Color(0xFF2A2A2E), Color(0xFF8A8A92)))
        val p = Path().apply { addRoundRect(androidx.compose.ui.geometry.RoundRect(2f, 2f, w - 2f, h - 2f, CornerRadius(rr))) }
        drawPath(p, metal, style = Stroke(5f))
        drawRoundRect(Color(0xFF000000).copy(alpha = .55f), Offset(10f, 10f), Size(w - 20f, h - 20f), CornerRadius(rr), style = Stroke(10f))
    }
}

@Composable
fun SidePanel(icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit, left: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(topEnd = if (left) 14.dp else 0.dp, bottomEnd = if (left) 14.dp else 0.dp, topStart = if (left) 0.dp else 14.dp, bottomStart = if (left) 0.dp else 14.dp)
    Box(modifier.clip(shape).background(Brush.horizontalGradient(if (left) listOf(Color(0xFF3A3A3F), Color(0xFF1A1A1D)) else listOf(Color(0xFF1A1A1D), Color(0xFF3A3A3F))))
        .clickable(onClick = onClick).padding(horizontal = 6.dp, vertical = 18.dp), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color(0xFFB0B0B8), modifier = Modifier.size(22.dp))
    }
}

/** Segmented equalizer wedge for the bottom corners. */
@Composable
fun CornerBars(playing: Boolean, modifier: Modifier = Modifier, mirror: Boolean = false) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (true) { t += .2f; delay(70) } }
    Canvas(modifier) {
        val rows = 10; val cols = 9; val rh = size.height / rows; val cw = size.width / cols
        for (r in 0 until rows) for (c in 0 until cols) {
            val lvl = if (playing) abs(sin(t * 1.2f + c * .9f)) * rows * (1f - c * .05f) else (rows * .25f * (1f - c / cols.toFloat()))
            if (r < lvl) {
                val col = when { r < 4 -> Color(0xFF2EC24A); r < 7 -> Color(0xFFFFC107); else -> Color(0xFFE53935) }
                val x = if (mirror) size.width - (c + 1) * cw else c * cw
                drawRect(col, Offset(x + 1f, size.height - (r + 1) * rh + 1f), Size(cw - 2f, rh - 2f))
            }
        }
    }
}

@Composable
fun Sparkline(modifier: Modifier = Modifier, playing: Boolean) {
    var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { while (true) { t += .12f; delay(80) } }
    Canvas(modifier) {
        val n = 30; val bw = size.width / n
        for (i in 0 until n) {
            val amp = (1f - i / n.toFloat()) * (if (playing) .4f + .6f * abs(sin(t + i * .7f)) else .35f)
            val hh = size.height * amp
            drawRect(Color.White.copy(alpha = .22f * (1f - i / n.toFloat())), Offset(i * bw, size.height - hh), Size(bw * .6f, hh))
        }
    }
}

fun maneuverVector(m: String): ImageVector = when (m) {
    "turn-left" -> Icons.Default.TurnLeft
    "turn-right" -> Icons.Default.TurnRight
    "turn-slight-left" -> Icons.Default.TurnSlightLeft
    "turn-slight-right" -> Icons.Default.TurnSlightRight
    "turn-sharp-left" -> Icons.Default.TurnSharpLeft
    "turn-sharp-right" -> Icons.Default.TurnSharpRight
    "uturn-left" -> Icons.Default.UTurnLeft
    "uturn-right" -> Icons.Default.UTurnRight
    "roundabout-left" -> Icons.Default.RoundaboutLeft
    "roundabout-right" -> Icons.Default.RoundaboutRight
    "ramp-left", "keep-left" -> Icons.Default.RampLeft
    "ramp-right", "keep-right" -> Icons.Default.RampRight
    "fork-left" -> Icons.Default.ForkLeft
    "fork-right" -> Icons.Default.ForkRight
    "merge" -> Icons.Default.Merge
    "destination" -> Icons.Default.Flag
    else -> Icons.Default.ArrowUpward
}

@Composable
fun NavBlock(d: CarData, modifier: Modifier = Modifier, speedSize: Int = 44, onClick: () -> Unit) {
    val title = d.navTitle.ifEmpty { "Tap to set destination" }
    val low = (d.navTitle + d.navText).lowercase()
    val rot = when { "right" in low -> 90f; "left" in low -> -90f; "u-turn" in low -> 180f; else -> 0f }
    Column(modifier.clickable(onClick = onClick), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${d.speed.roundToInt()}", color = Color.White, fontSize = speedSize.sp, fontWeight = FontWeight.Bold, fontFamily = Num, lineHeight = speedSize.sp)
        Text(if (d.live) "Km/H" else "Km/H · DEMO", color = Color.White, fontSize = 10.sp)
        Text(title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1)
        if (d.navText.isNotEmpty() || d.navSub.isNotEmpty())
            Text(listOf(d.navText, d.navSub).filter { it.isNotEmpty() }.joinToString(" - "), color = Color(0xFFD0D0D8), fontSize = 10.sp, maxLines = 1)
        val ic = d.navIcon
        if (d.navManeuver.isNotEmpty()) Icon(maneuverVector(d.navManeuver), null, tint = Color.White, modifier = Modifier.size(34.dp))
        else if (ic != null) Image(ic, null, Modifier.size(34.dp))
        else Icon(Icons.Default.ArrowUpward, null, tint = Color.White, modifier = Modifier.size(34.dp).rotate(rot))
    }
}

private const val DARK_STYLE = """[{"elementType":"geometry","stylers":[{"color":"#12181c"}]},{"elementType":"labels.text.fill","stylers":[{"color":"#8a949a"}]},
{"elementType":"labels.text.stroke","stylers":[{"color":"#12181c"}]},{"featureType":"road","elementType":"geometry","stylers":[{"color":"#2c3840"}]},
{"featureType":"road.highway","elementType":"geometry","stylers":[{"color":"#1b8a7a"}]},{"featureType":"water","elementType":"geometry","stylers":[{"color":"#0a1014"}]},
{"featureType":"poi","stylers":[{"visibility":"off"}]},{"featureType":"transit","stylers":[{"visibility":"off"}]}]"""

@Composable
fun MapPanel(d: CarData, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(8.dp)
    Box(modifier.clip(shape).border(1.dp, Color(0xFF3A3A42), shape)) {
        if (BuildConfig.MAPS_KEY.isNotEmpty()) LiveMap(d) else FakeMap(d)
        Canvas(Modifier.align(Alignment.Center).offset(y = 40.dp).size(26.dp)) {
            val p = Path().apply { moveTo(size.width / 2, 0f); lineTo(0f, size.height); lineTo(size.width / 2, size.height * .75f); lineTo(size.width, size.height); close() }
            drawPath(p, Color(0xFF2EE05A)); drawPath(p, Color.White, style = Stroke(2f))
        }
        d.route?.let { r ->
            Row(Modifier.align(Alignment.TopCenter).padding(6.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xE6101418)).padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(maneuverVector(d.navManeuver), null, tint = Color.White, modifier = Modifier.size(30.dp))
                Column(Modifier.padding(start = 8.dp)) {
                    Text(fmtDist(d.distToNext), color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, fontFamily = Num)
                    Text(d.navTitle, color = Color(0xFFD0D6DC), fontSize = 10.sp, maxLines = 2, modifier = Modifier.widthIn(max = 150.dp))
                }
            }
            Row(Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xE6101418)).padding(horizontal = 8.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                val arr = java.util.Calendar.getInstance().apply { add(java.util.Calendar.SECOND, d.etaSec) }
                Text("%d min · %s · ETA %02d:%02d".format((d.etaSec + 59) / 60, fmtDist(d.remainingM), arr.get(java.util.Calendar.HOUR_OF_DAY), arr.get(java.util.Calendar.MINUTE)), color = Color.White, fontSize = 10.sp)
            }
            Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(18.dp).clickable { d.stopRoute() })
        }
        if (BuildConfig.MAPS_KEY.isEmpty()) Text("Add MAPS_API_KEY for live Google Map", color = Color(0xFF8A949A), fontSize = 9.sp, modifier = Modifier.align(Alignment.BottomCenter).padding(2.dp))
    }
}

@Composable
private fun LiveMap(d: CarData) {
    val cam = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(LatLng(d.lat, d.lng), 17f) }
    LaunchedEffect(d.lat, d.lng, d.course) {
        val upd = CameraUpdateFactory.newCameraPosition(CameraPosition.Builder().target(LatLng(d.lat, d.lng)).zoom(if (d.route != null) 17.5f else 17f).tilt(45f).bearing(d.course).build())
        if (d.live) cam.animate(upd, 900) else cam.move(upd)
    }
    GoogleMap(Modifier.fillMaxSize(), cameraPositionState = cam,
        properties = MapProperties(mapStyleOptions = MapStyleOptions(DARK_STYLE), isTrafficEnabled = true),
        uiSettings = MapUiSettings(compassEnabled = false, zoomControlsEnabled = false, scrollGesturesEnabled = false, zoomGesturesEnabled = false,
            tiltGesturesEnabled = false, rotationGesturesEnabled = false, myLocationButtonEnabled = false, mapToolbarEnabled = false)) {
        d.route?.let { r ->
            Polyline(points = r.points, color = Color(0xFF3D8BFF), width = 18f, zIndex = 2f)
            Marker(state = MarkerState(position = r.points.last()), title = r.destName)
        }
    }
}

@Composable
private fun FakeMap(d: CarData) {
    var off by remember { mutableFloatStateOf(0f) }
    val sp by rememberUpdatedState(d.speed)
    LaunchedEffect(Unit) { var last = 0L; while (true) withFrameNanos { n -> if (last != 0L) off += (n - last) / 1e9f * sp * 2.2f; last = n } }
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width; val h = size.height; val cell = h / 5f
        drawRect(Color(0xFF0E1316))
        val oy = off % cell
        for (r in -1..6) for (c in -1..8) {
            val x = c * cell * 1.1f; val y = r * cell + oy
            when (abs((r - (off / cell).toInt()) * 31 + c * 17) % 5) {
                0 -> drawRect(Color(0xFF152028), Offset(x + 6, y + 6), Size(cell * 1.1f - 12, cell - 12))
                3 -> drawRect(Color(0xFF14261C), Offset(x + 6, y + 6), Size(cell * 1.1f - 12, cell - 12))
            }
        }
        for (c in -1..8) drawLine(Color(0xFF3C4A55), Offset(c * cell * 1.1f, 0f), Offset(c * cell * 1.1f, h), 4f)
        for (r in -1..6) drawLine(Color(0xFF3C4A55), Offset(0f, r * cell + oy), Offset(w, r * cell + oy), 4f)
        val hw = Path().apply { moveTo(-10f, h * .9f); cubicTo(w * .3f, h * .6f, w * .6f, h * .95f, w + 10f, h * .35f) }
        drawPath(hw, Color(0xFF1B8A7A), style = Stroke(14f, cap = StrokeCap.Round))
        val rx = w * .55f
        drawLine(Color(0xFF1E6BFF).copy(alpha = .35f), Offset(rx, 0f), Offset(rx, h), 22f)
        drawLine(Color(0xFF3D8BFF), Offset(rx, 0f), Offset(rx, h), 10f)
    }
}

@Composable
fun NavDialog(d: CarData, onGo: (String) -> Unit, onClose: () -> Unit) {
    var q by remember { mutableStateOf("") }
    androidx.compose.material3.AlertDialog(onDismissRequest = onClose,
        title = { Text(if (d.route != null) "Navigating to ${d.route?.destName}" else "Navigate with Google Maps") },
        text = {
            Column {
                androidx.compose.material3.OutlinedTextField(q, { q = it }, singleLine = true, placeholder = { Text("Destination or address") })
                if (d.routing) Text("Finding route…", Modifier.padding(top = 6.dp))
                if (d.routeError.isNotEmpty()) Text(d.routeError, color = Color(0xFFE53935), fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
            }
        },
        confirmButton = { androidx.compose.material3.TextButton({ if (q.isNotBlank()) onGo(q.trim()); onClose() }) { Text("Start") } },
        dismissButton = {
            Row {
                if (d.route != null) androidx.compose.material3.TextButton({ d.stopRoute(); onClose() }) { Text("Stop") }
                androidx.compose.material3.TextButton(onClose) { Text("Cancel") }
            }
        })
}
