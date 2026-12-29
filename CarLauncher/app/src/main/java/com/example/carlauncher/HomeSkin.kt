package com.example.carlauncher

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val HBg = Color(0xFF0B0E0C)
private val HCard = Color(0xFF121714)
private val HBorder = Color(0xFF1E2521)
private val HGreen = Color(0xFF1DB954)
private val HGreenDark = Color(0xFF0F3B1E)
private val HGray = Color(0xFF8E9690)

private fun launch(ctx: Context, i: Intent, fail: String) {
    runCatching { ctx.startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.onFailure { Toast.makeText(ctx, fail, Toast.LENGTH_SHORT).show() }
}
private fun launchPkg(ctx: Context, pkgs: List<String>, store: String?, fail: String) {
    val i = pkgs.firstNotNullOfOrNull { ctx.packageManager.getLaunchIntentForPackage(it) }
    if (i != null) launch(ctx, i, fail)
    else if (store != null) launch(ctx, Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$store")), fail)
    else Toast.makeText(ctx, fail, Toast.LENGTH_SHORT).show()
}

@Composable
private fun Card(modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    val sh = RoundedCornerShape(16.dp)
    Box(modifier.clip(sh).background(HCard).border(1.dp, HBorder, sh), content = content)
}

@Composable
fun HomeSkin(d: CarData, onApps: () -> Unit, onThemes: () -> Unit, onNav: () -> Unit) {
    val ctx = LocalContext.current
    val now by rememberNow()
    val hr = Calendar.getInstance().apply { time = now }.get(Calendar.HOUR_OF_DAY)
    val greet = when { hr < 12 -> "Good morning"; hr < 18 -> "Good afternoon"; else -> "Good evening" }
    Column(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(Color(0xFF111713), HBg), Offset(900f, 700f), 1600f)).padding(horizontal = 8.dp, vertical = 4.dp)) {
        // ---- top bar
        Box(Modifier.fillMaxWidth().weight(.11f)) {
            Column(Modifier.align(Alignment.CenterStart).padding(start = 6.dp)) {
                Text(greet, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
                Text(SimpleDateFormat("EEEE, MMMM d", Locale.US).format(now), color = HGray, fontSize = 10.sp)
            }
            Text(SimpleDateFormat("h:mm a", Locale.US).format(now), Modifier.align(Alignment.Center), color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Light)
            Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (d.eventTitle.isNotEmpty()) Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF1A201C)).padding(horizontal = 10.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Event, null, tint = HGreen, modifier = Modifier.size(14.dp)); Spacer(Modifier.width(5.dp))
                    Text(d.eventTitle, color = Color.White, fontSize = 11.sp, maxLines = 1, modifier = Modifier.widthIn(max = 110.dp))
                }
                d.tempC?.let { Row(verticalAlignment = Alignment.CenterVertically) { Icon(Icons.Default.Air, null, tint = Color(0xFFD0D6D2), modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("$it°", color = Color.White, fontSize = 13.sp) } }
                Icon(Icons.Default.Wifi, null, tint = if (d.wifiOn) Color(0xFFD0D6D2) else Color(0xFF4A524D), modifier = Modifier.size(17.dp))
                Icon(Icons.Default.Bluetooth, null, tint = if (d.btOn) Color(0xFFD0D6D2) else Color(0xFF4A524D), modifier = Modifier.size(17.dp))
                Box(Modifier.size(30.dp).clip(CircleShape).background(Color(0xFF1A201C)).clickable(onClick = onThemes), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Settings, null, tint = Color.White, modifier = Modifier.size(17.dp))
                }
            }
        }
        // ---- main area
        Row(Modifier.fillMaxWidth().weight(.74f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SpeedCard(d, Modifier.weight(.28f).fillMaxHeight())
            Column(Modifier.weight(.72f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth().weight(.27f), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MusicCard(d, Modifier.weight(1.45f).fillMaxHeight())
                    TurnCard(d, Modifier.weight(1f).fillMaxHeight(), onNav)
                }
                Box(Modifier.fillMaxWidth().weight(.73f)) {
                    Box(Modifier.fillMaxSize().background(Brush.radialGradient(listOf(HGreenDark, Color.Transparent), Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY).let { Offset(900f, 380f) }, 650f)))
                    CarViewer(Modifier.align(Alignment.CenterEnd).fillMaxWidth(.62f).fillMaxHeight(.74f).padding(bottom = 6.dp))
                    var rename by remember { mutableStateOf(false) }
                    Text(d.carName, Modifier.align(Alignment.TopStart).padding(start = 10.dp, top = 8.dp).clickable { rename = true }, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    if (rename) RenameDialog(d.carName, { d.renameCar(it) }) { rename = false }
                    Text("‹ swipe to rotate ›", Modifier.align(Alignment.TopCenter).padding(top = 2.dp), color = Color(0xFF3F4A43), fontSize = 8.sp)
                    Row(Modifier.align(Alignment.BottomStart).padding(start = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        val hasAA = ctx.packageManager.getLaunchIntentForPackage("com.google.android.projection.gearhead") != null
                        Row(Modifier.clip(RoundedCornerShape(50)).background(HGreen).clickable { launchPkg(ctx, listOf("com.google.android.projection.gearhead"), "com.google.android.projection.gearhead", "Android Auto unavailable") }.padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Navigation, null, tint = Color.White, modifier = Modifier.size(18.dp)); Spacer(Modifier.width(6.dp))
                            Column { Text("Android Auto", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold); Text(if (hasAA) "Tap to open" else "Tap to install", color = Color(0xFFD8F5E2), fontSize = 8.sp) }
                        }
                        Row(Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF1B211D)).padding(horizontal = 12.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PhoneIphone, null, tint = Color.White, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp))
                            Column { Text("CarPlay", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold); Text("Connect iPhone", color = HGray, fontSize = 8.sp) }
                        }
                    }
                    Row(Modifier.align(Alignment.BottomEnd).padding(end = 6.dp).clip(RoundedCornerShape(50)).background(Color(0xFF151B17)).border(1.dp, HBorder, RoundedCornerShape(50))
                        .clickable { launchPkg(ctx, listOf("com.google.android.apps.maps"), "com.google.android.apps.maps", "Google Maps unavailable") }.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Map, null, tint = HGreen, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(6.dp)); Text("Map", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        // ---- dock
        Card(Modifier.fillMaxWidth().weight(.13f).padding(top = 0.dp)) {
            Row(Modifier.fillMaxSize().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Box(Modifier.size(32.dp).clip(CircleShape).background(Color(0xFF0B0E0C)).clickable { launch(ctx, Intent(Intent.ACTION_VOICE_COMMAND), "No voice assistant") }, contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.CenterFocusStrong, null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                DockItem(Icons.Default.Radio, "Radio") { launchPkg(ctx, listOf("com.android.fmradio", "com.caf.fmradio", "com.oneplus.fmradio", "com.mediatek.fmradio"), null, "No FM radio app found") }
                DockItem(Icons.Default.Bluetooth, "Bluetooth") { launch(ctx, Intent(Settings.ACTION_BLUETOOTH_SETTINGS), "Can't open Bluetooth") }
                DockItem(Icons.Default.PhotoCamera, "Camera") { launch(ctx, Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA), "No camera app") }
                DockItem(Icons.Default.SmartDisplay, "Streaming") { launchPkg(ctx, listOf("com.google.android.youtube"), "com.google.android.youtube", "YouTube unavailable") }
                DockItem(Icons.Default.Settings, "Settings") { launch(ctx, Intent(Settings.ACTION_SETTINGS), "Can't open Settings") }
                DockItem(Icons.Default.Apps, "Apps", onApps)
            }
        }
    }
}

@Composable
private fun DockItem(icon: ImageVector, label: String, onClick: () -> Unit) {
    Column(Modifier.clickable(onClick = onClick).padding(horizontal = 6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Color(0xFFE6EAE7), modifier = Modifier.size(22.dp))
        Text(label, color = HGray, fontSize = 8.sp)
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun SpeedCard(d: CarData, modifier: Modifier) {
    val tm = rememberTextMeasurer()
    val v by androidx.compose.animation.core.animateFloatAsState(d.speed, androidx.compose.animation.core.tween(350), label = "spd")
    val dir = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")[((d.heading + 22.5f) / 45f).toInt() % 8]
    Card(modifier) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("SPEED", color = HGray, fontSize = 10.sp)
                Spacer(Modifier.weight(1f))
                Box(Modifier.size(7.dp).clip(CircleShape).background(if (d.live) HGreen else Color(0xFF5A625D)))
                Spacer(Modifier.width(4.dp)); Text(if (d.live) "GPS" else "DEMO", color = HGray, fontSize = 10.sp)
            }
            Box(Modifier.fillMaxWidth().weight(1f), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val R = minOf(size.width, size.height) * .5f; val c = Offset(size.width / 2, size.height / 2)
                    val n = 56; val frac = (v / 240f).coerceIn(0f, 1f)
                    for (i in 0 until n) {
                        val f = i / (n - 1f); val a = Math.toRadians((135f + 270f * f).toDouble())
                        val lit = f <= frac && v > 0.5f
                        val col = when { f > .83f -> if (lit) Color(0xFFE53935) else Color(0xFF7A2B2B); lit -> HGreen; else -> Color(0xFF353B37) }
                        val r1 = R * .86f; val r2 = R * .98f
                        drawLine(col, c + Offset((cos(a) * r1).toFloat(), (sin(a) * r1).toFloat()), c + Offset((cos(a) * r2).toFloat(), (sin(a) * r2).toFloat()), R * .045f, StrokeCap.Round)
                    }
                    drawArc(Color(0xFF2A302C), 135f, 270f, false, Offset(c.x - R * .74f, c.y - R * .74f), androidx.compose.ui.geometry.Size(R * 1.48f, R * 1.48f), style = Stroke(R * .012f))
                    listOf(0, 60, 120, 180, 240).forEach { s ->
                        val a = Math.toRadians((135f + 270f * s / 240f).toDouble()); val rr = R * .68f
                        centerText(tm, "$s", c + Offset((cos(a) * rr).toFloat(), (sin(a) * rr).toFloat()), TextStyle(HGray, (R * .1f).toSp(), fontStyle = FontStyle.Italic))
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${v.roundToInt()}", color = Color.White, fontSize = 48.sp, fontWeight = FontWeight.Medium, lineHeight = 48.sp)
                    Text("KM/H", color = HGray, fontSize = 10.sp)
                    Row(Modifier.padding(top = 4.dp).combinedClickable(onClick = {}, onLongClick = { d.resetOil() }), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.WaterDrop, null, tint = Color.White, modifier = Modifier.size(11.dp))
                        Text(" Oil %.3f km".format(d.oilKm), color = Color.White, fontSize = 9.sp)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(HBorder))
            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                Stat("TRIP", "%.1f km".format(d.tripKm)); Stat("DRIVE", "${d.tripSec / 60} min"); Stat("HEADING", if (d.live || d.speed > 1f) dir else "--")
            }
        }
    }
}

@Composable
private fun Stat(k: String, v: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(k, color = HGray, fontSize = 8.sp); Text(v, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium) }
}

@Composable
private fun MusicCard(d: CarData, modifier: Modifier) {
    Card(modifier) {
        Row(Modifier.fillMaxSize().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.fillMaxHeight().aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(Color(0xFF1F2521)), contentAlignment = Alignment.Center) {
                val a = d.art
                if (a != null) Image(a, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                else Icon(Icons.Default.MusicNote, null, tint = Color(0xFFB8C0BB), modifier = Modifier.fillMaxSize(.5f))
            }
            Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                Text(d.title.ifEmpty { "Nothing playing" }, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                Text(if (d.title.isNotEmpty()) d.artist else "Radio, Bluetooth or USB", color = HGray, fontSize = 10.sp, maxLines = 1)
            }
            Icon(Icons.Default.SkipPrevious, null, tint = Color.White, modifier = Modifier.size(24.dp).clickable { d.prev() })
            Spacer(Modifier.width(8.dp))
            Box(Modifier.size(38.dp).border(2.dp, HGreen, CircleShape).clip(CircleShape).clickable { d.playPause() }, contentAlignment = Alignment.Center) {
                Icon(if (d.playing) Icons.Default.Pause else Icons.Default.PlayArrow, null, tint = Color.White, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Default.SkipNext, null, tint = Color.White, modifier = Modifier.size(24.dp).clickable { d.next() })
        }
    }
}

@Composable
private fun TurnCard(d: CarData, modifier: Modifier, onNav: () -> Unit) {
    Card(modifier.clickable(onClick = onNav)) {
        Column(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp), verticalArrangement = Arrangement.Center) {
            Text("NEXT TURN", color = Color(0xFF1FA24D), fontSize = 9.sp, fontWeight = FontWeight.Medium)
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                Box(Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF123320)), contentAlignment = Alignment.Center) {
                    val ic = d.navIcon
                    if (d.navManeuver.isNotEmpty()) Icon(maneuverVector(d.navManeuver), null, tint = HGreen, modifier = Modifier.size(26.dp)) else if (ic != null) Image(ic, null, Modifier.size(28.dp)) else Icon(Icons.Default.Navigation, null, tint = HGreen, modifier = Modifier.size(24.dp))
                }
                Column(Modifier.padding(start = 10.dp)) {
                    Text(d.navTitle.ifEmpty { "No active route" }, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                    Text(if (d.navActive) listOf(d.navText, d.navSub).filter { it.isNotEmpty() }.joinToString(" · ") else "Tap to search for a destination", color = HGray, fontSize = 9.sp, maxLines = 1)
                }
            }
        }
    }
}

@Composable
fun RenameDialog(cur: String, onOk: (String) -> Unit, onClose: () -> Unit) {
    var q by remember { mutableStateOf(cur) }
    androidx.compose.material3.AlertDialog(onDismissRequest = onClose, title = { Text("Vehicle name") },
        text = { androidx.compose.material3.OutlinedTextField(q, { q = it }, singleLine = true) },
        confirmButton = { androidx.compose.material3.TextButton({ if (q.isNotBlank()) onOk(q.trim()); onClose() }) { Text("Save") } },
        dismissButton = { androidx.compose.material3.TextButton(onClose) { Text("Cancel") } })
}

private fun loadFrames(ctx: Context): List<ImageBitmap> =
    runCatching {
        ctx.getExternalFilesDir("cars")?.listFiles { f -> f.extension.lowercase() in listOf("png", "jpg", "jpeg", "webp") }
            ?.sortedBy { it.name }?.mapNotNull { BitmapFactory.decodeFile(it.path)?.asImageBitmap() }.orEmpty()
    }.getOrDefault(emptyList())

/**
 * Swipe to rotate. With a single photo the car spins like a card and shows its mirrored side;
 * if 4+ frames of a 360° turntable are placed in the app's "cars" folder, swiping scrubs through them.
 */
@Composable
fun CarViewer(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val frames = remember { loadFrames(ctx) }
    val yaw = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val grab = Modifier.pointerInput(Unit) {
        detectHorizontalDragGestures(
            onHorizontalDrag = { _, dx -> scope.launch { yaw.snapTo(yaw.value + dx * .6f) } },
            onDragEnd = { if (frames.size < 4) scope.launch { yaw.animateTo((yaw.value / 180f).roundToInt() * 180f, spring(.7f, 120f)) } },
        )
    }
    Box(modifier.then(grab)) {
        if (frames.size >= 4) {
            val idx = ((((yaw.value / 360f) * frames.size).roundToInt() % frames.size) + frames.size) % frames.size
            Image(frames[idx], null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        } else {
            val th = ((yaw.value % 360f) + 360f) % 360f
            val back = th > 90f && th < 270f
            val ry = if (back) th - 180f else if (th >= 270f) th - 360f else th
            Column(Modifier.fillMaxSize().graphicsLayer { rotationY = ry; scaleX = if (back) -1f else 1f; cameraDistance = 14f * density }) {
                Image(painterResource(R.drawable.car_main), null, Modifier.fillMaxWidth().weight(1f), contentScale = ContentScale.Fit)
                Box(Modifier.fillMaxWidth().height(10.dp).clipToBounds()) {
                    Image(painterResource(R.drawable.car_main), null, Modifier.fillMaxWidth().wrapContentHeight(Alignment.Top, unbounded = true).graphicsLayer { scaleY = -1f; alpha = .07f }, contentScale = ContentScale.FillWidth)
                }
            }
        }
    }
}
